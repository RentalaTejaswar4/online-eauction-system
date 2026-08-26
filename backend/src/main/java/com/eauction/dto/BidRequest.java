package com.eauction.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record BidRequest(
        @NotNull @DecimalMin(value = "0.01") BigDecimal amount) {
}
