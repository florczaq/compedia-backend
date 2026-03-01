package org.compedia.articles.DTO;


/**
 * DTO for article rating response.
 *
 * @param positive Number of positive ratings (likes).
 * @param negative Number of negative ratings (dislikes).
 */
public record RatingDTO(int positive, int negative) {
}
