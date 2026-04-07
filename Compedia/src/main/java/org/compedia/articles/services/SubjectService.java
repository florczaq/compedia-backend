package org.compedia.articles.services;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.compedia.articles.entities.Subject;
import org.compedia.articles.repositories.SubjectRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SubjectService {
    private final SubjectRepository repository;
    
    public List<Subject> getAllSubjectsNames () {
        return repository.findAll();
    }
    
    public Subject getSubjectById (int id) {
        return repository.findById(id).orElseThrow(() -> new EntityNotFoundException("Subject not found"));
    }
}
