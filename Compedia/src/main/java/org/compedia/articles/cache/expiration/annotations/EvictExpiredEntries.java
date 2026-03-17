package org.compedia.articles.cache.expiration.annotations;

import java.lang.annotation.*;
/**
 Annotation to mark cache classes that should have their expired entries evicted at regular intervals. The interval can be specified in milliseconds, with a default of 6 hours (21,600,000 ms).
 **/
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface EvictExpiredEntries {
    /**
     Time interval in milliseconds for eviction checks. Default is 6 hours.
     **/
    long interval () default 21_600_000L; // 6 hours
}
