package org.compedia.articles.services;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.dto.DOIMetadata;
import org.compedia.exception.article.IllegalArgumentCustomException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DOIService {
    private RestTemplate restTemplate;
    private String apiUrl;

    public DOIService(@Value("${external.api.doi}") String apiUrl) {
        this.restTemplate = new RestTemplate();
        this.apiUrl = apiUrl;
    }

    @Cacheable(value = "doiMetadataCache", key = "#doi")
    public DOIMetadata getDOIMetadata(String doi) throws IllegalArgumentCustomException {
        ResponseEntity<String> response = restTemplate.getForEntity(apiUrl + "/" + doi, String.class);

        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            throw new IllegalArgumentCustomException("Failed to fetch DOI metadata for DOI: " + doi);
        }

        Document doc = Jsoup.parse(response.getBody());
        String title = doc.select("meta[name=citation_title]")
            .attr("content");

        String abstractText = doc.select("meta[name=citation_abstract]")
            .attr("content");

        List<String> authors = doc.select("meta[name=citation_author]")
            .eachAttr("content");


        return new DOIMetadata(doi, title, authors, abstractText);

    }
}
