package com.yourname.cobbleshopplus.rewards;

import com.yourname.cobbleshopplus.crates.CrateReward;
import com.yourname.cobbleshopplus.crates.RewardResult;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class BundleRewardHandler {
    private BundleRewardHandler() {
    }

    public static RewardResult give(ServerPlayerEntity player, CrateReward reward, Random random) {
        List<String> displays = new ArrayList<>();
        for (CrateReward child : reward.rewards) {
            RewardResult result = RewardDispatchHandler.give(player, child, random);
            if (!result.success()) {
                return result;
            }
            displays.add(result.display());
        }
        return RewardResult.ok("Bundle: " + String.join(", ", displays), reward);
    }
}
