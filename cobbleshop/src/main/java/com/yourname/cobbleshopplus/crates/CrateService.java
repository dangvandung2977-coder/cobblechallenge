package com.yourname.cobbleshopplus.crates;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.core.ServerScheduler;
import com.yourname.cobbleshopplus.core.TextUtil;
import com.yourname.cobbleshopplus.economy.TransactionLogService;
import com.yourname.cobbleshopplus.gui.GuiManager;
import com.yourname.cobbleshopplus.rewards.RewardDispatchHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class CrateService {
    private static final RewardRoller ROLLER = new RewardRoller();
    private static final Set<UUID> ROLLING = new HashSet<>();

    private CrateService() {
    }

    public static void openMain(ServerPlayerEntity player) {
        if (!ConfigManager.config().crates.enabled) {
            TextUtil.send(player, "Crates are disabled.");
            return;
        }
        GuiManager.open(new CrateMainMenu(player));
    }

    public static void preview(ServerPlayerEntity player, String crateId) {
        CrateConfig crate = ConfigManager.crates().get(crateId);
        if (crate == null) {
            TextUtil.send(player, "Unknown crate: " + crateId);
            return;
        }
        GuiManager.open(new CratePreviewMenu(player, crate, 0));
    }

    public static void openCrate(ServerPlayerEntity player, String crateId, int requestedCount) {
        CrateConfig crate = ConfigManager.crates().get(crateId);
        if (crate == null || !crate.enabled) {
            TextUtil.send(player, "Unknown crate: " + crateId);
            return;
        }
        int count = Math.max(1, Math.min(requestedCount, ConfigManager.config().crates.maxMassOpen));
        if (count == 1 && ConfigManager.config().crates.animationEnabled) {
            openAnimated(player, crate);
            return;
        }
        if (!ROLLING.add(player.getUuid())) {
            TextUtil.send(player, "You are already opening a crate.");
            return;
        }
        try {
            int opened = 0;
            for (int i = 0; i < count; i++) {
                if (!openInstant(player, crate, true)) {
                    break;
                }
                opened++;
            }
            if (opened > 0) {
                TextUtil.send(player, "Opened " + opened + "x " + crate.displayName + ".");
            }
        } finally {
            ROLLING.remove(player.getUuid());
        }
    }

    public static void adminRoll(ServerPlayerEntity player, String crateId) {
        CrateConfig crate = ConfigManager.crates().get(crateId);
        if (crate == null || !crate.enabled) {
            TextUtil.send(player, "Unknown crate: " + crateId);
            return;
        }
        CrateReward reward = ROLLER.roll(player, crate);
        if (reward == null) {
            TextUtil.send(player, "Crate has no rewards.");
            return;
        }
        RewardResult result = RewardDispatchHandler.give(player, reward, ROLLER.random());
        afterReward(player, crate, result);
    }

    public static void clearRolling(UUID uuid) {
        ROLLING.remove(uuid);
    }

    private static void openAnimated(ServerPlayerEntity player, CrateConfig crate) {
        if (!ROLLING.add(player.getUuid())) {
            TextUtil.send(player, "You are already opening a crate.");
            return;
        }
        if (!CrateKeyService.take(player, crate.requiredKey, 1)) {
            ROLLING.remove(player.getUuid());
            TextUtil.send(player, "You need a " + crate.requiredKey + " to open this crate.");
            return;
        }
        CrateReward reward = ROLLER.roll(player, crate);
        if (reward == null) {
            CrateKeyService.add(player, crate.requiredKey, 1);
            ROLLING.remove(player.getUuid());
            TextUtil.send(player, "Crate has no rewards. Your key was refunded.");
            return;
        }
        TextUtil.send(player, "Opening " + crate.displayName + "...");
        CrateRollAnimationMenu menu = new CrateRollAnimationMenu(player, crate, reward, ROLLER);
        GuiManager.open(menu);
        menu.start(() -> {
            RewardResult result = RewardDispatchHandler.give(player, reward, ROLLER.random());
            if (!result.success()) {
                CrateKeyService.add(player, crate.requiredKey, 1);
                TextUtil.send(player, "Your crate key was refunded because the reward failed.");
            }
            afterReward(player, crate, result);
            ROLLING.remove(player.getUuid());
        });
    }

    private static boolean openInstant(ServerPlayerEntity player, CrateConfig crate, boolean requireKey) {
        if (requireKey && !CrateKeyService.take(player, crate.requiredKey, 1)) {
            TextUtil.send(player, "You need a " + crate.requiredKey + " to open this crate.");
            return false;
        }
        CrateReward reward = ROLLER.roll(player, crate);
        if (reward == null) {
            if (requireKey) {
                CrateKeyService.add(player, crate.requiredKey, 1);
            }
            TextUtil.send(player, "Crate has no rewards. Your key was refunded.");
            return false;
        }
        RewardResult result = RewardDispatchHandler.give(player, reward, ROLLER.random());
        if (!result.success()) {
            if (requireKey) {
                CrateKeyService.add(player, crate.requiredKey, 1);
                TextUtil.send(player, "Your crate key was refunded because the reward failed.");
            }
            return false;
        }
        afterReward(player, crate, result);
        return true;
    }

    static void schedule(ServerPlayerEntity player, int delay, Runnable runnable) {
        ServerScheduler.schedule(player.getServer(), delay, runnable);
    }

    private static void afterReward(ServerPlayerEntity player, CrateConfig crate, RewardResult result) {
        if (result.success()) {
            TextUtil.send(player, "You received " + result.display() + "!");
        } else {
            TextUtil.send(player, "Reward failed: " + result.display());
            return;
        }
        CrateStatsStorage.record(player, crate.id, result);
        TransactionLogService.crate(player, crate.id, result.display(), result.rarity());
        boolean shouldBroadcast = result.broadcast() && ConfigManager.config().crates.broadcastRareRewards && crate.broadcastRareRewards;
        if (shouldBroadcast && player.getServer() != null) {
            player.getServer().getPlayerManager().broadcast(TextUtil.prefixed("Rare reward! " + player.getName().getString() + " received " + result.display() + " from " + crate.displayName + "!"), false);
        }
    }
}
