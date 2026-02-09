package com.dinoventures.wallet.api.dto;

import java.time.Instant;
import java.util.UUID;

public record TransactionResponse(
        UUID ledgerEntryId,
        String type,
        String reference,
        String assetCode,
        long amount,
        long resultingUserBalance,
        Instant createdAt,
        String idempotencyKey
) {}
