package com.yourname.cobbleshopplus.rewards;

import com.yourname.cobbleshopplus.cobblemon.CobblemonPokemonService;
import com.yourname.cobbleshopplus.cobblemon.PokemonRewardBuilder;
import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.crates.CrateReward;
import com.yourname.cobbleshopplus.crates.RewardResult;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Random;

public final class PokemonRewardHandler {
    private PokemonRewardHandler() {
    }

    public static RewardResult give(ServerPlayerEntity player, CrateReward reward, Random random) {
        String species = reward.species == null || reward.species.isBlank()
                ? ConfigManager.pokemonPools().randomSpecies(reward.pool, random)
                : reward.species;
        PokemonRewardBuilder.PokemonSpec spec = PokemonRewardBuilder.build(reward, species, random);
        if (!CobblemonPokemonService.givePokemon(player, spec)) {
            return RewardResult.fail("Pokemon reward failed");
        }
        return new RewardResult(true, spec.display(), reward.rarity, reward.broadcast, spec.shiny(), reward.isRareLike() || spec.shiny());
    }
}
