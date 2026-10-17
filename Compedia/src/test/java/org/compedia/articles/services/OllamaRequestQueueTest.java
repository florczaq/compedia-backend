package org.compedia.articles.services;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OllamaRequestQueueTest {

    /** Runs {@code count} callers at the same time and records how many requests ran at once. */
    private static int maxConcurrentRequests(OllamaRequestQueue queue, int count) throws Exception {
        AtomicInteger running = new AtomicInteger();
        AtomicInteger maxRunning = new AtomicInteger();
        ExecutorService callers = Executors.newFixedThreadPool(count);
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                final int id = i;
                results.add(callers.submit(() -> queue.call(() -> {
                    maxRunning.accumulateAndGet(running.incrementAndGet(), Math::max);
                    Thread.sleep(5);
                    running.decrementAndGet();
                    return id;
                })));
            }
            for (int i = 0; i < count; i++) {
                assertEquals(i, results.get(i).get(30, TimeUnit.SECONDS), "every caller gets its own answer");
            }
        } finally {
            callers.shutdownNow();
        }
        return maxRunning.get();
    }

    @DisplayName("Should answer 30 simultaneous requests one at a time with a single worker")
    @Test
    void singleWorkerHandlesAllRequestsOneByOne() throws Exception {
        assertEquals(1, maxConcurrentRequests(new OllamaRequestQueue(1, 100, 0, 0), 30));
    }

    @DisplayName("Should never run more requests at once than there are workers")
    @Test
    void neverExceedsTheNumberOfWorkers() throws Exception {
        assertTrue(maxConcurrentRequests(new OllamaRequestQueue(3, 100, 0, 0), 30) <= 3);
    }

    @DisplayName("Should retry a failed request and return the result of the successful attempt")
    @Test
    void retriesUntilItSucceeds() throws Exception {
        OllamaRequestQueue queue = new OllamaRequestQueue(1, 10, 2, 1);
        AtomicInteger attempts = new AtomicInteger();

        String result = queue.call(() -> {
            if (attempts.incrementAndGet() < 3) throw new IOException("Ollama is busy");
            return "ok";
        });

        assertEquals("ok", result);
        assertEquals(3, attempts.get());
    }

    @DisplayName("Should give up after the configured retries and throw the last error")
    @Test
    void givesUpAfterTheRetries() {
        OllamaRequestQueue queue = new OllamaRequestQueue(1, 10, 2, 1);
        AtomicInteger attempts = new AtomicInteger();
        IOException failure = new IOException("down");

        Exception thrown = assertThrows(IOException.class, () -> queue.call(() -> {
            attempts.incrementAndGet();
            throw failure;
        }));

        assertSame(failure, thrown);
        assertEquals(3, attempts.get());
    }

    @DisplayName("Should not retry a bad request")
    @Test
    void doesNotRetryClientErrors() {
        OllamaRequestQueue queue = new OllamaRequestQueue(1, 10, 3, 1);
        AtomicInteger attempts = new AtomicInteger();

        assertThrows(HttpClientErrorException.class, () -> queue.call(() -> {
            attempts.incrementAndGet();
            throw new HttpClientErrorException(HttpStatus.BAD_REQUEST);
        }));

        assertEquals(1, attempts.get());
    }

    @DisplayName("Should retry when Ollama answers 429")
    @Test
    void retriesTooManyRequests() throws Exception {
        OllamaRequestQueue queue = new OllamaRequestQueue(1, 10, 1, 1);
        AtomicInteger attempts = new AtomicInteger();

        String result = queue.call(() -> {
            if (attempts.incrementAndGet() == 1) throw new HttpClientErrorException(HttpStatus.TOO_MANY_REQUESTS);
            return "ok";
        });

        assertEquals("ok", result);
        assertEquals(2, attempts.get());
    }

    @DisplayName("Should reject a request when the queue is full")
    @Test
    void rejectsWhenQueueIsFull() throws Exception {
        OllamaRequestQueue queue = new OllamaRequestQueue(1, 1, 0, 0);
        CountDownLatch workerBusy = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        ExecutorService callers = Executors.newFixedThreadPool(2);
        try {
            // one request occupies the worker, a second one waits in the queue
            CompletableFuture<String> running = CompletableFuture.supplyAsync(() -> callBlocking(queue, workerBusy, release), callers);
            assertTrue(workerBusy.await(10, TimeUnit.SECONDS));
            CompletableFuture<String> waiting = CompletableFuture.supplyAsync(() -> callBlocking(queue, null, release), callers);
            while (queue.waiting() < 1) Thread.sleep(5);

            assertThrows(IllegalStateException.class, () -> queue.call(() -> "third"));

            release.countDown();
            assertEquals("done", running.get(10, TimeUnit.SECONDS));
            assertEquals("done", waiting.get(10, TimeUnit.SECONDS));
        } finally {
            release.countDown();
            callers.shutdownNow();
        }
    }

    private static String callBlocking(OllamaRequestQueue queue, CountDownLatch started, CountDownLatch release) {
        try {
            return queue.call(() -> {
                if (started != null) started.countDown();
                release.await(10, TimeUnit.SECONDS);
                return "done";
            });
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
