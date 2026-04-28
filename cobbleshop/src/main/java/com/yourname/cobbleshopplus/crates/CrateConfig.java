package com.yourname.cobbleshopplus.crates;

import java.util.ArrayList;
import java.util.List;

public class CrateConfig {
    public String id = "";
    public String displayName = "";
    public String icon = "minecraft:chest";
    public int slot = -1;
    public String requiredKey = "";
    public String permission = "";
    public boolean enabled = true;
    public boolean broadcastRareRewards = true;
    public Pity pity = new Pity();
    public List<CrateReward> rewards = new ArrayList<>();

    public static class Pity {
        public boolean enabled = true;
        public int guaranteedRareAfter = 80;
        public int guaranteedShinyAfter = 150;
    }
}
