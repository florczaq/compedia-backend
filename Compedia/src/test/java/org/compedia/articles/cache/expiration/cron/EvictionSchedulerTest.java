package org.compedia.articles.cache.expiration.cron;

import org.compedia.common.cache.expiration.ExpirableCache;
import org.compedia.common.cache.expiration.annotations.EvictExpiredEntries;
import org.compedia.common.cache.expiration.cron.EvictionScheduler;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EvictionSchedulerTest {

    @EvictExpiredEntries
    static class AnnotatedDefaultCache implements ExpirableCache {
        final AtomicInteger calls = new AtomicInteger(0);

        @Override
        public void evictExpiredEntries() {
            calls.incrementAndGet();
        }
    }

    @EvictExpiredEntries(interval = 50)
    static class AnnotatedSmallIntervalCache implements ExpirableCache {
        final AtomicInteger calls = new AtomicInteger(0);

        @Override
        public void evictExpiredEntries() {
            calls.incrementAndGet();
        }
    }

    @EvictExpiredEntries
    static class AnnotatedNonExpirableBean {
        // Intentionally does not implement ExpirableCache
    }

    // Helper to access private lastRun map inside EvictionScheduler
    @SuppressWarnings("unchecked")
    private Map<String, Long> getLastRunMap(EvictionScheduler scheduler) {
        try {
            Field f = EvictionScheduler.class.getDeclaredField("lastRun");
            f.setAccessible(true);
            return (Map<String, Long>) f.get(scheduler);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void testEvictionCalledWhenDefaultIntervalPassed() {
        //given
        ApplicationContext ctx = mock(ApplicationContext.class);
        String beanName = "defaultBean";

        AnnotatedDefaultCache cacheBean = new AnnotatedDefaultCache();

        when(ctx.getBeanNamesForAnnotation(EvictExpiredEntries.class)).thenReturn(new String[]{beanName});
        when(ctx.getBean(beanName)).thenReturn(cacheBean);

        EvictionScheduler scheduler = new EvictionScheduler(ctx);

        // Set lastRun to a time far in the past so that "now - last >= interval" is true for the bean's annotation
        EvictExpiredEntries ann = cacheBean.getClass().getAnnotation(EvictExpiredEntries.class);
        long interval = ann.interval();

        Map<String, Long> lastRun = getLastRunMap(scheduler);
        long now = System.currentTimeMillis();
        lastRun.put(beanName, now - interval - 1000);

        //when
        scheduler.run();

        //then
        // Should have invoked eviction once
        assertEquals(1, cacheBean.calls.get());
    }

    @Test
    void testEvictionCalledOnceWhenIntervalNotPassedAgain() {
        //given
        ApplicationContext ctx = mock(ApplicationContext.class);
        String beanName = "smallBean";

        AnnotatedSmallIntervalCache cacheBean = spy(new AnnotatedSmallIntervalCache());

        when(ctx.getBeanNamesForAnnotation(EvictExpiredEntries.class)).thenReturn(new String[]{beanName});
        when(ctx.getBean(beanName)).thenReturn(cacheBean);

        EvictionScheduler scheduler = new EvictionScheduler(ctx);

        // First run - should call eviction
        scheduler.run();
        verify(cacheBean, times(1)).evictExpiredEntries();

        // Second run immediately - should NOT call eviction again because interval not passed
        //when
        scheduler.run();
        //then
        verify(cacheBean, times(1)).evictExpiredEntries();
    }

    @Test
    void testIgnoresBeansNotImplementingExpirableCache() {
        //given
        ApplicationContext ctx = mock(ApplicationContext.class);
        String beanName = "nonExpirable";

        AnnotatedNonExpirableBean bean = new AnnotatedNonExpirableBean();

        when(ctx.getBeanNamesForAnnotation(EvictExpiredEntries.class)).thenReturn(new String[]{beanName});
        when(ctx.getBean(beanName)).thenReturn(bean);

        EvictionScheduler scheduler = new EvictionScheduler(ctx);

        //when
        // Should not throw and should not populate lastRun for the non-expirable bean
        scheduler.run();

        //then
        Map<String, Long> lastRun = getLastRunMap(scheduler);
        assertFalse(lastRun.containsKey(beanName));
    }
}
