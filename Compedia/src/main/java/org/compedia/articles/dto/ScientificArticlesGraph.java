package org.compedia.articles.dto;

import org.compedia.articles.entities.ScientificArticle;

import java.util.List;

public record ScientificArticlesGraph(List<ScientificArticle> nodes, List<Edge> edges) {
}
