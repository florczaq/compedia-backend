package org.compedia.articles.cron;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.compedia.articles.entities.AssetMetadata;
import org.compedia.articles.repositories.ArticleAssetRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@RequiredArgsConstructor
@Component
public class ClearUnusedAssetsScheduler {
    private final ArticleAssetRepository articleAssetRepository;
    
    // Delete assets that are not referenced in the database. Runs on the first day of every month at midnight.
    @Scheduled(cron = "0 0 0 1 * ?")
    public void clearUnusedAssets () {
        log.info("Scheduler started: clearUnusedAssets");
        AtomicInteger counter = new AtomicInteger();
        
        // Get all asset IDs from the database
        List<String> savedIds = articleAssetRepository
          .findAll()
          .stream()
          .map(AssetMetadata::getId)
          .toList();
        
        // Get all asset IDs from the file system and delete those that are not in the database
        List<String> storedIds = this.getIdsOfStoredAssets();
        for (String storedId : storedIds) {
            if (!savedIds.contains(storedId)) {
                Path assetsDir = Paths.get("./assets");
                try (Stream<Path> stream = Files.list(assetsDir)) {
                    stream
                      .filter(Files::isRegularFile)
                      // Match files that have the same base name as the storedId (ignoring extension)
                      .filter(p -> {
                          String name = p.getFileName().toString();
                          int idx = name.lastIndexOf('.');
                          String base = idx > 0 ? name.substring(0, idx) : name;
                          return storedId.equals(base);
                      })
                      // Delete the file and increment the counter if deletion was successful
                      .forEach(p -> {
                          try {
                              Files.deleteIfExists(p);
                              counter.getAndIncrement();
                          } catch (IOException ignored) {
                              // Log error if needed
                          }
                      });
                    
                } catch (IOException e) {
                    log.error("Cron unable to clear unused assets: {}", e.getMessage());
                }
            }
        }
        log.info("Scheduler finished: clearUnusedAssets. Deleted {} unused assets.", counter.get());
    }
    
    public List<String> getIdsOfStoredAssets () {
        Path assetsDir = Paths.get("./assets");
        if (!Files.exists(assetsDir) || !Files.isDirectory(assetsDir)) {
            return Collections.emptyList();
        }
        try (Stream<Path> stream = Files.list(assetsDir)) {
            return stream
              .filter(Files::isRegularFile)
              .map(p -> p.getFileName().toString())
              // Remove file extension to get the base name (ID)
              .map(name -> {
                  int idx = name.lastIndexOf('.');
                  return idx > 0 ? name.substring(0, idx) : name;
              })
              .filter(s -> !s.isEmpty())
              .collect(Collectors.toList());
        } catch (IOException e) {
            return Collections.emptyList();
        }
    }
    
}
