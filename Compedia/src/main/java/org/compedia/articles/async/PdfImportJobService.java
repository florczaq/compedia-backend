package org.compedia.articles.async;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class PdfImportJobService {

    private final PdfImportProcessor processor;
    private final ConcurrentHashMap<String, PdfImportJob> jobs = new ConcurrentHashMap<>();

    @Value("${pdf.import.job.max-active:50}")
    private int maxActiveJobs;

    public PdfImportJob submitJob(byte[] pdfBytes, String title, String complexity, String authorId) {
        long active = jobs.values().stream()
            .filter(j -> j.getStatus() == PdfImportJobStatus.PENDING || j.getStatus() == PdfImportJobStatus.PROCESSING)
            .count();
        if (active >= maxActiveJobs) {
            throw new IllegalStateException("Too many active import jobs; try again later");
        }
        String jobId = UUID.randomUUID().toString();
        PdfImportJob job = new PdfImportJob(jobId, authorId);
        jobs.put(jobId, job);
        processor.process(job, pdfBytes, title, complexity, authorId);
        return job;
    }

    public PdfImportJob getJob(String jobId) {
        return jobs.get(jobId);
    }

    public void evictJobsOlderThan(Duration maxAge) {
        Instant cutoff = Instant.now().minus(maxAge);
        jobs.entrySet().removeIf(e -> {
            PdfImportJob job = e.getValue();
            PdfImportJobStatus status = job.getStatus();
            boolean terminal = status == PdfImportJobStatus.DONE || status == PdfImportJobStatus.FAILED;
            return terminal && job.getCreatedAt().isBefore(cutoff);
        });
    }
}