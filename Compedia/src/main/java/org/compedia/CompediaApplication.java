package org.compedia;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Compedia is an open-source application for sharing and discovering knowledge. It allows users to create,
 * organize, and share articles on various topics. The application is designed to be user-friendly and
 * encourages collaboration among users. Focused on topics and subjects from Cracow University of Technology.
 * Users can create and edit articles, add images and videos, and participate in discussions.
 *
 * @author Mikołaj Florczak
 * @version 1.0
 */

@SpringBootApplication
@RequiredArgsConstructor
@EnableScheduling
public class CompediaApplication {
    
    public static void main (String[] args) {
        SpringApplication.run(CompediaApplication.class, args);
    }
    
}
