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

    private static final String PDF_MAGIC = "%PDF";

    private final PdfImportJobService jobService;

    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<PdfImportAcceptedDTO> importPdf(
        @RequestParam("pdf") MultipartFile pdf,
        @RequestParam("title") String title,
        @RequestParam("complexity") String complexity,
        Authentication authentication
    ) throws IOException {
        if (!isPdf(pdf)) {
            return ResponseEntity.badRequest().build();
        }
        byte[] pdfBytes = pdf.getBytes();
        String authorId = authentication.getName();
        PdfImportJob job = jobService.submitJob(pdfBytes, title, complexity, authorId);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(new PdfImportAcceptedDTO(job.getJobId()));
    }

    @GetMapping("/{jobId}")
    public ResponseEntity<PdfImportStatusDTO> getJobStatus(
        @PathVariable String jobId,
        Authentication authentication
    ) {
        PdfImportJob job = jobService.getJob(jobId);
        if (job == null) {
            return ResponseEntity.notFound().build();
        }
        if (!job.getSubmittedBy().equals(authentication.getName())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(new PdfImportStatusDTO(
            job.getJobId(),
            job.getStatus().name(),
            job.getArticleId(),
            job.getErrorMessage()
        ));
    }

    private boolean isPdf(MultipartFile file) throws IOException {
        byte[] header = file.getInputStream().readNBytes(4);
        return header.length == 4 && new String(header).equals(PDF_MAGIC);
    }
}