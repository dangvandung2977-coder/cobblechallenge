package com.yourname.cobbleshopplus.cobblemon;

import com.yourname.cobbleshopplus.crates.CrateReward;

import java.util.Locale;
import java.util.Random;

public final class PokemonRewardBuilder {
    private PokemonRewardBuilder() {
    }

    public static PokemonSpec build(CrateReward reward, String species, Random random) {
        int min = Math.max(1, reward.levelMin);
        int max = Math.max(min, reward.levelMax);
        int level = min + random.nextInt(max - min + 1);
        boolean shiny = reward.shiny || (reward.shinyChance > 0 && random.nextDouble() < reward.shinyChance);
        return new PokemonSpec(sanitize(species), level, shiny, Math.max(0, reward.minIvs), Math.max(0, reward.perfectIvs), reward.nature, reward.ability);
    }

    private static String sanitize(String value) {
        String lower = value == null ? "" : value.toLowerCase(Locale.ROOT);
        return lower.replaceAll("[^a-z0-9_\\-]", "");
    }

    public record PokemonSpec(String species, int level, boolean shiny, int minIvs, int perfectIvs, String nature, String ability) {
        public String commandSpec() {
            StringBuilder builder = new StringBuilder(species).append(" level=").append(level);
            if (shiny) {
                builder.append(" shiny=true");
            }
            if (minIvs > 0) {
                builder.append(" ivs=").append(minIvs);
            }
            return builder.toString();
        }

        public String display() {
            return (shiny ? "Shiny " : "") + species + " Lv." + level;
        }
    }
}
