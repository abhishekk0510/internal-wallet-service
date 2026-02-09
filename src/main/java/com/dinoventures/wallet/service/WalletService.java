package com.dinoventures.wallet.service;

import com.dinoventures.wallet.api.dto.TransactionResponse;
import com.dinoventures.wallet.domain.OwnerType;
import com.dinoventures.wallet.domain.TxType;
import com.dinoventures.wallet.repo.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class WalletService {

    private final JdbcTemplate jdbc;
    private final AssetRepo assetRepo;
    private final WalletRepo walletRepo;
    private final AccountRepo accountRepo;
    private final BalanceRepo balanceRepo;
    private final LedgerRepo ledgerRepo;
    private final IdempotencyRepo idempotencyRepo;

    private static final String SYSTEM_TREASURY_NAME = "TREASURY";
    private static final String SYSTEM_REVENUE_NAME  = "REVENUE";

    public WalletService(JdbcTemplate jdbc,
                         AssetRepo assetRepo,
                         WalletRepo walletRepo,
                         AccountRepo accountRepo,
                         BalanceRepo balanceRepo,
                         LedgerRepo ledgerRepo,
                         IdempotencyRepo idempotencyRepo) {
        this.jdbc = jdbc;
        this.assetRepo = assetRepo;
        this.walletRepo = walletRepo;
        this.accountRepo = accountRepo;
        this.balanceRepo = balanceRepo;
        this.ledgerRepo = ledgerRepo;
        this.idempotencyRepo = idempotencyRepo;
    }

    @Transactional
    public TransactionResponse topUp(UUID userId, String assetCode, long amount, String paymentRef, String idempotencyKey) {
        String endpoint = "POST /api/v1/transactions/topup";
        String reqHash = hash(endpoint + "|" + userId + "|" + assetCode + "|" + amount + "|" + paymentRef);

        var existing = idempotencyRepo.findLedgerEntryByKey(endpoint, idempotencyKey);
        if (existing.isPresent()) {
            return buildExistingTx(existing.get(), userId, assetCode, amount, idempotencyKey);
        }

        UUID assetId = assetRepo.findAssetIdByCode(assetCode)
                .orElseThrow(() -> new WalletException("Unknown assetCode: " + assetCode));

        UUID userWalletId = walletRepo.findWalletId(OwnerType.USER, userId)
                .orElseThrow(() -> new WalletException("User wallet not found for userId: " + userId));

        UUID treasuryWalletId = findSystemWalletIdByName(SYSTEM_TREASURY_NAME);

        UUID userAccountId = accountRepo.findAccountId(userWalletId, assetId)
                .orElseThrow(() -> new WalletException("User account not found for asset: " + assetCode));
        UUID treasuryAccountId = accountRepo.findAccountId(treasuryWalletId, assetId)
                .orElseThrow(() -> new WalletException("Treasury account not found for asset: " + assetCode));

        UUID entryId = ledgerRepo.createLedgerEntry(TxType.TOPUP, "paymentRef=" + paymentRef, idempotencyKey);

        if (!idempotencyRepo.tryInsert(endpoint, idempotencyKey, reqHash, entryId)) {
            UUID raced = idempotencyRepo.findLedgerEntryByKey(endpoint, idempotencyKey)
                    .orElseThrow(() -> new WalletException("Idempotency key race detected but no ledger entry found"));
            return buildExistingTx(raced, userId, assetCode, amount, idempotencyKey);
        }

        transferAndRecord(entryId, treasuryAccountId, userAccountId, amount);

        long newBal = accountRepo.getBalance(userAccountId).orElse(0L);
        var entry = ledgerRepo.getLedgerEntry(entryId).orElseThrow();
        return new TransactionResponse(entry.id(), entry.txType(), entry.reference(), assetCode, amount, newBal, entry.createdAt(), idempotencyKey);
    }

    @Transactional
    public TransactionResponse bonus(UUID userId, String assetCode, long amount, String reason, String idempotencyKey) {
        String endpoint = "POST /api/v1/transactions/bonus";
        String reqHash = hash(endpoint + "|" + userId + "|" + assetCode + "|" + amount + "|" + reason);

        var existing = idempotencyRepo.findLedgerEntryByKey(endpoint, idempotencyKey);
        if (existing.isPresent()) {
            return buildExistingTx(existing.get(), userId, assetCode, amount, idempotencyKey);
        }

        UUID assetId = assetRepo.findAssetIdByCode(assetCode)
                .orElseThrow(() -> new WalletException("Unknown assetCode: " + assetCode));

        UUID userWalletId = walletRepo.findWalletId(OwnerType.USER, userId)
                .orElseThrow(() -> new WalletException("User wallet not found for userId: " + userId));

        UUID treasuryWalletId = findSystemWalletIdByName(SYSTEM_TREASURY_NAME);

        UUID userAccountId = accountRepo.findAccountId(userWalletId, assetId)
                .orElseThrow(() -> new WalletException("User account not found for asset: " + assetCode));
        UUID treasuryAccountId = accountRepo.findAccountId(treasuryWalletId, assetId)
                .orElseThrow(() -> new WalletException("Treasury account not found for asset: " + assetCode));

        UUID entryId = ledgerRepo.createLedgerEntry(TxType.BONUS, "reason=" + reason, idempotencyKey);

        if (!idempotencyRepo.tryInsert(endpoint, idempotencyKey, reqHash, entryId)) {
            UUID raced = idempotencyRepo.findLedgerEntryByKey(endpoint, idempotencyKey)
                    .orElseThrow(() -> new WalletException("Idempotency key race detected but no ledger entry found"));
            return buildExistingTx(raced, userId, assetCode, amount, idempotencyKey);
        }

        transferAndRecord(entryId, treasuryAccountId, userAccountId, amount);

        long newBal = accountRepo.getBalance(userAccountId).orElse(0L);
        var entry = ledgerRepo.getLedgerEntry(entryId).orElseThrow();
        return new TransactionResponse(entry.id(), entry.txType(), entry.reference(), assetCode, amount, newBal, entry.createdAt(), idempotencyKey);
    }

    @Transactional
    public TransactionResponse spend(UUID userId, String assetCode, long amount, String orderId, String idempotencyKey) {
        String endpoint = "POST /api/v1/transactions/spend";
        String reqHash = hash(endpoint + "|" + userId + "|" + assetCode + "|" + amount + "|" + orderId);

        var existing = idempotencyRepo.findLedgerEntryByKey(endpoint, idempotencyKey);
        if (existing.isPresent()) {
            return buildExistingTx(existing.get(), userId, assetCode, amount, idempotencyKey);
        }

        UUID assetId = assetRepo.findAssetIdByCode(assetCode)
                .orElseThrow(() -> new WalletException("Unknown assetCode: " + assetCode));

        UUID userWalletId = walletRepo.findWalletId(OwnerType.USER, userId)
                .orElseThrow(() -> new WalletException("User wallet not found for userId: " + userId));

        UUID revenueWalletId = findSystemWalletIdByName(SYSTEM_REVENUE_NAME);

        UUID userAccountId = accountRepo.findAccountId(userWalletId, assetId)
                .orElseThrow(() -> new WalletException("User account not found for asset: " + assetCode));
        UUID revenueAccountId = accountRepo.findAccountId(revenueWalletId, assetId)
                .orElseThrow(() -> new WalletException("Revenue account not found for asset: " + assetCode));

        UUID entryId = ledgerRepo.createLedgerEntry(TxType.SPEND, "orderId=" + orderId, idempotencyKey);

        if (!idempotencyRepo.tryInsert(endpoint, idempotencyKey, reqHash, entryId)) {
            UUID raced = idempotencyRepo.findLedgerEntryByKey(endpoint, idempotencyKey)
                    .orElseThrow(() -> new WalletException("Idempotency key race detected but no ledger entry found"));
            return buildExistingTx(raced, userId, assetCode, amount, idempotencyKey);
        }

        transferAndRecord(entryId, userAccountId, revenueAccountId, amount);

        long newBal = accountRepo.getBalance(userAccountId).orElse(0L);
        var entry = ledgerRepo.getLedgerEntry(entryId).orElseThrow();
        return new TransactionResponse(entry.id(), entry.txType(), entry.reference(), assetCode, amount, newBal, entry.createdAt(), idempotencyKey);
    }

    private UUID findSystemWalletIdByName(String name) {
        return jdbc.query("select id from wallet where owner_type='SYSTEM' and name=?",
                rs -> {
                    if (rs.next()) return UUID.fromString(rs.getString("id"));
                    throw new WalletException("System wallet not found: " + name);
                }, name);
    }

    private void transferAndRecord(UUID ledgerEntryId, UUID fromAccountId, UUID toAccountId, long amount) {
        Map<UUID, Long> balances = balanceRepo.lockBalances(List.of(fromAccountId, toAccountId));
        long fromBal = balances.getOrDefault(fromAccountId, 0L);
        if (fromBal - amount < 0) {
            throw new InsufficientBalanceException("Insufficient balance. balance=" + fromBal + ", required=" + amount);
        }

        balanceRepo.applyDelta(fromAccountId, -amount);
        balanceRepo.applyDelta(toAccountId, amount);

        ledgerRepo.addPosting(ledgerEntryId, fromAccountId, -amount);
        ledgerRepo.addPosting(ledgerEntryId, toAccountId, amount);
    }

    private TransactionResponse buildExistingTx(UUID ledgerEntryId, UUID userId, String assetCode, long amount, String idempotencyKey) {
        var entry = ledgerRepo.getLedgerEntry(ledgerEntryId).orElseThrow(() -> new WalletException("Ledger entry not found"));
        UUID assetId = assetRepo.findAssetIdByCode(assetCode).orElseThrow(() -> new WalletException("Unknown assetCode: " + assetCode));
        UUID userWalletId = walletRepo.findWalletId(OwnerType.USER, userId).orElseThrow(() -> new WalletException("User wallet not found"));
        UUID userAccountId = accountRepo.findAccountId(userWalletId, assetId).orElseThrow(() -> new WalletException("User account not found"));
        long bal = accountRepo.getBalance(userAccountId).orElse(0L);
        return new TransactionResponse(entry.id(), entry.txType(), entry.reference(), assetCode, amount, bal, entry.createdAt(), idempotencyKey);
    }

    private static String hash(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
