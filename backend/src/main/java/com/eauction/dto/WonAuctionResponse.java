package com.eauction.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.eauction.entity.PaymentStatus;

public record WonAuctionResponse(
        Long id,
        String title,
        String imageUrl,
        BigDecimal winningAmount,
        Instant endTime,
        PaymentStatus paymentStatus,
        Instant paidAt) {
}
