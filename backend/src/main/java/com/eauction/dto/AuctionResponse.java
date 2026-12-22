package com.eauction.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.eauction.entity.AuctionStatus;

public record AuctionResponse(
        Long id,
        String title,
        String description,
        String imageUrl,
        String documentUrl,
        BigDecimal startingPrice,
        BigDecimal minimumBidIncrement,
        BigDecimal currentHighestBid,
        long bidCount,
        Instant startTime,
        Instant endTime,
        AuctionStatus status,
        boolean approved,
        Long sellerId,
        String sellerUsername,
        Long categoryId,
        String categoryName,
        Long winnerId,
        String winnerUsername,
        Instant createdAt) {
}
