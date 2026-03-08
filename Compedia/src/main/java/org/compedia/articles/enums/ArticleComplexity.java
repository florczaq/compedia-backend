package org.compedia.articles.enums;

/**
 * Enum representing the complexity level of an article.
 * This can be used to categorize content based on their difficulty or depth of content.
 */
public enum ArticleComplexity {
    //Order must be preserved from easiest to hardest,
    // as it is used for filtering and sorting
    SIMPLE,
    INTERMEDIATE,
    COMPLEX
}
