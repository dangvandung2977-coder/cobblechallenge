package com.yourname.cobbleshopplus.config;

import com.yourname.cobbleshopplus.CobbleShopPlusConfig;
import com.yourname.cobbleshopplus.crates.CrateConfig;
import com.yourname.cobbleshopplus.crates.CrateKeyService;
import com.yourname.cobbleshopplus.crates.CrateReward;
import com.yourname.cobbleshopplus.crates.PokemonPoolRegistry;
import com.yourname.cobbleshopplus.sell.SellPriceRegistry;
import com.yourname.cobbleshopplus.shop.ShopCategory;
import com.yourname.cobbleshopplus.shop.ShopItemEntry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DefaultConfigFactory {
    private DefaultConfigFactory() {
    }

    public static CobbleShopPlusConfig mainConfig() {
        return new CobbleShopPlusConfig();
    }

    public static Map<String, ShopCategory> categories() {
        Map<String, ShopCategory> categories = new LinkedHashMap<>();
        categories.put("balls.json", category("balls", "Poke Balls", "cobblemon:poke_ball", 10, List.of(
                item("poke_ball", "cobblemon:poke_ball", "Poke Ball", 1, 200, 50),
                item("great_ball", "cobblemon:great_ball", "Great Ball", 1, 600, 150),
                item("ultra_ball", "cobblemon:ultra_ball", "Ultra Ball", 1, 1200, 300),
                item("quick_ball", "cobblemon:quick_ball", "Quick Ball", 1, 1500, 375),
                item("dusk_ball", "cobblemon:dusk_ball", "Dusk Ball", 1, 1500, 375),
                item("timer_ball", "cobblemon:timer_ball", "Timer Ball", 1, 1400, 350),
                item("repeat_ball", "cobblemon:repeat_ball", "Repeat Ball", 1, 1400, 350),
                item("luxury_ball", "cobblemon:luxury_ball", "Luxury Ball", 1, 1800, 450),
                item("net_ball", "cobblemon:net_ball", "Net Ball", 1, 1200, 300),
                item("heal_ball", "cobblemon:heal_ball", "Heal Ball", 1, 700, 175),
                item("premier_ball", "cobblemon:premier_ball", "Premier Ball", 1, 1000, 250)
        )));
        categories.put("berries.json", category("berries", "Berries", "cobblemon:oran_berry", 11, List.of(
                item("oran_berry", "cobblemon:oran_berry", "Oran Berry", 1, 50, 5),
                item("sitrus_berry", "cobblemon:sitrus_berry", "Sitrus Berry", 1, 250, 18),
                item("lum_berry", "cobblemon:lum_berry", "Lum Berry", 1, 500, 100),
                item("cheri_berry", "cobblemon:cheri_berry", "Cheri Berry", 1, 80, 10),
                item("chesto_berry", "cobblemon:chesto_berry", "Chesto Berry", 1, 80, 10),
                item("pecha_berry", "cobblemon:pecha_berry", "Pecha Berry", 1, 80, 10),
                item("rawst_berry", "cobblemon:rawst_berry", "Rawst Berry", 1, 80, 10),
                item("aspear_berry", "cobblemon:aspear_berry", "Aspear Berry", 1, 80, 10),
                item("leppa_berry", "cobblemon:leppa_berry", "Leppa Berry", 1, 300, 60)
        )));
        categories.put("apricorns.json", category("apricorns", "Apricorns", "cobblemon:red_apricorn", 12, List.of(
                item("red_apricorn", "cobblemon:red_apricorn", "Red Apricorn", 1, 100, 20),
                item("blue_apricorn", "cobblemon:blue_apricorn", "Blue Apricorn", 1, 100, 20),
                item("yellow_apricorn", "cobblemon:yellow_apricorn", "Yellow Apricorn", 1, 100, 20),
                item("green_apricorn", "cobblemon:green_apricorn", "Green Apricorn", 1, 100, 20),
                item("pink_apricorn", "cobblemon:pink_apricorn", "Pink Apricorn", 1, 100, 20),
                item("black_apricorn", "cobblemon:black_apricorn", "Black Apricorn", 1, 100, 20),
                item("white_apricorn", "cobblemon:white_apricorn", "White Apricorn", 1, 100, 20)
        )));
        categories.put("held_items.json", category("held_items", "Held Items", "cobblemon:leftovers", 13, List.of(
                item("leftovers", "cobblemon:leftovers", "Leftovers", 1, 18000, 4500),
                item("choice_scarf", "cobblemon:choice_scarf", "Choice Scarf", 1, 22000, 5500),
                item("choice_band", "cobblemon:choice_band", "Choice Band", 1, 22000, 5500),
                item("choice_specs", "cobblemon:choice_specs", "Choice Specs", 1, 22000, 5500),
                item("life_orb", "cobblemon:life_orb", "Life Orb", 1, 25000, 6250),
                item("focus_sash", "cobblemon:focus_sash", "Focus Sash", 1, 12000, 3000),
                item("assault_vest", "cobblemon:assault_vest", "Assault Vest", 1, 18000, 4500),
                item("rocky_helmet", "cobblemon:rocky_helmet", "Rocky Helmet", 1, 12000, 3000),
                item("expert_belt", "cobblemon:expert_belt", "Expert Belt", 1, 14000, 3500)
        )));
        categories.put("evolution_items.json", category("evolution_items", "Evolution Items", "cobblemon:fire_stone", 14, List.of(
                item("fire_stone", "cobblemon:fire_stone", "Fire Stone", 1, 3500, 900),
                item("water_stone", "cobblemon:water_stone", "Water Stone", 1, 3500, 900),
                item("thunder_stone", "cobblemon:thunder_stone", "Thunder Stone", 1, 3500, 900),
                item("leaf_stone", "cobblemon:leaf_stone", "Leaf Stone", 1, 3500, 900),
                item("moon_stone", "cobblemon:moon_stone", "Moon Stone", 1, 5000, 1250),
                item("sun_stone", "cobblemon:sun_stone", "Sun Stone", 1, 5000, 1250),
                item("dusk_stone", "cobblemon:dusk_stone", "Dusk Stone", 1, 6000, 1500),
                item("dawn_stone", "cobblemon:dawn_stone", "Dawn Stone", 1, 6000, 1500),
                item("shiny_stone", "cobblemon:shiny_stone", "Shiny Stone", 1, 6000, 1500),
                item("ice_stone", "cobblemon:ice_stone", "Ice Stone", 1, 4500, 1100)
        )));
        categories.put("battle_items.json", category("battle_items", "Battle Items", "cobblemon:x_attack", 15, List.of(
                item("x_attack", "cobblemon:x_attack", "X Attack", 1, 700, 150),
                item("x_defense", "cobblemon:x_defense", "X Defense", 1, 700, 150),
                item("x_speed", "cobblemon:x_speed", "X Speed", 1, 700, 150),
                item("x_sp_atk", "cobblemon:x_sp_atk", "X Sp. Atk", 1, 700, 150),
                item("x_sp_def", "cobblemon:x_sp_def", "X Sp. Def", 1, 700, 150)
        )));
        categories.put("medicine.json", category("medicine", "Medicine", "cobblemon:potion", 16, List.of(
                item("potion", "cobblemon:potion", "Potion", 1, 300, 75),
                item("super_potion", "cobblemon:super_potion", "Super Potion", 1, 700, 175),
                item("hyper_potion", "cobblemon:hyper_potion", "Hyper Potion", 1, 1500, 375),
                item("max_potion", "cobblemon:max_potion", "Max Potion", 1, 3000, 750),
                item("revive", "cobblemon:revive", "Revive", 1, 2500, 625),
                item("max_revive", "cobblemon:max_revive", "Max Revive", 1, 8000, 2000),
                item("antidote", "cobblemon:antidote", "Antidote", 1, 150, 30),
                item("paralyze_heal", "cobblemon:paralyze_heal", "Paralyze Heal", 1, 150, 30),
                item("burn_heal", "cobblemon:burn_heal", "Burn Heal", 1, 150, 30),
                item("ice_heal", "cobblemon:ice_heal", "Ice Heal", 1, 150, 30),
                item("awakening", "cobblemon:awakening", "Awakening", 1, 150, 30)
        )));
        categories.put("utility.json", category("utility", "Utility", "minecraft:ender_chest", 21, List.of(
                item("rare_candy", "cobblemon:rare_candy", "Rare Candy", 1, 15000, 0),
                item("exp_candy_s", "cobblemon:exp_candy_s", "Exp. Candy S", 1, 2000, 400),
                item("exp_candy_m", "cobblemon:exp_candy_m", "Exp. Candy M", 1, 6000, 1200),
                item("name_tag", "minecraft:name_tag", "Name Tag", 1, 2500, 500)
        )));
        categories.put("minecraft_blocks.json", category("minecraft_blocks", "Minecraft Blocks", "minecraft:stone", 22, List.of(
                item("stone", "minecraft:stone", "Stone", 64, 320, 64),
                item("oak_log", "minecraft:oak_log", "Oak Log", 32, 480, 96),
                item("glass", "minecraft:glass", "Glass", 32, 400, 80),
                item("obsidian", "minecraft:obsidian", "Obsidian", 8, 1200, 240)
        )));
        categories.put("tms_trs.json", category("tms_trs", "TMs / TRs", "minecraft:paper", 24, List.of()));
        categories.put("daily_shop.json", category("daily_shop", "Daily Shop", "minecraft:clock", 23, List.of()));
        return categories;
    }

    public static SellPriceRegistry sellPrices() {
        SellPriceRegistry registry = new SellPriceRegistry();
        registry.exactPrices.put("minecraft:diamond", 120L);
        registry.exactPrices.put("minecraft:emerald", 80L);
        registry.exactPrices.put("minecraft:iron_ingot", 12L);
        registry.exactPrices.put("minecraft:gold_ingot", 18L);
        registry.exactPrices.put("minecraft:coal", 2L);
        registry.exactPrices.put("minecraft:redstone", 3L);
        registry.exactPrices.put("minecraft:lapis_lazuli", 4L);
        registry.exactPrices.put("cobblemon:oran_berry", 5L);
        registry.exactPrices.put("cobblemon:sitrus_berry", 18L);
        registry.exactPrices.put("cobblemon:poke_ball", 50L);
        registry.exactPrices.put("cobblemon:great_ball", 150L);
        registry.exactPrices.put("cobblemon:ultra_ball", 300L);
        registry.groups.put("ores", mapOf(
                "minecraft:coal", 2L,
                "minecraft:copper_ingot", 6L,
                "minecraft:iron_ingot", 12L,
                "minecraft:gold_ingot", 18L,
                "minecraft:redstone", 3L,
                "minecraft:lapis_lazuli", 4L,
                "minecraft:diamond", 120L,
                "minecraft:emerald", 80L
        ));
        registry.groups.put("farm", mapOf(
                "minecraft:wheat", 2L,
                "minecraft:carrot", 2L,
                "minecraft:potato", 2L,
                "minecraft:beetroot", 2L,
                "minecraft:sugar_cane", 2L
        ));
        registry.groups.put("cobblemon_drops", mapOf(
                "cobblemon:oran_berry", 5L,
                "cobblemon:sitrus_berry", 18L
        ));
        registry.groups.put("junk", mapOf(
                "minecraft:rotten_flesh", 1L,
                "minecraft:string", 1L,
                "minecraft:bone", 2L
        ));
        return registry;
    }

    public static CrateKeyService.KeyFile keys() {
        CrateKeyService.KeyFile file = new CrateKeyService.KeyFile();
        file.keys.put("gen1_key", key("Gen 1 Crate Key", "minecraft:tripwire_hook"));
        file.keys.put("gen2_key", key("Gen 2 Crate Key", "minecraft:tripwire_hook"));
        file.keys.put("gen3_key", key("Gen 3 Crate Key", "minecraft:tripwire_hook"));
        file.keys.put("gen4_key", key("Gen 4 Crate Key", "minecraft:tripwire_hook"));
        file.keys.put("gen5_key", key("Gen 5 Crate Key", "minecraft:tripwire_hook"));
        file.keys.put("gen6_key", key("Gen 6 Crate Key", "minecraft:tripwire_hook"));
        file.keys.put("gen7_key", key("Gen 7 Crate Key", "minecraft:tripwire_hook"));
        file.keys.put("gen8_key", key("Gen 8 Crate Key", "minecraft:tripwire_hook"));
        file.keys.put("gen9_key", key("Gen 9 Crate Key", "minecraft:tripwire_hook"));
        file.keys.put("shiny_key", key("Shiny Crate Key", "minecraft:amethyst_shard"));
        file.keys.put("legend_key", key("Legend Crate Key", "minecraft:nether_star"));
        file.keys.put("mythical_key", key("Mythical Crate Key", "minecraft:echo_shard"));
        file.keys.put("ball_key", key("Ball Crate Key", "cobblemon:poke_ball"));
        file.keys.put("item_key", key("Item Crate Key", "minecraft:chest"));
        file.keys.put("money_key", key("Money Crate Key", "minecraft:gold_ingot"));
        file.keys.put("held_item_key", key("Held Item Crate Key", "cobblemon:leftovers"));
        return file;
    }

    public static Map<String, CrateConfig> crates() {
        Map<String, CrateConfig> crates = new LinkedHashMap<>();
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20};
        for (int i = 1; i <= 9; i++) {
            crates.put("gen" + i + ".json", genCrate(i, slots[i - 1]));
        }
        crates.put("shiny.json", crate("shiny_crate", "Shiny Crate", "minecraft:amethyst_shard", 22, "shiny_key", List.of(
                pokemonReward("shiny_random", "starter", "", 5, 50, 94, true, "shiny", true),
                pokemonReward("shiny_pseudo", "pseudo_legendary", "", 35, 60, 5, true, "rare_shiny", true),
                pokemonReward("shiny_legendary", "legendary", "", 60, 70, 1, true, "legendary_shiny", true)
        )));
        crates.put("legend.json", crate("legend_crate", "Legend Crate", "minecraft:nether_star", 23, "legend_key", List.of(
                pokemonReward("legendary_random", "legendary", "", 50, 70, 85, false, "legendary", true),
                pokemonReward("legendary_shiny", "legendary", "", 70, 70, 1, true, "legendary_shiny", true),
                itemReward("master_ball", "cobblemon:master_ball", 1, 5, "rare", true),
                moneyReward("legend_money", 5000, 15000, 9, "rare")
        )));
        crates.put("mythical.json", crate("mythical_crate", "Mythical Crate", "minecraft:echo_shard", 24, "mythical_key", List.of(
                pokemonReward("mythical_random", "mythical", "", 50, 70, 90, false, "mythical", true),
                pokemonReward("mythical_shiny", "mythical", "", 70, 70, 1, true, "mythical_shiny", true),
                moneyReward("mythical_money", 4000, 12000, 9, "rare")
        )));
        crates.put("ball.json", crate("ball_crate", "Ball Crate", "cobblemon:ultra_ball", 29, "ball_key", List.of(
                itemReward("poke_ball_bundle", "cobblemon:poke_ball", 32, 35, "common", false),
                itemReward("great_ball_bundle", "cobblemon:great_ball", 24, 25, "common", false),
                itemReward("ultra_ball_bundle", "cobblemon:ultra_ball", 16, 25, "uncommon", false),
                itemReward("quick_ball_bundle", "cobblemon:quick_ball", 12, 12, "uncommon", false),
                itemReward("master_ball", "cobblemon:master_ball", 1, 3, "rare", true)
        )));
        crates.put("item.json", crate("item_crate", "Item Crate", "minecraft:chest", 30, "item_key", List.of(
                itemReward("rare_candy", "cobblemon:rare_candy", 2, 20, "uncommon", false),
                itemReward("diamonds", "minecraft:diamond", 8, 25, "common", false),
                itemReward("gold", "minecraft:gold_ingot", 24, 25, "common", false),
                itemReward("evo_stone", "cobblemon:fire_stone", 1, 15, "uncommon", false),
                moneyReward("item_money", 500, 3000, 15, "common")
        )));
        crates.put("money.json", crate("money_crate", "Money Crate", "minecraft:gold_ingot", 31, "money_key", List.of(
                moneyReward("small_money", 500, 1500, 55, "common"),
                moneyReward("medium_money", 1500, 5000, 35, "uncommon"),
                moneyReward("large_money", 5000, 15000, 9, "rare"),
                moneyReward("jackpot", 25000, 50000, 1, "legendary")
        )));
        crates.put("held_item.json", crate("held_item_crate", "Held Item Crate", "cobblemon:leftovers", 32, "held_item_key", List.of(
                itemReward("leftovers", "cobblemon:leftovers", 1, 18, "rare", true),
                itemReward("choice_scarf", "cobblemon:choice_scarf", 1, 16, "rare", true),
                itemReward("choice_band", "cobblemon:choice_band", 1, 16, "rare", true),
                itemReward("choice_specs", "cobblemon:choice_specs", 1, 16, "rare", true),
                itemReward("life_orb", "cobblemon:life_orb", 1, 12, "rare", true),
                itemReward("focus_sash", "cobblemon:focus_sash", 2, 22, "uncommon", false)
        )));
        crates.put("mega_z_tera.json", disabledCrate("mega_z_tera_crate", "Mega/Z/Tera Crate", "minecraft:nether_star", 33, "item_key"));
        return crates;
    }

    public static Map<String, PokemonPoolRegistry.PokemonPool> pokemonPools() {
        return DefaultPokemonPools.pools();
    }

    private static ShopCategory category(String id, String displayName, String icon, int slot, List<ShopItemEntry> entries) {
        ShopCategory category = new ShopCategory();
        category.id = id;
        category.displayName = displayName;
        category.icon = icon;
        category.slot = slot;
        category.permission = "cobbleshop.category." + id;
        int index = 0;
        for (ShopItemEntry entry : entries) {
            entry.slot = index < 7 ? 10 + index : 19 + (index - 7);
            category.items.add(entry);
            index++;
        }
        return category;
    }

    private static ShopItemEntry item(String id, String item, String displayName, int amount, long buyPrice, long sellPrice) {
        ShopItemEntry entry = new ShopItemEntry();
        entry.id = id;
        entry.item = item;
        entry.displayName = displayName;
        entry.amount = amount;
        entry.buyPrice = buyPrice;
        entry.sellPrice = sellPrice;
        entry.lore = List.of("Price: $" + buyPrice, "Left-click to buy", "Shift-click to buy more");
        return entry;
    }

    private static Map<String, Long> mapOf(Object... pairs) {
        Map<String, Long> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((String) pairs[i], (Long) pairs[i + 1]);
        }
        return map;
    }

    private static CrateKeyService.KeyDefinition key(String displayName, String icon) {
        CrateKeyService.KeyDefinition key = new CrateKeyService.KeyDefinition();
        key.displayName = displayName;
        key.icon = icon;
        key.virtual = true;
        return key;
    }

    private static CrateConfig genCrate(int generation, int slot) {
        return crate("gen" + generation + "_crate", "Gen " + generation + " Crate", "cobblemon:poke_ball", slot, "gen" + generation + "_key", List.of(
                pokemonReward("gen" + generation + "_pokemon", "gen" + generation, "", 5, 35, 78, false, "common", false),
                pokemonReward("gen" + generation + "_shiny", "gen" + generation, "", 20, 45, 2, true, "shiny", true),
                itemReward("ultra_balls", "cobblemon:ultra_ball", 8, 10, "uncommon", false),
                moneyReward("gen_money", 500, 2500, 10, "common")
        ));
    }

    private static CrateConfig crate(String id, String displayName, String icon, int slot, String key, List<CrateReward> rewards) {
        CrateConfig crate = new CrateConfig();
        crate.id = id;
        crate.displayName = displayName;
        crate.icon = icon;
        crate.slot = slot;
        crate.requiredKey = key;
        crate.permission = "pokecrate.open." + id;
        crate.rewards.addAll(rewards);
        return crate;
    }

    private static CrateConfig disabledCrate(String id, String displayName, String icon, int slot, String key) {
        CrateConfig crate = crate(id, displayName, icon, slot, key, List.of());
        crate.enabled = false;
        return crate;
    }

    private static CrateReward itemReward(String id, String item, int amount, double chance, String rarity, boolean broadcast) {
        CrateReward reward = new CrateReward();
        reward.id = id;
        reward.type = "item";
        reward.item = item;
        reward.amount = amount;
        reward.chance = chance;
        reward.rarity = rarity;
        reward.broadcast = broadcast;
        return reward;
    }

    private static CrateReward moneyReward(String id, long min, long max, double chance, String rarity) {
        CrateReward reward = new CrateReward();
        reward.id = id;
        reward.type = "money";
        reward.amountMin = min;
        reward.amountMax = max;
        reward.chance = chance;
        reward.rarity = rarity;
        reward.broadcast = "rare".equals(rarity) || "legendary".equals(rarity);
        return reward;
    }

    private static CrateReward pokemonReward(String id, String pool, String species, int levelMin, int levelMax, double chance, boolean shiny, String rarity, boolean broadcast) {
        CrateReward reward = new CrateReward();
        reward.id = id;
        reward.type = "pokemon";
        reward.pool = pool;
        reward.species = species;
        reward.levelMin = levelMin;
        reward.levelMax = levelMax;
        reward.chance = chance;
        reward.shiny = shiny;
        reward.shinyChance = shiny ? 1.0 : 0.02;
        reward.minIvs = rarity.contains("legend") ? 20 : 10;
        reward.perfectIvs = rarity.contains("shiny") ? 2 : 0;
        reward.rarity = rarity;
        reward.broadcast = broadcast;
        return reward;
    }

    private static PokemonPoolRegistry.PokemonPool pool(String id, String... species) {
        PokemonPoolRegistry.PokemonPool pool = new PokemonPoolRegistry.PokemonPool();
        pool.id = id;
        pool.species = List.of(species);
        return pool;
    }
}

