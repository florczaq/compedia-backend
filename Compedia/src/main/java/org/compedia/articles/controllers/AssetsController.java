package org.compedia.articles.controllers;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.services.AssetsService;
import org.compedia.exception.assets.AssetNotFoundException;
import org.compedia.exception.general.MissingArgumentException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/articles/assets")
@RequiredArgsConstructor
public class AssetsController {
    private final AssetsService assetsService;
    
    @GetMapping(value = "/{assetId}", produces = {
      MediaType.IMAGE_PNG_VALUE,
      MediaType.IMAGE_JPEG_VALUE,
      MediaType.IMAGE_GIF_VALUE,
    })
    public ResponseEntity<byte[]> getAsset (@PathVariable String assetId) throws AssetNotFoundException {
        var body = assetsService
          .getAssetByIdBytes(assetId)
          .orElseThrow(() -> new AssetNotFoundException(assetId));
        return ResponseEntity.ok().body(body);
    }
    
    @PostMapping(consumes = "multipart/form-data")
    public String uploadAsset (@RequestParam("file") MultipartFile file)
      throws MissingArgumentException, IOException {
        return assetsService.uploadAsset(file);
    }
}
