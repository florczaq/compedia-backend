package org.compedia.articles.services;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.Optional;

@Slf4j
@Component
public class GrobidClient {
    private static final int MAX_ATTEMPTS = 3;
    private static final long BACKOFF_MS = 1000;

    private final boolean enabled;
    private final String baseUrl;
    private final RestTemplate restTemplate;

    public GrobidClient(
        @Value("${pdf.import.grobid.enabled:true}") boolean enabled,
        @Value("${pdf.import.grobid.url:http://localhost:8070}") String baseUrl,
        @Value("${pdf.import.grobid.timeout-seconds:180}") int timeoutSeconds
    ) {
        this.enabled = enabled;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.restTemplate = new RestTemplateBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .readTimeout(Duration.ofSeconds(timeoutSeconds))
            .build();
    }

    public static GrobidClient disabled() {
        return new GrobidClient(false, "http://localhost:8070", 1);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isAlive() {
        if (!enabled) return false;
        try {
            return restTemplate.getForObject(baseUrl + "/api/isalive", String.class) != null;
        } catch (Exception e) {
            return false;
        }
    }

    public Optional<String> processFullText(byte[] pdf) {
        if (!enabled) return Optional.empty();

        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("input", new ByteArrayResource(pdf) {
            @Override
            public String getFilename() {
                return "article.pdf";
            }
        });
        form.add("teiCoordinates", "figure");
        form.add("consolidateHeader", "0");
        form.add("consolidateCitations", "0");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        headers.setAccept(java.util.List.of(MediaType.APPLICATION_XML, MediaType.TEXT_XML));

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                var response = restTemplate.postForEntity(
                    baseUrl + "/api/processFulltextDocument", new HttpEntity<>(form, headers), String.class);
                String body = response.getBody();
                if (response.getStatusCode().value() == HttpStatus.OK.value() && body != null && !body.isBlank()) {
                    return Optional.of(body);
                }
                log.warn("GROBID returned status {} without content", response.getStatusCode());
                return Optional.empty();
            } catch (HttpStatusCodeException e) {
                HttpStatusCode status = e.getStatusCode();
                if (status.value() == HttpStatus.SERVICE_UNAVAILABLE.value() && attempt < MAX_ATTEMPTS) {
                    sleep(BACKOFF_MS * attempt);
                    continue;
                }
                log.warn("GROBID failed with status {}: {}", status, e.getMessage());
                return Optional.empty();
            } catch (Exception e) {
                log.warn("GROBID is not available: {}", e.getMessage());
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
