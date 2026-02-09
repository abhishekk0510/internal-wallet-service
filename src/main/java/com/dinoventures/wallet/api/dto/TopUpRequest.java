package com.dinoventures.wallet.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record TopUpRequest(
        @NotNull UUID userId,
        @NotBlank String assetCode,
        @Min(1) long amount,
        @NotBlank String paymentRef
) {}
