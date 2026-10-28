package org.compedia.articles.services;

import org.compedia.articles.entities.Article;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.common.exceptions.ForbiddenOperationException;
import org.compedia.common.exceptions.UnsuccessfulOperationException;
import org.compedia.users.entities.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ArticleTagServiceTest {

    @Mock
    private ArticleService articleService;
    @Mock
    private ArticleRepository articleRepository;
    @Mock
    private OllamaClient ollamaClient;

    private ArticleTagService service;
    private Article article;

    @BeforeEach
    void setUp() throws Exception {
        service = new ArticleTagService(articleService, articleRepository, ollamaClient, 4, 2, 80, 1500);
        article = new Article().setId("abc123").setTitle("Probiotics and cancer cells")
            .setContent("# Intro\n\nLactobacillus strains reduce the growth of colon cancer cells. ![fig](asset-1) See [the study](https://example.org).")
            .setAuthor(new User().setId("author-1")).setTags(new ArrayList<>(List.of("old")));
        lenient().when(articleService.getArticleById("abc123")).thenReturn(article);
        lenient().when(articleRepository.findTagUsageExcluding(eq("abc123"), any(Pageable.class))).thenReturn(List.of(
            new Object[]{"probiotics", 5L}, new Object[]{"cancer", 3L}, new Object[]{"nutrition", 1L}));
    }

    @DisplayName("Should send the title, an excerpt and the other articles' tags, and save the cleaned answer")
    @Test
    void generatesTagsFromTheContentAndTheExistingTags() throws Exception {
        when(ollamaClient.generate(any(), eq(List.of()))).thenReturn(Optional.of("Probiotic, cancer, Cell biology"));
        Article updated = new Article().setId("abc123");
        when(articleService.updateTags("abc123", "author-1", List.of("probiotics", "cancer", "cell biology"))).thenReturn(updated);

        Article result = service.generateTags("abc123", "author-1");

        assertSame(updated, result);
        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(ollamaClient).generate(prompt.capture(), eq(List.of()));
        assertTrue(prompt.getValue().contains("Existing tags, most used first: probiotics, cancer, nutrition."), prompt.getValue());
        assertTrue(prompt.getValue().contains("Title: Probiotics and cancer cells"), prompt.getValue());
        assertTrue(prompt.getValue().contains("Lactobacillus strains reduce the growth"), prompt.getValue());
        assertFalse(prompt.getValue().contains("asset-1"), "image links must not be sent");
        assertFalse(prompt.getValue().contains("https://"), "urls must not be sent");
    }

    @DisplayName("Should replace tags the article already has with the newly generated ones")
    @Test
    void replacesExistingTags() throws Exception {
        when(ollamaClient.generate(any(), any())).thenReturn(Optional.of("cancer, nutrition"));
        when(articleService.updateTags(any(), any(), any())).thenReturn(article);

        service.generateTags("abc123", "author-1");

        verify(articleService).updateTags("abc123", "author-1", List.of("cancer", "nutrition"));
    }

    @DisplayName("Should ask for tags without any existing ones when the database has none")
    @Test
    void worksWithoutExistingTags() throws Exception {
        when(articleRepository.findTagUsageExcluding(eq("abc123"), any(Pageable.class))).thenReturn(List.of());
        when(ollamaClient.generate(any(), any())).thenReturn(Optional.of("medicine, health, biology"));
        when(articleService.updateTags(any(), any(), any())).thenReturn(article);

        service.generateTags("abc123", "author-1");

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(ollamaClient).generate(prompt.capture(), any());
        assertTrue(prompt.getValue().contains("Existing tags, most used first: none yet."), prompt.getValue());
        verify(articleService).updateTags("abc123", "author-1", List.of("medicine", "health"));
    }

    @DisplayName("Should ask for the field of study first, then subfields, with the rules and examples")
    @Test
    void promptAsksForFieldOfStudyFirst() throws Exception {
        when(ollamaClient.generate(any(), any())).thenReturn(Optional.of("medicine, cancer"));
        when(articleService.updateTags(any(), any(), any())).thenReturn(article);

        service.generateTags("abc123", "author-1");

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(ollamaClient).generate(captor.capture(), any());
        String prompt = captor.getValue();
        assertTrue(prompt.contains("The field of study the article belongs to"), prompt);
        assertTrue(prompt.contains("Then one or two subfields or main topics"), prompt);
        assertTrue(prompt.contains("Give 3 to 4 tags"), prompt);
        assertTrue(prompt.contains("Add at most 2 new tags"), prompt);
        assertTrue(prompt.contains("Never use names of specific things"), prompt);
        assertTrue(prompt.contains("Write every tag in English and in lower case, even when the article is written in another language"), prompt);
        assertTrue(prompt.contains("Tags: mathematics, calculus, integrals"), prompt);
        assertTrue(prompt.endsWith("Tags:"), prompt);
    }

    @DisplayName("Should keep the field of study first and add a missing field and a missing topic")
    @Test
    void keepsTheFieldOfStudyFirst() throws Exception {
        when(ollamaClient.generate(any(), any())).thenReturn(Optional.of("Medicine, Cancer, Oncology, Microbiology"));
        when(articleService.updateTags(any(), any(), any())).thenReturn(article);

        service.generateTags("abc123", "author-1");

        verify(articleService).updateTags("abc123", "author-1", List.of("medicine", "cancer", "oncology"));
    }

    @DisplayName("Should not call Ollama for someone who is not the author")
    @Test
    void rejectsOtherUsers() {
        assertThrows(ForbiddenOperationException.class, () -> service.generateTags("abc123", "someone-else"));

        verify(ollamaClient, never()).generate(any(), any());
    }

    @DisplayName("Should keep the current tags and report TAGS_UNAVAILABLE when Ollama fails")
    @Test
    void reportsOllamaFailure() throws Exception {
        when(ollamaClient.generate(any(), any())).thenReturn(Optional.empty());

        var error = assertThrows(UnsuccessfulOperationException.class, () -> service.generateTags("abc123", "author-1"));

        assertEquals(ArticleTagService.TAGS_UNAVAILABLE, error.getErrorCode());
        verify(articleService, never()).updateTags(any(), any(), any());
    }

    @DisplayName("Should keep the current tags when the answer has no usable tag")
    @Test
    void reportsUnusableAnswer() throws Exception {
        when(ollamaClient.generate(any(), any())).thenReturn(Optional.of("I cannot determine suitable tags for this text, sorry."));

        var error = assertThrows(UnsuccessfulOperationException.class, () -> service.generateTags("abc123", "author-1"));

        assertEquals(ArticleTagService.TAGS_UNAVAILABLE, error.getErrorCode());
        verify(articleService, never()).updateTags(any(), any(), any());
    }

    @DisplayName("Should strip markup and cut the excerpt at a word boundary")
    @Test
    void excerptIsPlainAndShort() {
        String excerpt = ArticleTagService.excerpt("## Title\n\n**bold** text ![img](a-b) and [link](http://x.y) end of the long text", 30);

        assertEquals("Title bold text and link end", excerpt);
        assertEquals("", ArticleTagService.excerpt(null, 30));
    }
}
