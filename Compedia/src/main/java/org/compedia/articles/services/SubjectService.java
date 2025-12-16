package org.compedia.articles.services;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.entities.Subject;
import org.compedia.articles.repositories.SubjectRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SubjectService {
    private final SubjectRepository repository;
    
    public List<Subject> getAllSubjectsNames() {
        return repository.findAll();
    }
}
