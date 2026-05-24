package org.compedia.assets.controllers;

import lombok.RequiredArgsConstructor;
import org.compedia.assets.services.AssetsService;
import org.compedia.common.exceptions.assets.AssetNotFoundException;
import org.compedia.common.exceptions.general.MissingArgumentException;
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
    public ResponseEntity<byte[]> getAsset(@PathVariable String assetId) throws AssetNotFoundException {
        var body = assetsService
            .getAssetByIdBytes(assetId)
            .orElseThrow(() -> new AssetNotFoundException(assetId));
        return ResponseEntity.ok().body(body);
    }

    @PostMapping(consumes = "multipart/form-data")
    public String uploadAsset(@RequestParam("file") MultipartFile file)
        throws MissingArgumentException, IOException {
        if (file.getSize() > 10 * 1024 * 1024) { // 10MB limit
            throw new IllegalArgumentException("File size exceeds the maximum allowed size of 10MB");
        }
        return assetsService.uploadAsset(file);
    }
}
