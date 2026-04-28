package com.yourname.cobbleshopplus.crates;

import com.yourname.cobbleshopplus.config.ConfigManager;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.List;

public final class PityService {
    private PityService() {
    }

    public static List<CrateReward> apply(ServerPlayerEntity player, CrateConfig crate, List<CrateReward> rewards) {
        if (!ConfigManager.config().crates.pityEnabled || crate.pity == null || !crate.pity.enabled) {
            return rewards;
        }
        CrateStatsStorage.Stats stats = CrateStatsStorage.stats(player, crate.id);
        if (crate.pity.guaranteedShinyAfter > 0 && stats.opensSinceShiny >= crate.pity.guaranteedShinyAfter) {
            List<CrateReward> shiny = rewards.stream().filter(CrateReward::isShinyLike).toList();
            if (!shiny.isEmpty()) {
                return shiny;
            }
        }
        if (crate.pity.guaranteedRareAfter > 0 && stats.opensSinceRare >= crate.pity.guaranteedRareAfter) {
            List<CrateReward> rare = rewards.stream().filter(CrateReward::isRareLike).toList();
            if (!rare.isEmpty()) {
                return rare;
            }
        }
        return rewards;
    }
}
