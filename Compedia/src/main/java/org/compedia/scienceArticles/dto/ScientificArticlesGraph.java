package org.compedia.scienceArticles.dto;

import org.compedia.scienceArticles.entities.ScientificArticle;

import java.util.List;

public record ScientificArticlesGraph(List<ScientificArticle> nodes, List<Edge> edges) {
}
