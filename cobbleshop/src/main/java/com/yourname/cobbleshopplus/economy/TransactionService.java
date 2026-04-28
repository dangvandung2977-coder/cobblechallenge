package com.yourname.cobbleshopplus.economy;

import net.minecraft.server.network.ServerPlayerEntity;

public final class TransactionService {
    private TransactionService() {
    }

    public static boolean withdraw(ServerPlayerEntity player, long amount) {
        return amount <= 0 || EconomyService.withdraw(player, amount);
    }

    public static void refund(ServerPlayerEntity player, long amount) {
        if (amount > 0) {
            EconomyService.deposit(player, amount);
        }
    }
}
