package com.yourname.cobbleshopplus.config;

import java.util.ArrayList;
import java.util.List;

public class LoadReport {
    public int categories;
    public int shopItems;
    public int sellPrices;
    public int crates;
    public int crateRewards;
    public int pokemonPools;
    public int pokemonSpecies;
    public final List<String> warnings = new ArrayList<>();

    public int warningCount() {
        return warnings.size();
    }

    public String shopSummary() {
        return "Categories: " + categories + ", Items: " + shopItems + ", Warnings: " + warningCount();
    }

    public String crateSummary() {
        return "Crates: " + crates + ", Rewards: " + crateRewards + ", Warnings: " + warningCount();
    }
}
