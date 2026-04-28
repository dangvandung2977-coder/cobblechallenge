package com.yourname.cobbleshopplus.economy;

import com.yourname.cobbleshopplus.config.ConfigManager;
import net.minecraft.server.network.ServerPlayerEntity;

public class DisabledEconomyBridge implements EconomyBridge {
    @Override
    public String name() {
        return "DISABLED";
    }

    @Override
    public boolean available() {
        return false;
    }

    @Override
    public long getBalance(ServerPlayerEntity player) {
        return 0;
    }

    @Override
    public boolean withdraw(ServerPlayerEntity player, long amount) {
        return false;
    }

    @Override
    public boolean deposit(ServerPlayerEntity player, long amount) {
        return false;
    }

    @Override
    public String format(long amount) {
        return ConfigManager.config().economy.currencySymbol + amount;
    }
}
