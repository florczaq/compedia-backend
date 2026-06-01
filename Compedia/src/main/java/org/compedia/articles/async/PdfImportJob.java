package org.compedia.articles.async;

import lombok.Getter;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

public final class PdfImportJob {

    @Getter
    private final String jobId;
    @Getter
    private final String submittedBy;
    @Getter
    private final Instant createdAt;
    private final AtomicReference<PdfImportJobStatus> status;
    @Getter
    private volatile String articleId;
    @Getter
    private volatile String errorMessage;

    public PdfImportJob(String jobId, String submittedBy) {
        this.jobId = jobId;
        this.submittedBy = submittedBy;
        this.createdAt = Instant.now();
        this.status = new AtomicReference<>(PdfImportJobStatus.PENDING);
    }

    public void transitionTo(PdfImportJobStatus next) {
        status.set(next);
    }

    // Write articleId before transitioning to DONE so any thread observing DONE sees a non-null articleId.
    public void complete(String articleId) {
        this.articleId = articleId;
        status.set(PdfImportJobStatus.DONE);
    }

    // Write errorMessage before transitioning to FAILED for the same visibility guarantee.
    public void fail(String errorMessage) {
        this.errorMessage = errorMessage;
        status.set(PdfImportJobStatus.FAILED);
    }

    public PdfImportJobStatus getStatus() { return status.get(); }

}