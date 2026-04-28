package com.yourname.cobbleshopplus.commands;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.config.LoadReport;
import com.yourname.cobbleshopplus.core.TextUtil;
import com.yourname.cobbleshopplus.crates.CrateKeyService;
import com.yourname.cobbleshopplus.crates.CrateStatsStorage;
import com.yourname.cobbleshopplus.economy.TransactionLogService;
import com.yourname.cobbleshopplus.shop.ShopReloadService;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;

public final class CrateAdminCommands {
    private CrateAdminCommands() {
    }

    public static int reload(ServerCommandSource source) {
        LoadReport report = ShopReloadService.reload(source.getServer());
        source.sendFeedback(() -> TextUtil.prefixed("Crate config reloaded. " + report.crateSummary() + "."), false);
        TransactionLogService.admin("CRATE_RELOAD admin=" + source.getName());
        return 1;
    }

    public static int giveKey(ServerCommandSource source, ServerPlayerEntity target, String keyId, long amount) {
        if (CrateKeyService.add(target, keyId, amount)) {
            source.sendFeedback(() -> TextUtil.prefixed("Gave " + amount + " " + keyId + " keys to " + target.getName().getString() + "."), false);
            TransactionLogService.admin("KEY_GIVE admin=" + source.getName() + " target=" + target.getName().getString() + " crate=" + keyId + " amount=" + amount);
            return 1;
        }
        source.sendError(TextUtil.prefixed("Unknown key or failed to give key: " + keyId));
        return 0;
    }

    public static int giveAll(ServerCommandSource source, String keyId, long amount) {
        int players = CrateKeyService.giveAll(source.getServer(), keyId, amount);
        source.sendFeedback(() -> TextUtil.prefixed("Gave " + amount + " " + keyId + " keys to " + players + " online players."), false);
        TransactionLogService.admin("KEY_GIVEALL admin=" + source.getName() + " crate=" + keyId + " amount=" + amount);
        return players;
    }

    public static int takeKey(ServerCommandSource source, ServerPlayerEntity target, String keyId, long amount) {
        if (CrateKeyService.take(target, keyId, amount)) {
            source.sendFeedback(() -> TextUtil.prefixed("Took " + amount + " " + keyId + " keys from " + target.getName().getString() + "."), false);
            TransactionLogService.admin("KEY_TAKE admin=" + source.getName() + " target=" + target.getName().getString() + " crate=" + keyId + " amount=" + amount);
            return 1;
        }
        source.sendError(TextUtil.prefixed("Target does not have enough keys or key is unknown."));
        return 0;
    }

    public static int setKey(ServerCommandSource source, ServerPlayerEntity target, String keyId, long amount) {
        if (CrateKeyService.set(target, keyId, amount)) {
            source.sendFeedback(() -> TextUtil.prefixed("Set " + target.getName().getString() + "'s " + keyId + " keys to " + amount + "."), false);
            TransactionLogService.admin("KEY_SET admin=" + source.getName() + " target=" + target.getName().getString() + " crate=" + keyId + " amount=" + amount);
            return 1;
        }
        source.sendError(TextUtil.prefixed("Unknown key or physical key cannot be set virtually."));
        return 0;
    }

    public static int stats(ServerCommandSource source, ServerPlayerEntity target) {
        source.sendFeedback(() -> TextUtil.prefixed(CrateStatsStorage.summary(target)), false);
        return 1;
    }

    public static int debug(ServerCommandSource source) {
        LoadReport report = ConfigManager.lastReport();
        source.sendFeedback(() -> TextUtil.prefixed("Crates: " + report.crates + ", Rewards: " + report.crateRewards + ", Pools: " + report.pokemonPools + ", Species: " + report.pokemonSpecies + ", Warnings: " + report.warningCount()), false);
        return 1;
    }
}
