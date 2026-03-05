package org.compedia.articles.cache.expiration.cron;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.compedia.articles.cache.expiration.ExpirableCache;
import org.compedia.articles.cache.expiration.annotations.EvictExpiredEntries;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * EvictionScheduler is a Spring component that periodically checks for beans annotated with @EvictExpiredEntries and calls their evictExpiredEntries() method if the specified interval has passed since the last eviction. It uses a ConcurrentHashMap to track the last eviction time for each bean to ensure that evictions occur at the correct intervals.
 **/
@Component
@Slf4j
@RequiredArgsConstructor
public class EvictionScheduler {
    private final ApplicationContext ctx;
    private final Map<String, Long> lastRun = new ConcurrentHashMap<>();
    
    /**
     * Scheduled method that runs at fixed intervals to check for beans annotated with @EvictExpiredEntries and calls their evictExpiredEntries() method if the specified interval has passed since the last eviction.
     */
    @Scheduled(fixedDelayString = "${cache.eviction.interval:21_600_000}") // 6h
    public void run () {
        long now = System.currentTimeMillis();
        
        // Find all beans annotated with @EvictExpiredEntries and call evictExpiredEntries() if the interval has passed
        for (String beanName : ctx.getBeanNamesForAnnotation(EvictExpiredEntries.class)) {
            
            // Check if the bean implements ExpirableCache
            Object bean = ctx.getBean(beanName);
            if (!(bean instanceof ExpirableCache)) {
                continue;
            }
            
            // Get the eviction interval from the annotation or use default
            EvictExpiredEntries ann = bean.getClass().getAnnotation(EvictExpiredEntries.class);
            long interval = ann != null ? ann.interval() : 21_600_000L; // Default to 6 hours
            long last = lastRun.getOrDefault(beanName, 0L);
            
            if (now - last >= interval) {
                try {
                    ((ExpirableCache) bean).evictExpiredEntries();
                } catch (Exception e) {
                    log.error("Error evicting expired entries for bean: {}", beanName, e);
                }
                lastRun.put(beanName, now);
            }
        }
    }
}
