package com.yourname.cobbleshopplus.economy;

import com.yourname.cobbleshopplus.CobbleShopPlusMod;
import com.yourname.cobbleshopplus.config.ConfigManager;
import net.minecraft.server.network.ServerPlayerEntity;

public final class EconomyService {
    private static EconomyBridge bridge = new DisabledEconomyBridge();

    private EconomyService() {
    }

    public static void reload() {
        CobbleDollarsEconomyBridge cobbleDollars = new CobbleDollarsEconomyBridge();
        if ("COBBLEDOLLARS".equalsIgnoreCase(ConfigManager.config().economy.preferredBackend) && cobbleDollars.available()) {
            bridge = cobbleDollars;
            CobbleShopPlusMod.LOGGER.info("CobbleShopPlus economy backend: {}", bridge.name());
            return;
        }
        if (ConfigManager.config().economy.fallbackEconomy.enabled) {
            bridge = new FallbackEconomyBridge();
        } else {
            bridge = new DisabledEconomyBridge();
        }
        CobbleShopPlusMod.LOGGER.info("CobbleShopPlus economy backend: {}", bridge.name());
    }

    public static EconomyBridge bridge() {
        return bridge;
    }

    public static boolean enabled() {
        return bridge.available();
    }

    public static long getBalance(ServerPlayerEntity player) {
        return bridge.getBalance(player);
    }

    public static boolean withdraw(ServerPlayerEntity player, long amount) {
        return bridge.withdraw(player, amount);
    }

    public static boolean deposit(ServerPlayerEntity player, long amount) {
        return bridge.deposit(player, amount);
    }

    public static boolean has(ServerPlayerEntity player, long amount) {
        return bridge.has(player, amount);
    }

    public static String format(long amount) {
        return bridge.format(amount);
    }
}
