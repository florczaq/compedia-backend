package org.compedia.articles.controllers;

import org.compedia.assets.services.AssetsService;
import org.compedia.common.exceptions.custom.PayloadTooLargeException;
import org.compedia.assets.controllers.AssetsController;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssetsControllerTest {

    @Mock
    private AssetsService assetsService;

    @Mock
    private MultipartFile file;

    @InjectMocks
    private AssetsController assetsController;

    @DisplayName("uploadAsset allows file with size exactly 10MB")
    @Test
    void uploadAssetAllowsFileWithSizeExactly10Mb() throws Exception {
        //given
        long maxAllowedSize = 10L * 1024 * 1024;
        when(file.getSize()).thenReturn(maxAllowedSize);
        when(assetsService.uploadAsset(file)).thenReturn("asset-id-123");

        //when
        String result = assetsController.uploadAsset(file);

        //then
        assertEquals("asset-id-123", result);
        verify(assetsService, times(1)).uploadAsset(file);
    }

    @DisplayName("uploadAsset rejects file larger than 10MB")
    @Test
    void uploadAssetRejectsFileLargerThan10Mb() throws Exception {
        //given
        long overLimitSize = (10L * 1024 * 1024) + 1;
        when(file.getSize()).thenReturn(overLimitSize);

        //when
        PayloadTooLargeException exception = assertThrows(PayloadTooLargeException.class, () -> assetsController.uploadAsset(file));
        assertEquals(413, exception.getHttpStatusCode());

        //then
        assertEquals("File size exceeds the maximum allowed size of 10MB", exception.getMessage());
        verify(assetsService, never()).uploadAsset(file);
    }
}
