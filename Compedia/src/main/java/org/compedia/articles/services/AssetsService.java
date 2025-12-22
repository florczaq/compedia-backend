package org.compedia.articles.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.compedia.articles.entities.AssetMetadata;
import org.compedia.articles.repositories.ArticleAssetRepository;
import org.compedia.exception.article.ArticleNotFoundException;
import org.compedia.exception.general.MissingArgumentException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AssetsService {
    
    private static final Path ASSETS_DIR = Paths.get(".", "assets").toAbsolutePath().normalize();
    private static final String[] EXTENSIONS = {"png", "jpg", "jpeg", "gif"};
    private final ArticleAssetRepository articleAssetRepository;
    private final ArticleService articleService;
    
    @Transactional
    public void uploadAssetMetadata (String assetId, String name, String articleId)
      throws MissingArgumentException, ArticleNotFoundException {
        if (assetId == null || assetId.isBlank()) {
            throw new MissingArgumentException("assetId is required");
        }
        
        if (articleId == null || articleId.isBlank()) {
            throw new MissingArgumentException("articleId is required");
        }
        
        articleService.validateArticlePresence(articleId);
        
        if (findAssetPath(assetId).isEmpty()) {
            throw new MissingArgumentException("No asset found for the given assetId");
        }
        
        AssetMetadata asset = new AssetMetadata(assetId, name, articleId);
        try {
            articleAssetRepository.save(asset);
        } catch (Exception e) {
            log.error("Failed to save asset metadata due to a transaction conflict: {}", e.getMessage());
        }
    }
    
    public Optional<byte[]> getAssetByIdBytes (String assetId) {
        return findAssetPath(assetId).flatMap(path -> {
            try {
                return Optional.of(Files.readAllBytes(path));
            } catch (IOException e) {
                log.warn("Failed to read asset bytes for id {} from path {}: {}", assetId, path, e.getMessage());
                return Optional.empty();
            }
        });
    }
    
    private Optional<Path> findAssetPath (String assetId) {
        if (assetId == null || assetId.isBlank()) {
            return Optional.empty();
        }
        
        for (String ext : EXTENSIONS) {
            Path candidate = ASSETS_DIR.resolve(assetId + "." + ext).normalize();
            if (!candidate.startsWith(ASSETS_DIR)) {
                log.warn("Rejected candidate path outside assets dir: {}", candidate);
                continue;
            }
            if (Files.exists(candidate) && Files.isRegularFile(candidate)) {
                return Optional.of(candidate);
            }
        }
        log.debug("No asset found for id {}", assetId);
        return Optional.empty();
    }
    
    public String uploadAsset (MultipartFile file) throws MissingArgumentException {
        if (file == null || file.isEmpty()) {
            throw new MissingArgumentException("No file provided or file is empty");
        }
        
        String originalFilename = file.getOriginalFilename();
        String extension = getExtension(file, originalFilename);
        
        final String normalizedExtension = extension;
        boolean allowed = normalizedExtension != null && Arrays
          .stream(EXTENSIONS)
          .anyMatch(ext -> ext.equalsIgnoreCase(normalizedExtension));
        
        if (!allowed) {
            throw new MissingArgumentException("Unsupported or missing file extension/content type");
        }
        
        String id = UUID.randomUUID().toString();
        
        try {
            Files.createDirectories(ASSETS_DIR);
        } catch (IOException e) {
            log.error("Failed to create assets directory {}: {}", ASSETS_DIR, e.getMessage());
            throw new RuntimeException("Failed to create assets directory", e);
        }
        
        Path target = ASSETS_DIR.resolve(id + "." + extension).normalize();
        if (!target.startsWith(ASSETS_DIR)) {
            log.error("Refusing to write asset outside assets directory: {}", target);
            throw new SecurityException("Invalid asset path");
        }
        
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target);
        } catch (IOException e) {
            log.error("Failed to write asset {} to disk: {}", target, e.getMessage());
            throw new RuntimeException("Failed to store asset", e);
        }
        
        log.info("Stored asset {} as {}", originalFilename, target);
        return id;
    }
    
    private String getExtension (MultipartFile file, String originalFilename) {
        String extension = null;
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase();
        }
        
        if (extension == null || extension.isBlank()) {
            String contentType = file.getContentType();
            if ("image/png".equalsIgnoreCase(contentType)) {
                extension = "png";
            } else if ("image/gif".equalsIgnoreCase(contentType)) {
                extension = "gif";
            } else if ("image/jpeg".equalsIgnoreCase(contentType) || "image/jpg".equalsIgnoreCase(contentType)) {
                extension = "jpg";
            }
        }
        return extension;
    }
    
}
