package com.dinoventures.wallet.api;

import com.dinoventures.wallet.api.dto.*;
import com.dinoventures.wallet.domain.OwnerType;
import com.dinoventures.wallet.repo.*;
import com.dinoventures.wallet.service.WalletException;
import com.dinoventures.wallet.service.WalletService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(value = "/api/v1", produces = MediaType.APPLICATION_JSON_VALUE)
public class WalletController {

    private final WalletService walletService;
    private final AssetRepo assetRepo;
    private final WalletRepo walletRepo;
    private final AccountRepo accountRepo;
    private final BalanceQueryRepo balanceQueryRepo;

    public WalletController(WalletService walletService, AssetRepo assetRepo, WalletRepo walletRepo,
                            AccountRepo accountRepo, BalanceQueryRepo balanceQueryRepo) {
        this.walletService = walletService;
        this.assetRepo = assetRepo;
        this.walletRepo = walletRepo;
        this.accountRepo = accountRepo;
        this.balanceQueryRepo = balanceQueryRepo;
    }

    @PostMapping("/transactions/topup")
    public TransactionResponse topup(@RequestHeader("Idempotency-Key") String idem, @Valid @RequestBody TopUpRequest req) {
        return walletService.topUp(req.userId(), req.assetCode(), req.amount(), req.paymentRef(), idem);
    }

    @PostMapping("/transactions/bonus")
    public TransactionResponse bonus(@RequestHeader("Idempotency-Key") String idem, @Valid @RequestBody BonusRequest req) {
        return walletService.bonus(req.userId(), req.assetCode(), req.amount(), req.reason(), idem);
    }

    @PostMapping("/transactions/spend")
    public TransactionResponse spend(@RequestHeader("Idempotency-Key") String idem, @Valid @RequestBody SpendRequest req) {
        return walletService.spend(req.userId(), req.assetCode(), req.amount(), req.orderId(), idem);
    }

    @GetMapping("/wallets/{userId}/balances")
    public List<BalanceResponse> balances(@PathVariable("userId") UUID userId) {
        UUID walletId = walletRepo.findWalletId(OwnerType.USER, userId)
                .orElseThrow(() -> new WalletException("User wallet not found for userId: " + userId));
        return balanceQueryRepo.listBalancesByWallet(walletId).stream()
                .map(r -> new BalanceResponse(r.assetCode(), r.balance()))
                .toList();
    }

    @GetMapping("/wallets/{userId}/balances/{assetCode}")
    public BalanceResponse balance(@PathVariable("userId") UUID userId, @PathVariable("assetCode") String assetCode) {
        UUID walletId = walletRepo.findWalletId(OwnerType.USER, userId)
                .orElseThrow(() -> new WalletException("User wallet not found for userId: " + userId));
        UUID assetId = assetRepo.findAssetIdByCode(assetCode)
                .orElseThrow(() -> new WalletException("Unknown assetCode: " + assetCode));
        UUID accountId = accountRepo.findAccountId(walletId, assetId)
                .orElseThrow(() -> new WalletException("User account not found for asset: " + assetCode));
        return new BalanceResponse(assetCode, accountRepo.getBalance(accountId).orElse(0L));
    }
}
