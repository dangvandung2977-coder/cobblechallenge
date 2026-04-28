package com.yourname.cobbleshopplus.rewards;

import com.yourname.cobbleshopplus.crates.CrateReward;
import com.yourname.cobbleshopplus.crates.RewardResult;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Random;

public final class RewardDispatchHandler {
    private RewardDispatchHandler() {
    }

    public static RewardResult give(ServerPlayerEntity player, CrateReward reward, Random random) {
        return switch (reward.rewardType()) {
            case ITEM -> ItemRewardHandler.give(player, reward);
            case MONEY -> MoneyRewardHandler.give(player, reward, random);
            case POKEMON -> PokemonRewardHandler.give(player, reward, random);
            case COMMAND -> CommandRewardHandler.give(player, reward);
            case KEY -> KeyRewardHandler.give(player, reward);
            case BUNDLE -> BundleRewardHandler.give(player, reward, random);
        };
    }
}
