package org.compedia.articles.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AssetsService {
    
    private static final Path ASSETS_DIR = Paths.get(".", "assets").toAbsolutePath().normalize();
    private static final String[] EXTENSIONS = {"png", "jpg", "jpeg", "gif"};
    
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
    
}
