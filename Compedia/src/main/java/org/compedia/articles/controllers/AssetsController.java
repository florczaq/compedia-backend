package org.compedia.articles.controllers;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.services.AssetsService;
import org.compedia.exception.assets.AssetNotFoundException;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
    public byte[] getAsset (@PathVariable String assetId) throws AssetNotFoundException {
        return assetsService
          .getAssetByIdBytes(assetId)
          .orElseThrow(() -> new AssetNotFoundException(assetId));
    }
}
