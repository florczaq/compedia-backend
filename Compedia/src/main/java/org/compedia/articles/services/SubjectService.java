package org.compedia.articles.services;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.compedia.articles.entities.Subject;
import org.compedia.articles.repositories.SubjectRepository;
import org.compedia.exception.article.IllegalArgumentCustomException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SubjectService {
    private final SubjectRepository subjectRepository;

    public List<Subject> getAllSubjectsNames() {
        return subjectRepository.findAll();
    }

    public Subject getSubjectById(int id) {
        return subjectRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Subject not found"));
    }

    public Subject getSubjectByName(String name) throws IllegalArgumentCustomException {
        if (name == null || name.isBlank())
            throw new IllegalArgumentCustomException("Subject name cannot be null or blank");
        return subjectRepository.findByName(name).orElseThrow(() -> new EntityNotFoundException("Subject not found"));
    }

}
