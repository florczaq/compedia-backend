package org.compedia.articles.services;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.entities.ScientificArticle;
import org.compedia.articles.repositories.ScienceArtRepository;
import org.compedia.exception.article.IllegalArgumentCustomException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ScienceArtService {
    private RestTemplate restTemplate;
    private String apiUrl;
    private final ScienceArtRepository scienceArtRepository;

    @Autowired
    public ScienceArtService(@Value("${external.api.doi}") String apiUrl, ScienceArtRepository scienceArtRepository) {
        this.restTemplate = new RestTemplate();
        this.apiUrl = apiUrl;
        this.scienceArtRepository = scienceArtRepository;
    }

    @Cacheable(value = "scienceArtMetadataCache", key = "#doi")
    public ScientificArticle getDOIMetadata(String doi) throws IllegalArgumentCustomException {

        ScientificArticle sa = this.getScientificArticleFromDatabase(doi);

        if (sa != null) {
            return sa;
        }

        ResponseEntity<String> response = restTemplate.getForEntity(apiUrl + "/" + doi, String.class);

        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            throw new IllegalArgumentCustomException("Failed to fetch metadata for DOI: " + doi);
        }

        Document doc = Jsoup.parse(response.getBody());
        String title = doc.select("meta[name=citation_title]")
            .attr("content");

        String abstractText = Jsoup.parse(
            doc.select("meta[name=citation_abstract]").attr("content")
        ).text();

        List<String> authors = doc.select("meta[name=citation_author]")
            .eachAttr("content");

        sa = new ScientificArticle().
            setDoi(doi)
            .setTitle(title)
            .setDescription(abstractText)
            .setAuthors(authors)
            .setUrl(apiUrl + "/" + doi);

        scienceArtRepository.save(sa);

        return sa;
    }

    private ScientificArticle getScientificArticleFromDatabase(String doi) {
        return scienceArtRepository.findById(doi).orElse(null);
    }

}
