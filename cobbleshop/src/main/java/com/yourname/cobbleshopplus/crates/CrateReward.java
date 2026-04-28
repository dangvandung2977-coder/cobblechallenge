package com.yourname.cobbleshopplus.crates;

import java.util.ArrayList;
import java.util.List;

public class CrateReward {
    public String id = "";
    public String type = "item";
    public String rarity = "common";
    public double chance = 1.0;
    public boolean broadcast = false;

    public String item = "";
    public int amount = 1;

    public long amountMin = 0;
    public long amountMax = 0;

    public String species = "";
    public String pool = "";
    public int levelMin = 5;
    public int levelMax = 30;
    public boolean shiny = false;
    public double shinyChance = 0.0;
    public int minIvs = 0;
    public int perfectIvs = 0;
    public String nature = "random";
    public String ability = "random";

    public List<String> commands = new ArrayList<>();

    public String crateKey = "";
    public List<CrateReward> rewards = new ArrayList<>();

    public RewardType rewardType() {
        return RewardType.from(type);
    }

    public boolean isRareLike() {
        String lower = rarity == null ? "" : rarity.toLowerCase();
        return broadcast || lower.contains("rare") || lower.contains("legend") || lower.contains("mythic") || lower.contains("shiny") || shiny;
    }

    public boolean isShinyLike() {
        String lower = rarity == null ? "" : rarity.toLowerCase();
        return shiny || lower.contains("shiny");
    }
}
