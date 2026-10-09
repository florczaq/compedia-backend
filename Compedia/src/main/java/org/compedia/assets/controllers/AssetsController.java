package org.compedia.assets.controllers;

import lombok.RequiredArgsConstructor;
import org.compedia.assets.services.AssetsService;
import org.compedia.common.exceptions.assets.AssetNotFoundException;
import org.compedia.common.exceptions.general.MissingArgumentException;
import org.compedia.common.exceptions.custom.PayloadTooLargeException;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;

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
        // Asset ids are random UUIDs and the content never changes
        return ResponseEntity.ok()
            .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
            .body(body);
    }

    @PostMapping(consumes = "multipart/form-data")
    public String uploadAsset(@RequestParam("file") MultipartFile file)
        throws MissingArgumentException, IOException, PayloadTooLargeException {
        if (file.getSize() > 10 * 1024 * 1024) { // 10MB limit
            throw new PayloadTooLargeException("File size exceeds the maximum allowed size of 10MB");
        }
        return assetsService.uploadAsset(file);
    }
}
