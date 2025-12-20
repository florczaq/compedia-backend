package org.compedia.articles.services;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.compedia.articles.entities.Comment;
import org.compedia.articles.repositories.CommentRepository;
import org.compedia.exception.article.WrongArticleIdFormat;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CommentService {
    private final CommentRepository commentRepository;
    private final ArticleService articleService;
    
    public List<Comment> getCommentsForArticle (@NonNull String articleId) throws WrongArticleIdFormat {
        articleService.validateArticleId(articleId);
        return commentRepository.findByArticleId(articleId);
    }
    
}

