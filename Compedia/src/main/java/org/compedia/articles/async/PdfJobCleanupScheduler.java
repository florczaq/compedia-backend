package org.compedia.articles.async;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
@Slf4j
public class PdfJobCleanupScheduler {

    private final PdfImportJobService jobService;

    @Value("${pdf.import.job.max-age-minutes:60}")
    private long maxAgeMinutes;

    @Scheduled(fixedDelayString = "${pdf.import.job.cleanup.interval:3600000}")
    public void evictStaleJobs() {
        jobService.evictJobsOlderThan(Duration.ofMinutes(maxAgeMinutes));
        log.debug("PDF import job cleanup ran, max age {} min", maxAgeMinutes);
    }
}