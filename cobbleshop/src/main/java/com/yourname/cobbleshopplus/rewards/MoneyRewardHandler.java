package com.yourname.cobbleshopplus.rewards;

import com.yourname.cobbleshopplus.crates.CrateReward;
import com.yourname.cobbleshopplus.crates.RewardResult;
import com.yourname.cobbleshopplus.economy.EconomyService;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Random;

public final class MoneyRewardHandler {
    private MoneyRewardHandler() {
    }

    public static RewardResult give(ServerPlayerEntity player, CrateReward reward, Random random) {
        long min = Math.max(0, reward.amountMin);
        long max = Math.max(min, reward.amountMax);
        long amount = min == max ? min : min + nextLong(random, max - min + 1);
        if (!EconomyService.enabled() || !EconomyService.deposit(player, amount)) {
            return RewardResult.fail("Money reward failed");
        }
        return RewardResult.ok(EconomyService.format(amount), reward);
    }

    private static long nextLong(Random random, long bound) {
        long bits;
        long value;
        do {
            bits = random.nextLong() >>> 1;
            value = bits % bound;
        } while (bits - value + (bound - 1) < 0L);
        return value;
    }
}
