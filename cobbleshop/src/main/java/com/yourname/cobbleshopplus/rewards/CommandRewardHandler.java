package com.yourname.cobbleshopplus.rewards;

import com.yourname.cobbleshopplus.crates.CrateReward;
import com.yourname.cobbleshopplus.crates.RewardResult;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;

public final class CommandRewardHandler {
    private CommandRewardHandler() {
    }

    public static RewardResult give(ServerPlayerEntity player, CrateReward reward) {
        if (reward.commands == null || reward.commands.isEmpty()) {
            return RewardResult.fail("Command reward has no commands");
        }
        ServerCommandSource source = player.getServer().getCommandSource().withLevel(4).withSilent();
        for (String raw : reward.commands) {
            String command = raw.replace("{player}", player.getGameProfile().getName());
            if (command.startsWith("/")) {
                command = command.substring(1);
            }
            try {
                player.getServer().getCommandManager().executeWithPrefix(source, command);
            } catch (RuntimeException exception) {
                return RewardResult.fail("Command reward failed");
            }
        }
        return RewardResult.ok("Command reward", reward);
    }
}
