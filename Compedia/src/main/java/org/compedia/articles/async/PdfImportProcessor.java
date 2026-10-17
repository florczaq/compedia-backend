package org.compedia.articles.async;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.compedia.articles.services.PdfArticleImportService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class PdfImportProcessor {

    private final PdfArticleImportService pdfArticleImportService;

    @Async("pdfImportExecutor")
    public void process(PdfImportJob job, byte[] pdfBytes,
                        String title, String complexity, String authorId) {
        job.transitionTo(PdfImportJobStatus.PROCESSING);
        try {
            var article = pdfArticleImportService.importPdfAsArticle(pdfBytes, title, complexity, authorId);
            job.complete(article.getId());
            log.info("PDF import job {} completed, article {}", job.getJobId(), article.getId());
        } catch (Exception e) {
            log.error("PDF import job {} failed: {}", job.getJobId(), e.getMessage(), e);
            job.fail(e.getMessage());
        }
    }
}