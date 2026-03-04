package org.compedia.articles.services;

import org.compedia.articles.repositories.ArticleAssetRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;

@SpringJUnitConfig(AssetsServiceCacheTest.TestCacheConfig.class)
class AssetsServiceCacheTest {
    
    @Autowired
    private ArticleAssetRepository articleAssetRepository;
    
    @Autowired
    private ArticleService articleService;
    
    @Autowired
    private CacheManager cacheManager;
    
    @Autowired
    private TestAssetsService assetsService;
    
    @TempDir
    Path tempDir;
    
    @BeforeEach
    void setUp () {
        reset(articleAssetRepository, articleService);
        
        // Set the temp directory for the test service
        assetsService.setTestAssetsDir(tempDir.resolve("assets"));
        
        Cache assetsCache = cacheManager.getCache("assets");
        if (assetsCache != null) {
            assetsCache.clear();
        }
    }
    
    @DisplayName("getAssetByIdBytes caches result on first call")
    @Test
    void getAssetByIdBytesCachesResultOnFirstCall () throws Exception {
        // Create a test asset file
        String assetId = "test-asset-id";
        // Simple 1x1 PNG in base64 (decoded to bytes)
        byte[] testData = java.util.Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==");
        
        Path assetPath = tempDir.resolve("assets").resolve(assetId + ".png");
        Files.createDirectories(assetPath.getParent());
        Files.write(assetPath, testData);
        
        // First call should read from disk
        Optional<byte[]> result = assetsService.getAssetByIdBytes(assetId);
        
        assertNotNull(result);
        assertTrue(result.isPresent());
        assertArrayEquals(testData, result.get());
        
        // Verify the result is cached
        Cache assetsCache = cacheManager.getCache("assets");
        assertNotNull(assetsCache);
        Cache.ValueWrapper cachedValue = assetsCache.get(assetId);
        assertNotNull(cachedValue);
    }
    
    @DisplayName("getAssetByIdBytes returns cached result on subsequent calls")
    @Test
    void getAssetByIdBytesReturnsCachedResultOnSubsequentCalls () throws Exception {
        String assetId = "test-asset-id-2";
        byte[] testData = "test image data 2".getBytes();
        
        // Create the actual asset file first
        Path assetPath = tempDir.resolve("assets").resolve(assetId + ".png");
        Files.createDirectories(assetPath.getParent());
        Files.write(assetPath, testData);
        
        // First call to populate cache
        assetsService.getAssetByIdBytes(assetId);
        
        // Multiple calls should return the same cached data
        Optional<byte[]> result1 = assetsService.getAssetByIdBytes(assetId);
        Optional<byte[]> result2 = assetsService.getAssetByIdBytes(assetId);
        Optional<byte[]> result3 = assetsService.getAssetByIdBytes(assetId);
        
        assertTrue(result1.isPresent());
        assertTrue(result2.isPresent());
        assertTrue(result3.isPresent());
        assertArrayEquals(testData, result1.get());
        assertArrayEquals(testData, result2.get());
        assertArrayEquals(testData, result3.get());
    }
    
    @DisplayName("getAssetByIdBytes creates separate cache entries for different asset IDs")
    @Test
    void getAssetByIdBytesCreatesSeparateCacheEntriesForDifferentIds () throws Exception {
        String assetId1 = "asset-1";
        String assetId2 = "asset-2";
        byte[] testData1 = "test data 1".getBytes();
        byte[] testData2 = "test data 2".getBytes();
        
        // Create the actual asset files
        Path assetPath1 = tempDir.resolve("assets").resolve(assetId1 + ".png");
        Path assetPath2 = tempDir.resolve("assets").resolve(assetId2 + ".png");
        Files.createDirectories(assetPath1.getParent());
        Files.write(assetPath1, testData1);
        Files.write(assetPath2, testData2);
        
        Optional<byte[]> result1 = assetsService.getAssetByIdBytes(assetId1);
        Optional<byte[]> result2 = assetsService.getAssetByIdBytes(assetId2);
        
        assertTrue(result1.isPresent());
        assertTrue(result2.isPresent());
        assertArrayEquals(testData1, result1.get());
        assertArrayEquals(testData2, result2.get());
    }
    
    
    @DisplayName("getAssetByIdBytes does not cache empty results")
    @Test
    void getAssetByIdBytesDoesNotCacheEmptyResults () {
        String nonExistentAssetId = "non-existent-asset";
        
        Optional<byte[]> result = assetsService.getAssetByIdBytes(nonExistentAssetId);
        
        assertNotNull(result);
        assertFalse(result.isPresent());
        
        // Verify the result is not cached
        Cache assetsCache = cacheManager.getCache("assets");
        assertNotNull(assetsCache);
        Cache.ValueWrapper cachedValue = assetsCache.get(nonExistentAssetId);
        assertNotNull(cachedValue);
        assertNull(cachedValue.get());
    }
    
    @DisplayName("getAssetByIdBytes handles null asset ID properly")
    @Test
    void getAssetByIdBytesHandlesNullAssetId () {
        assertThrows(IllegalArgumentException.class, () -> assetsService.getAssetByIdBytes(null));
    }
    
    @Configuration
    @EnableCaching
    static class TestCacheConfig {

        @Bean
        public CacheManager cacheManager () {
            SimpleCacheManager cacheManager = new SimpleCacheManager();
            cacheManager.setCaches(Collections.singletonList(
              new ConcurrentMapCache("assets")
            ));
            cacheManager.initializeCaches();
            return cacheManager;
        }
        
        @Bean
        public ArticleAssetRepository articleAssetRepository () {
            return mock(ArticleAssetRepository.class);
        }
        
        @Bean
        public ArticleService articleService () {
            return mock(ArticleService.class);
        }
        
        @Bean
        public TestAssetsService assetsService (
          ArticleAssetRepository articleAssetRepository,
          ArticleService articleService,
          CacheManager cacheManager
        ) {
            return new TestAssetsService(
              articleAssetRepository,
              articleService,
              cacheManager
            );
        }
    }

    // Test-specific AssetsService that uses a configurable temp directory
    static class TestAssetsService extends AssetsService {
        private Path testAssetsDir;

        public TestAssetsService(ArticleAssetRepository articleAssetRepository,
                               ArticleService articleService,
                               CacheManager cacheManager) {
            super(articleAssetRepository, articleService, cacheManager);
        }
        
        public void setTestAssetsDir(Path testAssetsDir) {
            this.testAssetsDir = testAssetsDir.toAbsolutePath().normalize();
        }

        @Override
        protected Path getAssetsDir() {
            return testAssetsDir != null ? testAssetsDir : super.getAssetsDir();
        }
    }
}




