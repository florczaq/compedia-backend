package org.compedia.articles.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.entities.Subject;
import org.compedia.articles.services.SubjectService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class SubjectResolver {
    private final SubjectService service;
    
    @QueryMapping
    public List<Subject> subjects() {
        return service.getAllSubjectsNames();
    }
}
