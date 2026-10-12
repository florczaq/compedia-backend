package org.compedia.assets.services;

import jakarta.annotation.PostConstruct;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.compedia.common.annotations.ValidArticle;
import org.compedia.articles.entities.Article;
import org.compedia.assets.entities.AssetMetadata;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.assets.repositories.ArticleAssetRepository;
import org.compedia.common.exceptions.general.ForbiddenOperationException;
import org.compedia.common.exceptions.general.MissingArgumentException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Validated
public class AssetsService {
    
    @Value("${assets.path:./assets}")
    private String assetsPathRaw;
    private Path assetsDir;
    private static final String[] EXTENSIONS = {"png", "jpg", "jpeg", "gif"};
    private final ArticleRepository articleRepository;
    private final ArticleAssetRepository articleAssetRepository;
    private final CacheManager cacheManager;
    
    protected Path getAssetsDir () {
        return assetsDir;
    }
    
    @PostConstruct
    private void init () {
        this.assetsDir = Paths.get(assetsPathRaw).toAbsolutePath().normalize();
    }
    
    @Transactional
    public void uploadAssetMetadata (String assetId,
      String name,
      @ValidArticle String articleId,
      String requesterUserId
    )
      throws MissingArgumentException, ForbiddenOperationException {
        validateAssetMetadataParameters(assetId, articleId);

        validateAssetDoesntAlreadyExists(assetId);

        saveAssetMetadata(assetId, name, articleId, requesterUserId);
    }
    
    public String saveAssetFromBytes (byte[] bytes, String extension) throws IOException, MissingArgumentException {
        validateFileExtension(extension);
        String id = UUID.randomUUID().toString();
        ensureAssetsDirectoryExists();
        Path target = buildAndValidateTargetPath(id, extension);
        Files.write(target, bytes);
        Objects.requireNonNull(cacheManager.getCache("assets")).put(id, bytes);
        log.info("Stored PDF-extracted asset {}", target);
        return id;
    }

    @Transactional
    public AssetMetadata renameAsset (String assetId, String newName, String requesterUserId)
      throws MissingArgumentException, ForbiddenOperationException {
        AssetMetadata asset = articleAssetRepository.findById(assetId)
          .orElseThrow(() -> new MissingArgumentException("No asset found for the given assetId"));

        var author = asset.getArticle().getAuthor();
        if (author == null || !author.getId().equals(requesterUserId)) {
            throw new ForbiddenOperationException("Only the article author can rename this image");
        }
        AssetMetadata renamed = new AssetMetadata(asset.getId(), newName, asset.getArticle());
        return articleAssetRepository.save(renamed);
    }

    @Cacheable(value = "assets", key = "#assetId")
    public Optional<byte[]> getAssetByIdBytes (String assetId) {
        return findAssetPath(assetId).flatMap(this::readAssetBytes);
    }
    
    private Optional<Path> findAssetPath (String assetId) {
        if (assetId == null || assetId.isBlank()) {
            return Optional.empty();
        }
        
        for (String ext : EXTENSIONS) {
            Path candidate = buildAssetPath(assetId, ext);
            if (!isPathSafe(candidate)) {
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
    
    @Transactional
    public String uploadAsset (MultipartFile file) throws MissingArgumentException, IOException {
        validateUploadedFile(file);
        
        String originalFilename = file.getOriginalFilename();
        String extension = getExtension(file, originalFilename);
        
        validateFileExtension(extension);
        validateImageSignature(file.getBytes());
        
        String id = UUID.randomUUID().toString();
        ensureAssetsDirectoryExists();
        
        Path target = buildAndValidateTargetPath(id, extension);
        writeAssetToDisk(file, target);
        
        //Upload asset to cache after writing to disk for faster retrievals
        Objects.requireNonNull(cacheManager.getCache("assets")).put(id, file.getBytes());
        
        log.info("Stored asset {} as {}", originalFilename, target);
        return id;
    }
    
    private String getExtension (MultipartFile file, String originalFilename) {
        String extension = extractExtensionFromFilename(originalFilename);
        
        if (extension == null || extension.isBlank()) {
            extension = extractExtensionFromContentType(file.getContentType());
        }
        return extension;
    }
    
    
    private void validateAssetMetadataParameters (String assetId, String articleId)
      throws MissingArgumentException {
        if (assetId == null || assetId.isBlank()) {
            throw new MissingArgumentException("assetId is required");
        }
        if (articleId == null || articleId.isBlank()) {
            throw new MissingArgumentException("articleId is required");
        }
    }
    
    private void validateAssetDoesntAlreadyExists (String assetId) throws MissingArgumentException {
        if (findAssetPath(assetId).isEmpty()) {
            throw new MissingArgumentException("No asset found for the given assetId");
        }
    }
    
    private void saveAssetMetadata (String assetId, String name, String articleId, String requesterUserId)
      throws MissingArgumentException, ForbiddenOperationException {
        Article article = articleRepository.findById(articleId)
          .orElseThrow(() -> new MissingArgumentException("No article found for the given articleId"));

        String authorId = article.getAuthor() != null ? article.getAuthor().getId() : null;
        if (authorId == null || !authorId.equals(requesterUserId)) {
            throw new ForbiddenOperationException("Only the article author can add images to this article");
        }

        // The asset id is the primary key, so saving would move an image that another article already uses
        var existing = articleAssetRepository.findById(assetId);
        if (existing.isPresent() && !existing.get().getArticle().getId().equals(articleId)) {
            throw new ForbiddenOperationException("This image is already used by another article");
        }

        AssetMetadata asset = new AssetMetadata(assetId, name, article);
        articleAssetRepository.save(asset);
    }
    
    private Optional<byte[]> readAssetBytes (Path path) {
        try {
            return Optional.of(Files.readAllBytes(path));
        } catch (IOException e) {
            log.warn("Failed to read asset bytes from path {}: {}", path, e.getMessage());
            return Optional.empty();
        }
    }
    
    private Path buildAssetPath (String assetId, String extension) {
        return getAssetsDir().resolve(assetId + "." + extension).normalize();
    }
    
    /**
     * Ensure the path is within the assets directory to prevent directory traversal attacks.
     */
    private boolean isPathSafe (Path path) {
        return path.startsWith(getAssetsDir());
    }
    
    private void validateUploadedFile (MultipartFile file) throws MissingArgumentException {
        if (file == null || file.isEmpty()) {
            throw new MissingArgumentException("No file provided or file is empty");
        }
    }
    
    private void validateFileExtension (String extension) throws MissingArgumentException {
        boolean allowed = extension != null && Arrays
          .stream(EXTENSIONS)
          .anyMatch(ext -> ext.equalsIgnoreCase(extension));
        
        if (!allowed) {
            throw new MissingArgumentException("Unsupported file extension/content type");
        }
    }
    
    /**
     * The extension and content type come from the client, so check the file really is a PNG, JPEG or GIF.
     */
    private void validateImageSignature (byte[] bytes) throws MissingArgumentException {
        boolean png = bytes.length >= 8
                      && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G'
                      && bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A;
        boolean jpeg = bytes.length >= 3
                       && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
        boolean gif = bytes.length >= 6
                      && bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == '8'
                      && (bytes[4] == '7' || bytes[4] == '9') && bytes[5] == 'a';
        if (!png && !jpeg && !gif) {
            throw new MissingArgumentException("File content is not a valid PNG, JPEG or GIF image");
        }
    }
    
    private void ensureAssetsDirectoryExists () throws IOException {
        try {
            Files.createDirectories(getAssetsDir());
        } catch (IOException e) {
            log.error("Failed to create assets directory {}: {}", getAssetsDir(), e.getMessage());
            throw new IOException("Failed to create assets directory", e);
        }
    }
    
    private Path buildAndValidateTargetPath (String id, String extension) {
        Path target = getAssetsDir().resolve(id + "." + extension).normalize();
        if (!target.startsWith(getAssetsDir())) {
            log.error("Refusing to write asset outside assets directory: {}", target);
            throw new SecurityException("Invalid asset path");
        }
        return target;
    }
    
    private void writeAssetToDisk (MultipartFile file, Path target) throws IOException {
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target);
        } catch (IOException e) {
            log.error("Failed to write asset {} to disk: {}", target, e.getMessage());
            throw new IOException("Failed to store asset", e);
        }
    }
    
    private String extractExtensionFromFilename (String originalFilename) {
        if (originalFilename != null && originalFilename.contains(".")) {
            return originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase();
        }
        return null;
    }
    
    private String extractExtensionFromContentType (String contentType) {
        if ("image/png".equalsIgnoreCase(contentType)) {
            return "png";
        } else if ("image/gif".equalsIgnoreCase(contentType)) {
            return "gif";
        } else if ("image/jpeg".equalsIgnoreCase(contentType) || "image/jpg".equalsIgnoreCase(contentType)) {
            return "jpg";
        }
        return null;
    }
    
}
