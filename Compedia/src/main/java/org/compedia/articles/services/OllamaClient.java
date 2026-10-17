package org.compedia.articles.services;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
public class OllamaClient {
    private final OllamaRequestQueue queue;
    private final String baseUrl;
    private final String model;
    private final int numCtx;
    private final RestTemplate restTemplate;
    private final HttpHeaders jsonHeaders;

    public OllamaClient(
        OllamaRequestQueue queue,
        @Value("${ollama.base-url}") String baseUrl,
        @Value("${ollama.model:llava:7b-v1.6-mistral-q4_0}") String model,
        @Value("${ollama.num-ctx:2048}") int numCtx,
        @Value("${pdf.import.ollama.timeout-seconds:120}") int timeoutSeconds
    ) {
        this.queue = queue;
        this.baseUrl = baseUrl;
        this.model = model;
        this.numCtx = numCtx;
        this.restTemplate = new RestTemplateBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .readTimeout(Duration.ofSeconds(timeoutSeconds))
            .build();
        this.jsonHeaders = new HttpHeaders();
        this.jsonHeaders.setContentType(MediaType.APPLICATION_JSON);
    }

    public Optional<String> generate(String prompt, List<byte[]> images) {
        Map<String, Object> body = Map.of(
            "model", model,
            "prompt", prompt,
            "images", images.stream().map(image -> Base64.getEncoder().encodeToString(image)).toList(),
            "stream", false,
            "options", Map.of("num_ctx", numCtx)
        );
        try {
            return queue.call(() -> {
                Map<?, ?> response = restTemplate.postForObject(
                    baseUrl + "/api/generate",
                    new HttpEntity<>(body, jsonHeaders),
                    Map.class
                );
                if (response == null || response.get("response") == null) return Optional.<String>empty();
                return Optional.of(response.get("response").toString());
            });
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Ollama API call interrupted");
            return Optional.empty();
        } catch (Exception e) {
            log.error("Ollama API call failed: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
