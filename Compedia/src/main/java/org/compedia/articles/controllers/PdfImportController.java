package org.compedia.articles.controllers;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.async.PdfImportJob;
import org.compedia.articles.async.PdfImportJobService;
import org.compedia.articles.dto.PdfImportAcceptedDTO;
import org.compedia.articles.dto.PdfImportStatusDTO;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/articles/pdf-import")
@RequiredArgsConstructor
public class PdfImportController {

    private final PdfImportJobService jobService;

    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<PdfImportAcceptedDTO> importPdf(
        @RequestParam("pdf") MultipartFile pdf,
        @RequestParam("title") String title,
        @RequestParam("complexity") String complexity,
        Authentication authentication
    ) throws IOException {
        byte[] pdfBytes = pdf.getBytes();
        String authorId = authentication.getName();
        PdfImportJob job = jobService.submitJob(pdfBytes, title, complexity, authorId);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(new PdfImportAcceptedDTO(job.getJobId()));
    }

    @GetMapping("/{jobId}")
    public ResponseEntity<PdfImportStatusDTO> getJobStatus(@PathVariable String jobId) {
        PdfImportJob job = jobService.getJob(jobId);
        if (job == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(new PdfImportStatusDTO(
            job.getJobId(),
            job.getStatus().name(),
            job.getArticleId(),
            job.getErrorMessage()
        ));
    }
}