package org.compedia.articles.resolvers;

import org.compedia.articles.entities.Subject;
import org.compedia.articles.services.SubjectService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class SubjectResolverTest {
    
    @Mock
    private SubjectService service;
    
    @InjectMocks
    private SubjectResolver resolver;
    
    public SubjectResolverTest () {
        MockitoAnnotations.openMocks(this);
    }
    
    @DisplayName("Should return all subjects when service provides them")
    @Test
    void subjectsReturnsAllSubjects () {
        List<Subject> mockSubjects = List.of(new Subject(), new Subject());
        when(service.getAllSubjectsNames()).thenReturn(mockSubjects);
        
        List<Subject> result = resolver.subjects();
        
        assertEquals(mockSubjects, result);
        verify(service, times(1)).getAllSubjectsNames();
    }
    
    @DisplayName("Should return an empty list when no subjects are available")
    @Test
    void subjectsReturnsEmptyListWhenNoSubjectsAvailable () {
        when(service.getAllSubjectsNames()).thenReturn(List.of());
        
        List<Subject> result = resolver.subjects();
        
        assertEquals(0, result.size());
        verify(service, times(1)).getAllSubjectsNames();
    }
}
