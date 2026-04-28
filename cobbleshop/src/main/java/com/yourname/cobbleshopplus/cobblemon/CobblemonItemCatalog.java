package com.yourname.cobbleshopplus.cobblemon;

import com.yourname.cobbleshopplus.core.JsonUtil;
import com.yourname.cobbleshopplus.core.TextUtil;
import com.yourname.cobbleshopplus.config.DefaultConfigFactory;
import com.yourname.cobbleshopplus.sell.SellPriceRegistry;
import com.yourname.cobbleshopplus.shop.ShopCategory;
import com.yourname.cobbleshopplus.shop.ShopItemEntry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CobblemonItemCatalog {
    private static final Map<String, CategorySpec> CATEGORY_SPECS = new LinkedHashMap<>();

    static {
        category("balls", "Poke Balls", "cobblemon:poke_ball", 10);
        category("berries", "Berries", "cobblemon:oran_berry", 11);
        category("apricorns", "Apricorns", "cobblemon:red_apricorn", 12);
        category("held_items", "Held Items", "cobblemon:leftovers", 13);
        category("evolution_items", "Evolution Items", "cobblemon:fire_stone", 14);
        category("battle_items", "Battle Items", "cobblemon:x_attack", 15);
        category("medicine", "Medicine", "cobblemon:potion", 16);
        category("utility", "Utility", "minecraft:ender_chest", 21);
        category("mints", "Mints", "cobblemon:adamant_mint", 24);
        category("tms_trs", "TMs / TRs", "minecraft:paper", 25);
        category("fossils", "Fossils", "cobblemon:helix_fossil", 28);
        category("type_boosts", "Type Gems / Plates", "cobblemon:fire_gem", 29);
    }

    private CobblemonItemCatalog() {
    }

    public static void mergeInto(Path root) throws IOException {
        if (!FabricLoader.getInstance().isModLoaded("cobblemon")) {
            return;
        }
        Map<String, ShopCategory> categorized = new LinkedHashMap<>();
        for (String categoryId : CATEGORY_SPECS.keySet()) {
            categorized.put(categoryId, emptyCategory(categoryId));
        }
        for (Identifier itemId : Registries.ITEM.getIds().stream()
                .filter(id -> "cobblemon".equals(id.getNamespace()))
                .sorted(Comparator.comparing(Identifier::toString))
                .toList()) {
            String path = itemId.getPath();
            if (path.endsWith("_model") || path.endsWith("_cast")) {
                continue;
            }
            String categoryId = categoryFor(path);
            categorized.computeIfAbsent(categoryId, CobblemonItemCatalog::emptyCategory)
                    .items.add(entry(itemId.toString(), categoryId));
        }
        Path categoriesDir = root.resolve("categories");
        for (ShopCategory generated : categorized.values()) {
            if (generated.items.isEmpty()) {
                continue;
            }
            mergeCategory(categoriesDir.resolve(generated.id + ".json"), generated);
        }
        mergeSellPrices(root.resolve("sell-prices.json"), categorized);
        mergeSellGroups(root.resolve("sell-groups.json"), categorized);
    }

    private static void mergeCategory(Path path, ShopCategory generated) throws IOException {
        ShopCategory target = generated;
        if (java.nio.file.Files.exists(path)) {
            target = JsonUtil.read(path, ShopCategory.class);
            if (target.items == null) {
                target.items = new java.util.ArrayList<>();
            }
        }
        Set<String> existing = new HashSet<>();
        for (ShopItemEntry item : target.items) {
            existing.add(item.item);
        }
        boolean changed = false;
        for (ShopItemEntry item : generated.items) {
            if (existing.add(item.item)) {
                item.slot = nextSlot(target.items.size());
                target.items.add(item);
                changed = true;
            }
        }
        if (changed || !java.nio.file.Files.exists(path)) {
            JsonUtil.write(path, target);
        }
    }

    private static void mergeSellPrices(Path path, Map<String, ShopCategory> categorized) throws IOException {
        SellPriceRegistry registry = java.nio.file.Files.exists(path)
                ? JsonUtil.read(path, SellPriceRegistry.class)
                : DefaultConfigFactory.sellPrices();
        if (registry.exactPrices == null) {
            registry.exactPrices = new LinkedHashMap<>();
        }
        for (ShopCategory category : categorized.values()) {
            for (ShopItemEntry item : category.items) {
                registry.exactPrices.putIfAbsent(item.item, Math.max(1, item.sellPrice));
            }
        }
        JsonUtil.write(path, registry);
    }

    private static void mergeSellGroups(Path path, Map<String, ShopCategory> categorized) throws IOException {
        Map<String, Map<String, Long>> groups = java.nio.file.Files.exists(path)
                ? JsonUtil.GSON.fromJson(java.nio.file.Files.readString(path), new com.google.gson.reflect.TypeToken<Map<String, Map<String, Long>>>() {
                }.getType())
                : new LinkedHashMap<>(DefaultConfigFactory.sellPrices().groups);
        if (groups == null) {
            groups = new LinkedHashMap<>();
        }
        Map<String, Long> all = groups.computeIfAbsent("cobblemon_all", ignored -> new LinkedHashMap<>());
        for (ShopCategory category : categorized.values()) {
            Map<String, Long> group = groups.computeIfAbsent(category.id, ignored -> new LinkedHashMap<>());
            for (ShopItemEntry item : category.items) {
                group.putIfAbsent(item.item, Math.max(1, item.sellPrice));
                all.putIfAbsent(item.item, Math.max(1, item.sellPrice));
            }
        }
        JsonUtil.write(path, groups);
    }

    private static ShopCategory emptyCategory(String categoryId) {
        CategorySpec spec = CATEGORY_SPECS.getOrDefault(categoryId, CATEGORY_SPECS.get("utility"));
        ShopCategory category = new ShopCategory();
        category.id = categoryId;
        category.displayName = spec.displayName;
        category.icon = spec.icon;
        category.slot = spec.slot;
        category.rows = 6;
        category.permission = "cobbleshop.category." + categoryId;
        category.enabled = true;
        return category;
    }

    private static ShopItemEntry entry(String itemId, String categoryId) {
        ShopItemEntry entry = new ShopItemEntry();
        entry.id = itemId.substring(itemId.indexOf(':') + 1);
        entry.item = itemId;
        entry.displayName = TextUtil.humanizeId(itemId);
        entry.amount = amountFor(entry.id, categoryId);
        entry.buyPrice = buyPriceFor(entry.id, categoryId);
        entry.sellPrice = Math.max(1, Math.round(entry.buyPrice * 0.25));
        entry.enabled = true;
        entry.lore = List.of("Auto-generated from Cobblemon registry", "Admin can edit this price");
        return entry;
    }

    private static int amountFor(String id, String categoryId) {
        if ("apricorns".equals(categoryId) || "berries".equals(categoryId)) {
            return 1;
        }
        if ("balls".equals(categoryId) && !id.contains("master") && !id.contains("origin")) {
            return 1;
        }
        return 1;
    }

    private static long buyPriceFor(String id, String categoryId) {
        if ("balls".equals(categoryId)) {
            if (id.contains("master") || id.contains("origin")) return 100000;
            if (id.contains("ultra") || id.contains("gigaton") || id.contains("jet")) return 1200;
            if (id.contains("great") || id.contains("leaden") || id.contains("wing")) return 600;
            if (id.contains("quick") || id.contains("dusk") || id.contains("timer") || id.contains("luxury")) return 1500;
            return 300;
        }
        if ("berries".equals(categoryId)) return id.contains("sitrus") || id.contains("lum") || id.contains("starf") ? 300 : 80;
        if ("apricorns".equals(categoryId)) return id.endsWith("_seed") ? 40 : 100;
        if ("evolution_items".equals(categoryId)) return 5000;
        if ("held_items".equals(categoryId)) return expensiveHeldItem(id) ? 20000 : 8000;
        if ("medicine".equals(categoryId)) return medicinePrice(id);
        if ("battle_items".equals(categoryId)) return 800;
        if ("mints".equals(categoryId)) return 5000;
        if ("tms_trs".equals(categoryId)) return 7500;
        if ("fossils".equals(categoryId)) return 12000;
        if ("type_boosts".equals(categoryId)) return 3000;
        return 1000;
    }

    private static long medicinePrice(String id) {
        if (id.contains("rare_candy")) return 15000;
        if (id.contains("max_revive")) return 8000;
        if (id.contains("revive")) return 2500;
        if (id.contains("max_potion")) return 3000;
        if (id.contains("hyper_potion")) return 1500;
        if (id.contains("super_potion")) return 700;
        if (id.contains("potion")) return 300;
        if (id.contains("candy")) return 2000;
        return 300;
    }

    private static boolean expensiveHeldItem(String id) {
        return id.contains("choice_") || id.contains("life_orb") || id.contains("leftovers")
                || id.contains("assault_vest") || id.contains("focus_sash") || id.contains("eviolite");
    }

    private static String categoryFor(String id) {
        if (id.endsWith("_ball") && !id.contains("balloon")) return "balls";
        if (id.endsWith("_berry") || id.contains("berry_")) return "berries";
        if (id.contains("apricorn") || id.startsWith("aprijuice")) return "apricorns";
        if (id.endsWith("_mint") || id.endsWith("_mint_leaf")) return "mints";
        if (isEvolutionItem(id)) return "evolution_items";
        if (isMedicine(id)) return "medicine";
        if (id.startsWith("tm") || id.startsWith("tr") || id.contains("_tm") || id.contains("_tr")) return "tms_trs";
        if (isBattleItem(id)) return "battle_items";
        if (id.contains("fossil")) return "fossils";
        if (id.endsWith("_gem") || id.endsWith("_plate")) return "type_boosts";
        if (isHeldItem(id)) return "held_items";
        return "utility";
    }

    private static boolean isEvolutionItem(String id) {
        return id.endsWith("_stone") || id.equals("link_cable") || id.equals("dubious_disc")
                || id.equals("electirizer") || id.equals("magmarizer") || id.equals("protector")
                || id.equals("reaper_cloth") || id.equals("metal_coat") || id.equals("dragon_scale")
                || id.equals("upgrade") || id.equals("sachet") || id.equals("whipped_dream")
                || id.endsWith("_apple") || id.endsWith("_pot") || id.endsWith("_armor")
                || id.equals("black_augurite") || id.equals("peat_block") || id.equals("metal_alloy")
                || id.startsWith("galarica_") || id.equals("scroll_of_darkness") || id.equals("scroll_of_waters");
    }

    private static boolean isMedicine(String id) {
        return id.contains("potion") || id.contains("heal") || id.contains("revive")
                || id.contains("ether") || id.contains("elixir") || id.contains("candy")
                || id.equals("antidote") || id.equals("awakening") || id.equals("calcium")
                || id.equals("carbos") || id.equals("hp_up") || id.equals("iron")
                || id.equals("protein") || id.equals("zinc") || id.endsWith("_feather");
    }

    private static boolean isBattleItem(String id) {
        return id.startsWith("x_") || id.equals("guard_spec") || id.equals("dire_hit")
                || id.equals("poke_toy") || id.equals("fluffy_tail");
    }

    private static boolean isHeldItem(String id) {
        for (String token : List.of("orb", "band", "scarf", "specs", "vest", "helmet", "belt", "sash",
                "lens", "claw", "herb", "seed", "incense", "bracer", "weight", "anklet", "belt",
                "power_", "choice_", "leftovers", "eviolite", "black_sludge", "light_clay", "air_balloon",
                "weakness_policy", "blunder_policy", "throat_spray", "room_service", "terrain_extender",
                "booster_energy", "charcoal", "magnet", "miracle_seed", "mystic_water")) {
            if (id.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private static int nextSlot(int index) {
        int[] slots = {
                10, 11, 12, 13, 14, 15, 16,
                19, 20, 21, 22, 23, 24, 25,
                28, 29, 30, 31, 32, 33, 34,
                37, 38, 39, 40, 41, 42, 43
        };
        return slots[index % slots.length];
    }

    private static void category(String id, String displayName, String icon, int slot) {
        CATEGORY_SPECS.put(id, new CategorySpec(displayName, icon, slot));
    }

    private record CategorySpec(String displayName, String icon, int slot) {
    }
}
