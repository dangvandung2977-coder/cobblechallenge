package com.yourname.cobbleshopplus.crates;

import net.minecraft.server.network.ServerPlayerEntity;

import java.util.List;
import java.util.Random;

public class RewardRoller {
    private final Random random = new Random();

    public CrateReward roll(ServerPlayerEntity player, CrateConfig crate) {
        List<CrateReward> rewards = crate.rewards.stream().filter(reward -> reward.chance > 0).toList();
        rewards = PityService.apply(player, crate, rewards);
        if (rewards.isEmpty()) {
            return null;
        }
        double total = rewards.stream().mapToDouble(reward -> reward.chance).sum();
        double cursor = random.nextDouble() * total;
        for (CrateReward reward : rewards) {
            cursor -= reward.chance;
            if (cursor <= 0) {
                return reward;
            }
        }
        return rewards.get(rewards.size() - 1);
    }

    public Random random() {
        return random;
    }
}
