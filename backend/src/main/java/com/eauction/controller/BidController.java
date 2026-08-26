package com.eauction.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.eauction.dto.BidRequest;
import com.eauction.dto.BidResponse;
import com.eauction.entity.User;
import com.eauction.service.BidService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class BidController {

    private final BidService bidService;

    public BidController(BidService bidService) {
        this.bidService = bidService;
    }

    @PostMapping("/auctions/{auctionId}/bids")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('BUYER')")
    public BidResponse placeBid(@PathVariable Long auctionId,
            @Valid @RequestBody BidRequest request,
            @AuthenticationPrincipal User bidder) {
        return bidService.placeBid(auctionId, request, requireUser(bidder));
    }

    @GetMapping("/auctions/{auctionId}/bids")
    public List<BidResponse> getAuctionBids(@PathVariable Long auctionId) {
        return bidService.getAuctionBids(auctionId);
    }

    @GetMapping("/bids/my-bids")
    @PreAuthorize("hasRole('BUYER')")
    public List<BidResponse> getMyBids(@AuthenticationPrincipal User bidder) {
        return bidService.getBidderHistory(requireUser(bidder).getId());
    }

    private User requireUser(User user) {
        if (user == null) {
            throw new org.springframework.security.authentication.AuthenticationCredentialsNotFoundException("Authentication is required");
        }
        return user;
    }
}
