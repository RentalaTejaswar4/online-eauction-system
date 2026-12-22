package com.eauction.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import com.eauction.exception.InvalidAuctionFileException;

class AuctionFileStorageServiceTest {

    @TempDir
    Path uploadDirectory;

    @Test
    void storesValidImageAndDocumentWithGeneratedUrls() throws Exception {
        AuctionFileStorageService storageService =
                new AuctionFileStorageService(uploadDirectory.toString());
        byte[] png = Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/pQAAAABJRU5ErkJggg==");
        MockMultipartFile image = new MockMultipartFile("image", "item.png", "image/png", png);
        MockMultipartFile document = new MockMultipartFile(
                "document", "details.pdf", "application/pdf", "%PDF-1.4".getBytes(java.nio.charset.StandardCharsets.US_ASCII));

        AuctionFileStorageService.StoredAuctionFiles stored = storageService.store(image, document);

        assertTrue(stored.imageUrl().startsWith("/api/auction-files/"));
        assertTrue(stored.documentUrl().startsWith("/api/auction-files/"));
        assertEquals("image/png", storageService.contentType(filename(stored.imageUrl())));
        assertEquals("application/pdf", storageService.contentType(filename(stored.documentUrl())));
        assertTrue(storageService.load(filename(stored.imageUrl())).exists());
        assertTrue(storageService.load(filename(stored.documentUrl())).exists());
    }

    @Test
    void rejectsImageContentThatDoesNotMatchItsExtension() {
        AuctionFileStorageService storageService =
                new AuctionFileStorageService(uploadDirectory.toString());
        MockMultipartFile image = new MockMultipartFile(
                "image", "fake.png", "image/png", "not an image".getBytes(java.nio.charset.StandardCharsets.UTF_8));

        assertThrows(InvalidAuctionFileException.class, () -> storageService.store(image, null));
    }

    private String filename(String url) {
        return url.substring(url.lastIndexOf('/') + 1);
    }
}
