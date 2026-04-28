package com.yourname.cobbleshopplus.economy;

import com.yourname.cobbleshopplus.config.ConfigManager;
import net.minecraft.server.network.ServerPlayerEntity;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

public final class TransactionLogService {
    private static final Object LOCK = new Object();

    private TransactionLogService() {
    }

    public static void buy(ServerPlayerEntity player, String item, int amount, long price) {
        if (ConfigManager.config().logging.logPurchases) {
            append("BUY player=" + player.getName().getString() + " uuid=" + player.getUuid() + " item=" + item + " amount=" + amount + " price=" + price);
        }
    }

    public static void sell(ServerPlayerEntity player, String item, int amount, long money) {
        if (ConfigManager.config().logging.logSales) {
            append("SELL player=" + player.getName().getString() + " uuid=" + player.getUuid() + " item=" + item + " amount=" + amount + " money=" + money);
        }
    }

    public static void crate(ServerPlayerEntity player, String crate, String reward, String rarity) {
        if (ConfigManager.config().logging.logCrateRolls) {
            append("CRATE player=" + player.getName().getString() + " uuid=" + player.getUuid() + " crate=" + crate + " reward=" + reward + " rarity=" + rarity);
        }
    }

    public static void admin(String line) {
        if (ConfigManager.config().logging.logAdminActions) {
            append(line);
        }
    }

    private static void append(String line) {
        synchronized (LOCK) {
            try {
                Path file = ConfigManager.dataDir().resolve("transactions.log");
                Files.createDirectories(file.getParent());
                Files.writeString(file, "[" + Instant.now() + "] " + line + System.lineSeparator(), StandardCharsets.UTF_8,
                        Files.exists(file) ? java.nio.file.StandardOpenOption.APPEND : java.nio.file.StandardOpenOption.CREATE);
            } catch (IOException exception) {
                exception.printStackTrace();
            }
        }
    }
}
