package com.yourname.cobbleshopplus.config;

import com.google.gson.reflect.TypeToken;
import com.yourname.cobbleshopplus.CobbleShopPlusConfig;
import com.yourname.cobbleshopplus.cobblemon.CobblemonItemCatalog;
import com.yourname.cobbleshopplus.core.JsonUtil;
import com.yourname.cobbleshopplus.crates.CrateConfig;
import com.yourname.cobbleshopplus.crates.CrateKeyService;
import com.yourname.cobbleshopplus.crates.PokemonPoolRegistry;
import com.yourname.cobbleshopplus.sell.SellPriceRegistry;
import com.yourname.cobbleshopplus.shop.ShopCategory;
import com.yourname.cobbleshopplus.shop.ShopItemEntry;
import com.yourname.cobbleshopplus.validation.CrateConfigValidator;
import com.yourname.cobbleshopplus.validation.PriceValidator;
import com.yourname.cobbleshopplus.validation.ShopConfigValidator;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class ConfigManager {
    private static final Path ROOT = FabricLoader.getInstance().getConfigDir().resolve("cobbleshopplus");
    private static CobbleShopPlusConfig config = DefaultConfigFactory.mainConfig();
    private static final Map<String, ShopCategory> categories = new LinkedHashMap<>();
    private static SellPriceRegistry sellPrices = DefaultConfigFactory.sellPrices();
    private static final Map<String, CrateConfig> crates = new LinkedHashMap<>();
    private static final PokemonPoolRegistry pokemonPools = new PokemonPoolRegistry();
    private static CrateKeyService.KeyFile keyFile = DefaultConfigFactory.keys();
    private static LoadReport lastReport = new LoadReport();
    private static MinecraftServer server;

    private ConfigManager() {
    }

    public static LoadReport load(MinecraftServer minecraftServer) {
        server = minecraftServer;
        LoadReport report = new LoadReport();
        try {
            ensureDefaults();
            config = JsonUtil.readOrDefault(ROOT.resolve("config.json"), CobbleShopPlusConfig.class, DefaultConfigFactory.mainConfig());
            loadCategories(report);
            loadSellPrices(report);
            loadKeys(report);
            loadPools(report);
            loadCrates(report);
            new ShopConfigValidator().validate(report);
            new PriceValidator().validate(report);
            new CrateConfigValidator().validate(report);
            Files.createDirectories(dataDir());
        } catch (IOException exception) {
            report.warnings.add("Failed to load config: " + exception.getMessage());
            exception.printStackTrace();
        }
        lastReport = report;
        return report;
    }

    public static Path root() {
        return ROOT;
    }

    public static Path dataDir() {
        return ROOT.resolve("data");
    }

    public static CobbleShopPlusConfig config() {
        return config;
    }

    public static Map<String, ShopCategory> categories() {
        return categories;
    }

    public static Optional<ShopCategory> category(String id) {
        return Optional.ofNullable(categories.get(id));
    }

    public static SellPriceRegistry sellPrices() {
        return sellPrices;
    }

    public static Map<String, CrateConfig> crates() {
        return crates;
    }

    public static Optional<CrateConfig> crate(String id) {
        return Optional.ofNullable(crates.get(id));
    }

    public static PokemonPoolRegistry pokemonPools() {
        return pokemonPools;
    }

    public static CrateKeyService.KeyFile keys() {
        return keyFile;
    }

    public static LoadReport lastReport() {
        return lastReport;
    }

    public static MinecraftServer server() {
        return server;
    }

    public static boolean setPrice(String itemId, long buyPrice, long sellPrice) {
        sellPrices.exactPrices.put(itemId, sellPrice);
        boolean touchedCategory = false;
        for (ShopCategory category : categories.values()) {
            boolean changed = false;
            for (ShopItemEntry entry : category.items) {
                if (entry.id.equalsIgnoreCase(itemId) || entry.item.equalsIgnoreCase(itemId)) {
                    entry.buyPrice = buyPrice;
                    entry.sellPrice = sellPrice;
                    changed = true;
                    touchedCategory = true;
                }
            }
            if (changed) {
                saveCategory(category);
            }
        }
        saveSellPrices();
        return touchedCategory;
    }

    public static void removePrice(String itemId) {
        sellPrices.exactPrices.remove(itemId);
        for (Map<String, Long> group : sellPrices.groups.values()) {
            group.remove(itemId);
        }
        saveSellPrices();
    }

    private static void ensureDefaults() throws IOException {
        Files.createDirectories(ROOT);
        JsonUtil.readOrDefault(ROOT.resolve("config.json"), CobbleShopPlusConfig.class, DefaultConfigFactory.mainConfig());

        Path categoriesDir = ROOT.resolve("categories");
        Files.createDirectories(categoriesDir);
        for (Map.Entry<String, ShopCategory> entry : DefaultConfigFactory.categories().entrySet()) {
            writeIfMissing(categoriesDir.resolve(entry.getKey()), entry.getValue());
        }
        CobblemonItemCatalog.mergeInto(ROOT);

        writeIfMissing(ROOT.resolve("sell-prices.json"), DefaultConfigFactory.sellPrices());
        writeIfMissing(ROOT.resolve("sell-groups.json"), DefaultConfigFactory.sellPrices().groups);
        writeIfMissing(ROOT.resolve("keys.json"), DefaultConfigFactory.keys());

        Path cratesDir = ROOT.resolve("crates");
        Files.createDirectories(cratesDir);
        for (Map.Entry<String, CrateConfig> entry : DefaultConfigFactory.crates().entrySet()) {
            writeIfMissing(cratesDir.resolve(entry.getKey()), entry.getValue());
        }

        Path poolsDir = ROOT.resolve("pokemon-pools");
        Files.createDirectories(poolsDir);
        for (Map.Entry<String, PokemonPoolRegistry.PokemonPool> entry : DefaultConfigFactory.pokemonPools().entrySet()) {
            writeIfMissing(poolsDir.resolve(entry.getKey()), entry.getValue());
        }

        Files.createDirectories(dataDir());
    }

    private static void writeIfMissing(Path path, Object value) throws IOException {
        if (!Files.exists(path)) {
            JsonUtil.write(path, value);
        }
    }

    private static void loadCategories(LoadReport report) throws IOException {
        categories.clear();
        Path dir = ROOT.resolve("categories");
        try (var stream = Files.list(dir)) {
            for (Path path : stream.filter(p -> p.getFileName().toString().endsWith(".json")).sorted(Comparator.comparing(Path::toString)).toList()) {
                try {
                    ShopCategory category = JsonUtil.read(path, ShopCategory.class);
                    if (category == null || category.id == null || category.id.isBlank() || !category.enabled) {
                        continue;
                    }
                    categories.put(category.id, category);
                    report.categories++;
                    report.shopItems += category.items == null ? 0 : (int) category.items.stream().filter(item -> item.enabled).count();
                } catch (IOException exception) {
                    report.warnings.add("Skipped category " + path.getFileName() + ": " + exception.getMessage());
                }
            }
        }
    }

    private static void loadSellPrices(LoadReport report) {
        try {
            sellPrices = JsonUtil.readOrDefault(ROOT.resolve("sell-prices.json"), SellPriceRegistry.class, DefaultConfigFactory.sellPrices());
            Path groupsFile = ROOT.resolve("sell-groups.json");
            if (Files.exists(groupsFile)) {
                Map<String, Map<String, Long>> groups = JsonUtil.GSON.fromJson(
                        Files.readString(groupsFile),
                        new TypeToken<Map<String, Map<String, Long>>>() {
                        }.getType()
                );
                if (groups != null && !groups.isEmpty()) {
                    sellPrices.groups.putAll(groups);
                }
            }
            report.sellPrices = sellPrices.countPrices();
        } catch (IOException exception) {
            sellPrices = DefaultConfigFactory.sellPrices();
            report.warnings.add("Using default sell prices: " + exception.getMessage());
        }
    }

    private static void loadKeys(LoadReport report) {
        try {
            keyFile = JsonUtil.readOrDefault(ROOT.resolve("keys.json"), CrateKeyService.KeyFile.class, DefaultConfigFactory.keys());
            if (keyFile.keys == null) {
                keyFile.keys = new LinkedHashMap<>();
            }
        } catch (IOException exception) {
            keyFile = DefaultConfigFactory.keys();
            report.warnings.add("Using default keys: " + exception.getMessage());
        }
    }

    private static void loadPools(LoadReport report) throws IOException {
        pokemonPools.pools.clear();
        Path dir = ROOT.resolve("pokemon-pools");
        try (var stream = Files.list(dir)) {
            for (Path path : stream.filter(p -> p.getFileName().toString().endsWith(".json")).sorted(Comparator.comparing(Path::toString)).toList()) {
                try {
                    PokemonPoolRegistry.PokemonPool pool = JsonUtil.read(path, PokemonPoolRegistry.PokemonPool.class);
                    if (pool == null || pool.id == null || pool.id.isBlank()) {
                        continue;
                    }
                    pokemonPools.pools.put(pool.id, pool);
                    report.pokemonPools++;
                    report.pokemonSpecies += pool.species == null ? 0 : pool.species.size();
                } catch (IOException exception) {
                    report.warnings.add("Skipped Pokemon pool " + path.getFileName() + ": " + exception.getMessage());
                }
            }
        }
    }

    private static void loadCrates(LoadReport report) throws IOException {
        crates.clear();
        Path dir = ROOT.resolve("crates");
        try (var stream = Files.list(dir)) {
            for (Path path : stream.filter(p -> p.getFileName().toString().endsWith(".json")).sorted(Comparator.comparing(Path::toString)).toList()) {
                try {
                    CrateConfig crate = JsonUtil.read(path, CrateConfig.class);
                    if (crate == null || crate.id == null || crate.id.isBlank() || !crate.enabled) {
                        continue;
                    }
                    crates.put(crate.id, crate);
                    report.crates++;
                    report.crateRewards += crate.rewards == null ? 0 : crate.rewards.size();
                } catch (IOException exception) {
                    report.warnings.add("Skipped crate " + path.getFileName() + ": " + exception.getMessage());
                }
            }
        }
    }

    private static void saveCategory(ShopCategory category) {
        Path path = ROOT.resolve("categories").resolve(category.id + ".json");
        try {
            JsonUtil.write(path, category);
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    private static void saveSellPrices() {
        try {
            JsonUtil.write(ROOT.resolve("sell-prices.json"), sellPrices);
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }
}
