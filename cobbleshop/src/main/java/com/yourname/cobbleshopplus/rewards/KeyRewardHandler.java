package com.yourname.cobbleshopplus.rewards;

import com.yourname.cobbleshopplus.crates.CrateKeyService;
import com.yourname.cobbleshopplus.crates.CrateReward;
import com.yourname.cobbleshopplus.crates.RewardResult;
import net.minecraft.server.network.ServerPlayerEntity;

public final class KeyRewardHandler {
    private KeyRewardHandler() {
    }

    public static RewardResult give(ServerPlayerEntity player, CrateReward reward) {
        if (!CrateKeyService.add(player, reward.crateKey, Math.max(1, reward.amount))) {
            return RewardResult.fail("Key reward failed");
        }
        return RewardResult.ok(Math.max(1, reward.amount) + "x " + reward.crateKey, reward);
    }
}
