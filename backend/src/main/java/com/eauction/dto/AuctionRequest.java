package com.eauction.dto;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AuctionRequest(
        @NotBlank @Size(max = 160) String title,
        @NotBlank @Size(max = 10000) String description,
        @Size(max = 500) String imageUrl,
        @Size(max = 500) String documentUrl,
        @NotNull @DecimalMin(value = "0.01") BigDecimal startingPrice,
        @NotNull @DecimalMin(value = "0.01") BigDecimal minimumBidIncrement,
        @NotNull Instant startTime,
        @NotNull Instant endTime,
        @NotNull Long categoryId) {

    @AssertTrue(message = "Auction end time must be after start time")
    public boolean isEndAfterStart() {
        return startTime != null && endTime != null && endTime.isAfter(startTime);
    }

    public AuctionRequest withMediaUrls(String imageUrl, String documentUrl) {
        return new AuctionRequest(title, description, imageUrl, documentUrl,
                startingPrice, minimumBidIncrement, startTime, endTime, categoryId);
    }
}
