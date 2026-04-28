package com.yourname.cobbleshopplus.economy;

import net.minecraft.server.network.ServerPlayerEntity;

public interface EconomyBridge {
    String name();

    boolean available();

    long getBalance(ServerPlayerEntity player);

    boolean withdraw(ServerPlayerEntity player, long amount);

    boolean deposit(ServerPlayerEntity player, long amount);

    default boolean has(ServerPlayerEntity player, long amount) {
        return amount <= 0 || getBalance(player) >= amount;
    }

    String format(long amount);
}
