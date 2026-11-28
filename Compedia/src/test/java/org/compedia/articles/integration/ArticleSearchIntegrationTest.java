package org.compedia.articles.integration;

import org.compedia.articles.dto.PagedArticlesDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.entities.ArticleRating;
import org.compedia.articles.enums.ArticleComplexity;
import org.compedia.articles.repositories.ArticleRatingRepository;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.articles.services.ArticleCacheService;
import org.compedia.articles.services.ArticleService;
import org.compedia.common.exceptions.IllegalArgumentCustomException;
import org.compedia.users.entities.Role;
import org.compedia.users.entities.User;
import org.compedia.users.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Runs ArticleService.getAllArticles against a real (H2) database and the real cache, outside of any transaction,
 * exactly like a GraphQL request does: entities come back detached, so lazily loaded collections would blow up.
 */
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:article-search",
    "spring.jpa.properties.hibernate.hbm2ddl.create_namespaces=true",
    "spring.jpa.show-sql=false"
})
@ActiveProfiles("test")
class ArticleSearchIntegrationTest {

    @Autowired private ArticleService service;
    @Autowired private ArticleCacheService cacheService;
    @Autowired private ArticleRepository articleRepository;
    @Autowired private ArticleRatingRepository ratingRepository;
    @Autowired private UserRepository userRepository;

    private static final LocalDateTime BASE = LocalDateTime.of(2026, 1, 1, 12, 0);

    private User student;
    private User professor;
    private User voter;

    @BeforeEach
    void seed() {
        ratingRepository.deleteAll();
        articleRepository.deleteAll();
        userRepository.deleteAll();

        student = user("Stan Student", "stan@student.pk.edu.pl", Role.STUDENT);
        professor = user("Piotr Professor", "piotr@pk.edu.pl", Role.PROFESSOR);
        voter = user("Vera Voter", "vera@example.com", Role.USER);

        // datePosted grows with the id: a < b < c < d < e < f
        Article a = article("AAAAAA", "Intro to Linguistics", "Words and their meaning", 0, ArticleComplexity.SIMPLE, student, "linguistics", "language");
        Article b = article("BBBBBB", "Syntax trees", "How sentences are built", 1, ArticleComplexity.INTERMEDIATE, professor, "Linguistics", "syntax");
        Article c = article("CCCCCC", "Quantum computing", "Qubits and gates", 2, ArticleComplexity.COMPLEX, professor, "physics", "computing");
        Article d = article("DDDDDD", "Sorting algorithms", "Quicksort beats bubble sort", 3, ArticleComplexity.SIMPLE, student, "algorithms", "computing");
        Article e = article("EEEEEE", "100% discount", "Snake_case and wildcards", 4, ArticleComplexity.INTERMEDIATE, voter, "pricing");
        Article f = article("FFFFFF", "Untagged note", "Nothing to see", 5, ArticleComplexity.COMPLEX, student);

        // rating score: a = +2, b = -1, c = 0 (no votes), d = +1, e/f = 0
        vote(a, true);
        vote(a, true, professor);
        vote(b, false);
        vote(d, true);

        cacheService.evictAllArticles();
    }

    // ---------- no search ----------

    @DisplayName("No criteria returns every article with its tags readable outside a session")
    @Test
    void returnsEverything() throws Exception {
        PagedArticlesDTO page = search(null, null, null, null, null, null, 0, 10);

        assertEquals(6, page.totalElements());
        assertEquals(List.of("linguistics", "language"), byId(page, "AAAAAA").getTags());
        assertEquals("Stan Student", byId(page, "AAAAAA").getAuthor().getName());
    }

    @DisplayName("Tag filter is case-insensitive, trimmed and works on the cached list")
    @Test
    void filtersByTag() throws Exception {
        assertEquals(ids("AAAAAA", "BBBBBB"), idsOf(search(null, null, "linguistics", null, null, null, 0, 10)));
        assertEquals(ids("AAAAAA", "BBBBBB"), idsOf(search(null, null, "  LINGUISTICS ", null, null, null, 0, 10)));
        assertEquals(ids("CCCCCC", "DDDDDD"), idsOf(search(null, null, "computing", null, null, null, 0, 10)));
        assertEquals(ids(), idsOf(search(null, null, "nonexistent", null, null, null, 0, 10)));
        // second call is served from the cache
        assertEquals(ids("AAAAAA", "BBBBBB"), idsOf(search(null, null, "linguistics", null, null, null, 0, 10)));
    }

    @DisplayName("Blank tag and blank complexity are ignored")
    @Test
    void blankFiltersAreIgnored() throws Exception {
        assertEquals(6, search(null, "", "  ", null, null, null, 0, 10).totalElements());
    }

    @DisplayName("Complexity filter keeps only that level; an unknown level is ignored by the filter")
    @Test
    void filtersByComplexity() throws Exception {
        assertEquals(ids("AAAAAA", "DDDDDD"), idsOf(search(null, "SIMPLE", null, null, null, null, 0, 10)));
        assertEquals(ids("BBBBBB", "EEEEEE"), idsOf(search(null, "INTERMEDIATE", null, null, null, null, 0, 10)));
        assertEquals(ids("CCCCCC", "FFFFFF"), idsOf(search(null, "COMPLEX", null, null, null, null, 0, 10)));
    }

    @DisplayName("Author role filter keeps only articles by authors with that role")
    @Test
    void filtersByAuthorRole() throws Exception {
        assertEquals(ids("AAAAAA", "DDDDDD", "FFFFFF"), idsOf(search(null, null, null, Role.STUDENT, null, null, 0, 10)));
        assertEquals(ids("BBBBBB", "CCCCCC"), idsOf(search(null, null, null, Role.PROFESSOR, null, null, 0, 10)));
        assertEquals(ids("EEEEEE"), idsOf(search(null, null, null, Role.USER, null, null, 0, 10)));
        assertEquals(ids(), idsOf(search(null, null, null, Role.ADMIN, null, null, 0, 10)));
    }

    // ---------- text search ----------

    @DisplayName("Search matches title, content and tags, case-insensitively")
    @Test
    void searchesTitleContentAndTags() throws Exception {
        assertEquals(ids("AAAAAA"), idsOf(search("intro", null, null, null, null, null, 0, 10)));
        assertEquals(ids("CCCCCC"), idsOf(search("QUBITS", null, null, null, null, null, 0, 10)));
        assertEquals(ids("DDDDDD"), idsOf(search("algorithms", null, null, null, null, null, 0, 10)));
        assertEquals(ids(), idsOf(search("zzzzzz", null, null, null, null, null, 0, 10)));
    }

    @DisplayName("Blank search behaves like no search")
    @Test
    void blankSearch() throws Exception {
        assertEquals(6, search("   ", null, null, null, null, null, 0, 10).totalElements());
    }

    @DisplayName("Search results are newest first and expose tags and author outside a session")
    @Test
    void searchResultsAreUsable() throws Exception {
        PagedArticlesDTO page = search("linguistics", null, null, null, null, null, 0, 10);

        assertEquals(List.of("BBBBBB", "AAAAAA"), idsOf(page));
        assertEquals(List.of("Linguistics", "syntax"), page.content().get(0).getTags());
        assertEquals("Piotr Professor", page.content().get(0).getAuthor().getName());
    }

    @DisplayName("Search also finds articles through similar tags")
    @Test
    void searchesBySimilarTag() throws Exception {
        // "computing" appears only as a tag on D; C has it in the title as well
        assertEquals(ids("DDDDDD", "CCCCCC"), idsOf(search("computing", null, null, null, null, null, 0, 10)));
    }

    @DisplayName("LIKE wildcards in the query are matched literally")
    @Test
    void escapesWildcards() throws Exception {
        assertEquals(ids("EEEEEE"), idsOf(search("100%", null, null, null, null, null, 0, 10)));
        assertEquals(ids("EEEEEE"), idsOf(search("snake_case", null, null, null, null, null, 0, 10)));
        assertEquals(ids("EEEEEE"), idsOf(search("%", null, null, null, null, null, 0, 10)));
        assertEquals(ids(), idsOf(search("snake_cas_", null, null, null, null, null, 0, 10)));
    }

    // ---------- search combined with filters ----------

    @DisplayName("Search combined with a tag filter")
    @Test
    void searchWithTag() throws Exception {
        assertEquals(ids("AAAAAA"), idsOf(search("linguistics", null, "language", null, null, null, 0, 10)));
        assertEquals(ids("BBBBBB"), idsOf(search("linguistics", null, "syntax", null, null, null, 0, 10)));
        assertEquals(ids(), idsOf(search("linguistics", null, "physics", null, null, null, 0, 10)));
    }

    @DisplayName("Search combined with complexity")
    @Test
    void searchWithComplexity() throws Exception {
        assertEquals(ids("AAAAAA"), idsOf(search("linguistics", "SIMPLE", null, null, null, null, 0, 10)));
        assertEquals(ids("BBBBBB"), idsOf(search("linguistics", "INTERMEDIATE", null, null, null, null, 0, 10)));
        assertEquals(ids(), idsOf(search("linguistics", "COMPLEX", null, null, null, null, 0, 10)));
    }

    @DisplayName("Search combined with author role")
    @Test
    void searchWithAuthorRole() throws Exception {
        assertEquals(ids("AAAAAA"), idsOf(search("linguistics", null, null, Role.STUDENT, null, null, 0, 10)));
        assertEquals(ids("BBBBBB"), idsOf(search("linguistics", null, null, Role.PROFESSOR, null, null, 0, 10)));
        assertEquals(ids(), idsOf(search("linguistics", null, null, Role.ADMIN, null, null, 0, 10)));
    }

    @DisplayName("Search with every filter at once")
    @Test
    void searchWithEverything() throws Exception {
        PagedArticlesDTO page = search("linguistics", "SIMPLE", "language", Role.STUDENT, "title", true, 0, 5);

        assertEquals(ids("AAAAAA"), idsOf(page));
        assertEquals(1, page.totalElements());
    }

    // ---------- sorting ----------

    @DisplayName("Sorts by each allowed field, ascending and descending")
    @Test
    void sortsByEveryField() throws Exception {
        assertEquals(List.of("AAAAAA", "BBBBBB", "CCCCCC", "DDDDDD", "EEEEEE", "FFFFFF"), idsOf(search(null, null, null, null, "id", true, 0, 10)));
        assertEquals(List.of("FFFFFF", "EEEEEE", "DDDDDD", "CCCCCC", "BBBBBB", "AAAAAA"), idsOf(search(null, null, null, null, "id", false, 0, 10)));

        // titles: "100% discount" < "Intro..." < "Quantum..." < "Sorting..." < "Syntax..." < "Untagged..."
        assertEquals(List.of("EEEEEE", "AAAAAA", "CCCCCC", "DDDDDD", "BBBBBB", "FFFFFF"), idsOf(search(null, null, null, null, "title", true, 0, 10)));
        assertEquals(List.of("FFFFFF", "BBBBBB", "DDDDDD", "CCCCCC", "AAAAAA", "EEEEEE"), idsOf(search(null, null, null, null, "title", false, 0, 10)));

        assertEquals(List.of("AAAAAA", "BBBBBB", "CCCCCC", "DDDDDD", "EEEEEE", "FFFFFF"), idsOf(search(null, null, null, null, "datePosted", true, 0, 10)));
        assertEquals(List.of("FFFFFF", "EEEEEE", "DDDDDD", "CCCCCC", "BBBBBB", "AAAAAA"), idsOf(search(null, null, null, null, "datePosted", false, 0, 10)));

        // stable sort keeps id order inside a complexity level
        assertEquals(List.of("AAAAAA", "DDDDDD", "BBBBBB", "EEEEEE", "CCCCCC", "FFFFFF"), idsOf(search(null, null, null, null, "complexity", true, 0, 10)));
        assertEquals(List.of("CCCCCC", "FFFFFF", "BBBBBB", "EEEEEE", "AAAAAA", "DDDDDD"), idsOf(search(null, null, null, null, "complexity", false, 0, 10)));

        // scores: a = +2, d = +1, c/e/f = 0, b = -1
        assertEquals("AAAAAA", idsOf(search(null, null, null, null, "rating", false, 0, 10)).get(0));
        assertEquals("BBBBBB", idsOf(search(null, null, null, null, "rating", true, 0, 10)).get(0));

        // vote counts: a = 2, b = 1, d = 1, others 0
        assertEquals("AAAAAA", idsOf(search(null, null, null, null, "ratingCount", false, 0, 10)).get(0));
        assertEquals(List.of("CCCCCC", "EEEEEE", "FFFFFF"), idsOf(search(null, null, null, null, "ratingCount", true, 0, 10)).subList(0, 3));
    }

    @DisplayName("Sorting defaults to ascending when the direction is omitted")
    @Test
    void defaultsToAscending() throws Exception {
        assertEquals(idsOf(search(null, null, null, null, "id", true, 0, 10)), idsOf(search(null, null, null, null, "id", null, 0, 10)));
    }

    @DisplayName("Sorting search results works too")
    @Test
    void sortsSearchResults() throws Exception {
        assertEquals(List.of("AAAAAA", "BBBBBB"), idsOf(search("linguistics", null, null, null, "id", true, 0, 10)));
        assertEquals(List.of("BBBBBB", "AAAAAA"), idsOf(search("linguistics", null, null, null, "id", false, 0, 10)));
        assertEquals(List.of("AAAAAA", "BBBBBB"), idsOf(search("linguistics", null, null, null, "rating", false, 0, 10)));
    }

    @DisplayName("An unknown sort field is rejected")
    @Test
    void rejectsUnknownSortField() {
        assertThrows(IllegalArgumentCustomException.class, () -> search(null, null, null, null, "bogus", true, 0, 10));
        assertThrows(IllegalArgumentCustomException.class, () -> search("linguistics", null, null, null, "bogus", true, 0, 10));
    }

    // ---------- paging ----------

    @DisplayName("Pages are sliced after filtering and sorting, with correct totals")
    @Test
    void pages() throws Exception {
        PagedArticlesDTO first = search(null, null, null, null, "id", true, 0, 4);
        PagedArticlesDTO second = search(null, null, null, null, "id", true, 1, 4);
        PagedArticlesDTO beyond = search(null, null, null, null, "id", true, 5, 4);

        assertEquals(List.of("AAAAAA", "BBBBBB", "CCCCCC", "DDDDDD"), idsOf(first));
        assertEquals(List.of("EEEEEE", "FFFFFF"), idsOf(second));
        assertEquals(List.of(), idsOf(beyond));
        assertEquals(6, first.totalElements());
        assertEquals(2, first.totalPages());
        assertEquals(1, second.page());
        assertEquals(4, second.size());
    }

    @DisplayName("Paging applies to search results")
    @Test
    void pagesSearchResults() throws Exception {
        PagedArticlesDTO first = search("linguistics", null, null, null, "id", true, 0, 1);
        PagedArticlesDTO second = search("linguistics", null, null, null, "id", true, 1, 1);

        assertEquals(List.of("AAAAAA"), idsOf(first));
        assertEquals(List.of("BBBBBB"), idsOf(second));
        assertEquals(2, first.totalElements());
        assertEquals(2, first.totalPages());
    }

    // ---------- helpers ----------

    private PagedArticlesDTO search(String search, String complexity, String tag, Role authorRole,
                                    String sortBy, Boolean ascending, int page, int size)
        throws IllegalArgumentCustomException {
        return service.getAllArticles(search, page, size, sortBy, ascending, complexity, tag, authorRole);
    }

    private User user(String name, String email, Role role) {
        return userRepository.save(new User().setName(name).setEmail(email).setPassword("x").setRole(role).setTermsAccepted(true));
    }

    private Article article(String id, String title, String content, int dayOffset, ArticleComplexity complexity,
                            User author, String... tags) {
        Article article = new Article()
            .setTitle(title)
            .setContent(content)
            .setDatePosted(BASE.plusDays(dayOffset))
            .setAuthor(author)
            .setComplexity(complexity)
            .setTags(List.of(tags));
        article.setId(id);
        return articleRepository.save(article);
    }

    private void vote(Article article, boolean positive) {
        vote(article, positive, voter);
    }

    private void vote(Article article, boolean positive, User by) {
        ratingRepository.save(new ArticleRating(by, positive, article));
    }

    private static List<String> ids(String... ids) {
        return List.of(ids);
    }

    private static List<String> idsOf(PagedArticlesDTO page) {
        return page.content().stream().map(Article::getId).toList();
    }

    private static Article byId(PagedArticlesDTO page, String id) {
        return page.content().stream().filter(a -> a.getId().equals(id)).findFirst().orElseThrow();
    }
}
