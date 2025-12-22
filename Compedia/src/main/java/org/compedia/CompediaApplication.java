package org.compedia;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@RequiredArgsConstructor
@EnableScheduling
public class CompediaApplication {
    
    public static void main (String[] args) {
        SpringApplication.run(CompediaApplication.class, args);
        
    }
    
}
