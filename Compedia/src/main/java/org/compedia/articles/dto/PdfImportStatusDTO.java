package org.compedia.articles.dto;

public record PdfImportStatusDTO(
    String jobId,
    String status,
    String articleId,
    String errorMessage
) {}