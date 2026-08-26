package com.eauction.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record BidResponse(
        Long id,
        BigDecimal amount,
        Instant placedAt,
        Long auctionId,
        Long bidderId,
        String bidderUsername) {
}
