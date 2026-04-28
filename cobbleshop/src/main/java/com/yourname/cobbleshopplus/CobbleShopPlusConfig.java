package com.yourname.cobbleshopplus;

import java.util.ArrayList;
import java.util.List;

public class CobbleShopPlusConfig {
    public Economy economy = new Economy();
    public Shop shop = new Shop();
    public Sell sell = new Sell();
    public Crates crates = new Crates();
    public Logging logging = new Logging();

    public static class Economy {
        public String preferredBackend = "COBBLEDOLLARS";
        public FallbackEconomy fallbackEconomy = new FallbackEconomy();
        public String currencySymbol = "$";
        public boolean formatWithCommas = true;
    }

    public static class FallbackEconomy {
        public boolean enabled = false;
        public long startingBalance = 0;
    }

    public static class Shop {
        public boolean enabled = true;
        public String title = "CobbleShop";
        public int rows = 6;
        public boolean allowShiftBuy = true;
        public boolean allowBuyMax = true;
        public int taxPercent = 0;
        public boolean dailyShopEnabled = true;
        public int dailyShopRefreshHours = 24;
        public String fillerItem = "minecraft:gray_stained_glass_pane";
        public String closeItem = "minecraft:barrier";
        public String backItem = "minecraft:arrow";
    }

    public static class Sell {
        public boolean enabled = true;
        public boolean sellHandEnabled = true;
        public boolean sellAllEnabled = true;
        public boolean sellDropZoneEnabled = true;
        public int sellTaxPercent = 0;
        public boolean preventSellingNamedItems = true;
        public boolean preventSellingDamagedItems = false;
        public List<String> blacklist = new ArrayList<>(List.of(
                "minecraft:bedrock",
                "minecraft:barrier",
                "minecraft:command_block",
                "cobblemon:master_ball"
        ));
    }

    public static class Crates {
        public boolean enabled = true;
        public boolean animationEnabled = true;
        public int animationTicks = 60;
        public boolean showChancesInPreview = true;
        public boolean broadcastRareRewards = true;
        public int maxMassOpen = 10;
        public boolean pityEnabled = true;
        public String fillerItem = "minecraft:black_stained_glass_pane";
        public String closeItem = "minecraft:barrier";
        public String backItem = "minecraft:arrow";
        public String physicalKeyTagPrefix = "cobbleshopplus:key:";
    }

    public static class Logging {
        public boolean logPurchases = true;
        public boolean logSales = true;
        public boolean logCrateRolls = true;
        public boolean logAdminActions = true;
    }
}
