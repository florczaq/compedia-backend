package org.compedia;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@RequiredArgsConstructor
public class CompediaApplication {
    
    public static void main (String[] args) {
        SpringApplication.run(CompediaApplication.class, args);
        
    }
    
}
