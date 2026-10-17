package org.compedia.articles.services;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Runs the calls to Ollama on a small fixed pool, in the order they arrive. Ollama normally answers one
 * request at a time, so with the default of one worker concurrent callers (for example several PDF imports)
 * wait here instead of overloading it and timing out. A call that fails is retried with a growing delay.
 * Only a bounded number of calls may wait; beyond that a call is rejected right away.
 */
@Slf4j
@Component
public class OllamaRequestQueue {
    private final ThreadPoolExecutor executor;
    private final int retries;
    private final long backoffMs;

    public OllamaRequestQueue(
        @Value("${ollama.queue.workers:1}") int workers,
        @Value("${ollama.queue.capacity:100}") int capacity,
        @Value("${ollama.queue.retries:2}") int retries,
        @Value("${ollama.queue.backoff-ms:2000}") long backoffMs
    ) {
        this.retries = retries;
        this.backoffMs = backoffMs;
        this.executor = new ThreadPoolExecutor(
            workers, workers, 0L, TimeUnit.MILLISECONDS,
            new LinkedBlockingQueue<>(capacity),
            runnable -> {
                Thread thread = new Thread(runnable, "ollama-queue");
                thread.setDaemon(true);
                return thread;
            });
    }

    /**
     * Waits for a free worker, runs the request, and returns its result.
     *
     * @throws IllegalStateException if the queue is full
     * @throws Exception             the failure of the last attempt, once the retries are used up
     */
    public <T> T call(Callable<T> request) throws Exception {
        Future<T> future;
        try {
            future = executor.submit(() -> callWithRetries(request));
        } catch (RejectedExecutionException e) {
            throw new IllegalStateException("The Ollama request queue is full", e);
        }
        try {
            return future.get();
        } catch (ExecutionException e) {
            if (e.getCause() instanceof Exception cause) throw cause;
            throw e;
        } catch (InterruptedException e) {
            future.cancel(true);
            throw e;
        }
    }

    /** Requests waiting for a worker (not counting the ones running). */
    public int waiting() {
        return executor.getQueue().size();
    }

    private <T> T callWithRetries(Callable<T> request) throws Exception {
        for (int attempt = 0; ; attempt++) {
            try {
                return request.call();
            } catch (Exception e) {
                if (attempt >= retries || !isRetryable(e)) throw e;
                long delay = backoffMs * (1L << attempt);
                log.warn("Ollama call failed ({}), retry {} of {} in {} ms", e.getMessage(), attempt + 1, retries, delay);
                Thread.sleep(delay);
            }
        }
    }

    /** A bad request (4xx) won't get better by repeating it; timeouts, 5xx and 429 may. */
    private static boolean isRetryable(Exception e) {
        if (e instanceof HttpClientErrorException client) {
            return client.getStatusCode().value() == 429;
        }
        return true;
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }
}
