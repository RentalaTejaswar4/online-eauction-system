package com.eauction.controller;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.eauction.service.AuctionFileStorageService;

@RestController
@RequestMapping("/api/auction-files")
public class AuctionFileController {

    private final AuctionFileStorageService fileStorageService;

    public AuctionFileController(AuctionFileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/{filename}")
    public ResponseEntity<Resource> getFile(@PathVariable String filename) {
        Resource resource = fileStorageService.load(filename);
        boolean image = fileStorageService.isImage(filename);
        String disposition = image ? "inline" : "attachment";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(fileStorageService.contentType(filename)))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        disposition + "; filename=\"auction-file." + extensionOf(filename) + "\"")
                .header("X-Content-Type-Options", "nosniff")
                .body(resource);
    }

    private String extensionOf(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1);
    }
}
