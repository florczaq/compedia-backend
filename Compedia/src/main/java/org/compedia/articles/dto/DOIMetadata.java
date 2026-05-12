package org.compedia.articles.dto;

import java.util.List;

public record DOIMetadata(String doi, String title, List<String> authors, String description) {
}
