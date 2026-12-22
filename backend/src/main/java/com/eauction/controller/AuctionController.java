package com.eauction.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.eauction.dto.AuctionRequest;
import com.eauction.dto.AuctionResponse;
import com.eauction.dto.WonAuctionResponse;
import com.eauction.entity.AuctionStatus;
import com.eauction.entity.User;
import com.eauction.service.AuctionFileStorageService;
import com.eauction.service.AuctionFileStorageService.StoredAuctionFiles;
import com.eauction.service.AuctionPaymentService;
import com.eauction.service.AuctionService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auctions")
public class AuctionController {

    private final AuctionService auctionService;
    private final AuctionPaymentService auctionPaymentService;
    private final AuctionFileStorageService auctionFileStorageService;

    public AuctionController(AuctionService auctionService,
            AuctionPaymentService auctionPaymentService,
            AuctionFileStorageService auctionFileStorageService) {
        this.auctionService = auctionService;
        this.auctionPaymentService = auctionPaymentService;
        this.auctionFileStorageService = auctionFileStorageService;
    }

    @GetMapping
    public Page<AuctionResponse> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) AuctionStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Direction.DESC) Pageable pageable) {
        return auctionService.search(search, categoryId, status, pageable);
    }

    @GetMapping("/{auctionId}")
    public AuctionResponse getById(@PathVariable Long auctionId) {
        return auctionService.getById(auctionId);
    }

    @GetMapping("/won")
    @PreAuthorize("hasRole('BUYER')")
    public List<WonAuctionResponse> getWonAuctions(@AuthenticationPrincipal User buyer) {
        return auctionPaymentService.getWonAuctions(requireUser(buyer).getId());
    }

    @PostMapping("/{auctionId}/demo-payment")
    @PreAuthorize("hasRole('BUYER')")
    public WonAuctionResponse simulatePayment(@PathVariable Long auctionId,
            @AuthenticationPrincipal User buyer) {
        return auctionPaymentService.simulatePayment(auctionId, requireUser(buyer));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('SELLER')")
    public Page<AuctionResponse> getMine(@AuthenticationPrincipal User seller,
            @PageableDefault(size = 20, sort = "createdAt", direction = Direction.DESC) Pageable pageable) {
        return auctionService.getSellerAuctions(requireUser(seller).getId(), pageable);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('SELLER')")
    public AuctionResponse create(@Valid @RequestBody AuctionRequest request,
            @AuthenticationPrincipal User seller) {
        return auctionService.create(request, requireUser(seller));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('SELLER')")
    public AuctionResponse createWithFiles(
            @Valid @RequestPart("auction") AuctionRequest request,
            @RequestPart(value = "image", required = false) MultipartFile image,
            @RequestPart(value = "document", required = false) MultipartFile document,
            @AuthenticationPrincipal User seller) {
        StoredAuctionFiles files = auctionFileStorageService.store(image, document);
        try {
            return auctionService.create(withUploadedFiles(request, files), requireUser(seller));
        } catch (RuntimeException exception) {
            cleanupAfterFailure(files, exception);
            throw exception;
        }
    }

    @PutMapping(value = "/{auctionId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('SELLER')")
    public AuctionResponse update(@PathVariable Long auctionId,
            @Valid @RequestBody AuctionRequest request,
            @AuthenticationPrincipal User seller) {
        return auctionService.update(auctionId, request, requireUser(seller));
    }

    @PutMapping(value = "/{auctionId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('SELLER')")
    public AuctionResponse updateWithFiles(
            @PathVariable Long auctionId,
            @Valid @RequestPart("auction") AuctionRequest request,
            @RequestPart(value = "image", required = false) MultipartFile image,
            @RequestPart(value = "document", required = false) MultipartFile document,
            @AuthenticationPrincipal User seller) {
        StoredAuctionFiles files = auctionFileStorageService.store(image, document);
        try {
            return auctionService.update(auctionId, withUploadedFiles(request, files), requireUser(seller));
        } catch (RuntimeException exception) {
            cleanupAfterFailure(files, exception);
            throw exception;
        }
    }

    @DeleteMapping("/{auctionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('SELLER')")
    public void cancel(@PathVariable Long auctionId, @AuthenticationPrincipal User seller) {
        auctionService.delete(auctionId, requireUser(seller));
    }

    private User requireUser(User user) {
        if (user == null) {
            throw new org.springframework.security.authentication.AuthenticationCredentialsNotFoundException("Authentication is required");
        }
        return user;
    }

    private AuctionRequest withUploadedFiles(AuctionRequest request, StoredAuctionFiles files) {
        return request.withMediaUrls(
                files.imageUrl() == null ? request.imageUrl() : files.imageUrl(),
                files.documentUrl() == null ? request.documentUrl() : files.documentUrl());
    }

    private void cleanupAfterFailure(StoredAuctionFiles files, RuntimeException originalException) {
        try {
            auctionFileStorageService.delete(files);
        } catch (RuntimeException cleanupException) {
            originalException.addSuppressed(cleanupException);
        }
    }
}
