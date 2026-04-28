/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.fabric.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallenge;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

public final class CombatRankFileConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String LEGACY_FILE_NAME = "cobblemonchallenge-combatrank.json";
    private static final Path FILE_PATH = Path.of("cobblemonchallenge", "combatrank.json");
    private static final List<String> RANK_ORDER = List.of("BRONZE", "SILVER", "GOLD", "PLATINUM", "DIAMOND", "MASTER", "LEGEND");

    private CombatRankFileConfig() {
    }

    public static void initialize() {
        CombatRankFileConfig.loadConfig();
    }

    public static int getInt(String key, int fallback) {
        ConfigData data = CombatRankFileConfig.loadConfig();
        return switch (key) {
            case "combatRankDefaultElo" -> data.defaultElo;
            case "combatRankEloWinBase" -> data.eloWinBase;
            case "combatRankEloLossBase" -> data.eloLossBase;
            case "combatRankAntiAbuseMinBattleSeconds" -> data.antiAbuse.minBattleSeconds;
            case "combatRankAntiAbuseSameOpponentCooldownSeconds" -> data.antiAbuse.sameOpponentCooldownSeconds;
            case "combatRankBotFallbackWaitMinSeconds" -> data.botFallback.waitMinSeconds;
            case "combatRankBotFallbackWaitMaxSeconds" -> data.botFallback.waitMaxSeconds;
            case "combatRankBotFallbackDailyCountedWins" -> data.botFallback.dailyCountedWins;
            default -> fallback;
        };
    }

    public static boolean getBoolean(String key, boolean fallback) {
        ConfigData data = CombatRankFileConfig.loadConfig();
        return switch (key) {
            case "combatRankEnabled" -> data.enabled;
            case "combatRankAntiAbuseEnabled" -> data.antiAbuse.enabled;
            case "combatRankBotFallbackEnabled" -> data.botFallback.enabled;
            default -> fallback;
        };
    }

    public static String getString(String key, String fallback) {
        ConfigData data = CombatRankFileConfig.loadConfig();
        return switch (key) {
            case "combatRankSeasonId" -> data.seasonId;
            case "combatRankEloThresholds" -> CombatRankFileConfig.toRankIntMap(data.eloThresholds);
            case "combatRankRewardMoney" -> CombatRankFileConfig.toRankLongMap(data.rewardMoney);
            case "combatRankRewardItems" -> CombatRankFileConfig.toRankItemMap(data.rewardItems);
            case "combatRankDisplayNames" -> CombatRankFileConfig.toRankStringMap(data.rankDisplayNames, ",");
            case "combatRankIcons" -> CombatRankFileConfig.toRankStringMap(data.rankIcons, ",");
            case "combatRankColors" -> CombatRankFileConfig.toRankStringMap(data.rankColors, ",");
            case "combatRankGradients" -> CombatRankFileConfig.toRankStringMap(data.rankGradients, ",");
            case "combatRankBroadcastMessages" -> CombatRankFileConfig.toRankStringMap(data.broadcastMessages, ";");
            case "combatRankCobbleDollarsRewardCommand" -> data.cobbleDollarsRewardCommand;
            case "combatRankBotFallbackEloWinMultiplier" -> String.valueOf(data.botFallback.eloWinMultiplier);
            case "combatRankBotFallbackEloLossMultiplier" -> String.valueOf(data.botFallback.eloLossMultiplier);
            case "combatRankBotFallbackRankAiSkill" -> CombatRankFileConfig.toRankIntMap(data.botFallback.rankAiSkill);
            case "combatRankBotFallbackTeams" -> GSON.toJson(data.botFallback.teams);
            default -> fallback;
        };
    }

    private static ConfigData loadConfig() {
        try {
            Path configDir = FabricLoader.getInstance().getConfigDir();
            Path configPath = configDir.resolve(FILE_PATH);
            Path legacyPath = configDir.resolve(LEGACY_FILE_NAME);
            if (Files.notExists(configPath, new LinkOption[0]) && Files.exists(legacyPath, new LinkOption[0])) {
                Files.createDirectories(configPath.getParent(), new FileAttribute[0]);
                Files.move(legacyPath, configPath, new CopyOption[0]);
            }
            if (Files.notExists(configPath, new LinkOption[0])) {
                ConfigData defaults = CombatRankFileConfig.defaults();
                CombatRankFileConfig.save(configPath, defaults);
                return defaults;
            }
            try (BufferedReader reader = Files.newBufferedReader(configPath, StandardCharsets.UTF_8)) {
                ConfigData data = (ConfigData)GSON.fromJson((Reader)reader, ConfigData.class);
                if (data == null) {
                    data = CombatRankFileConfig.defaults();
                }
                CombatRankFileConfig.sanitize(data);
                CombatRankFileConfig.save(configPath, data);
                return data;
            }
        }
        catch (Exception exception) {
            CobblemonChallenge.LOGGER.error("Failed to load Combat Rank config file, using defaults.", (Throwable)exception);
            return CombatRankFileConfig.defaults();
        }
    }

    private static void save(Path configPath, ConfigData data) {
        try {
            Files.createDirectories(configPath.getParent(), new FileAttribute[0]);
            try (BufferedWriter writer = Files.newBufferedWriter(configPath, StandardCharsets.UTF_8, new OpenOption[0]);){
                GSON.toJson(data, (Appendable)writer);
            }
        }
        catch (Exception exception) {
            CobblemonChallenge.LOGGER.error("Failed to save Combat Rank config file.", (Throwable)exception);
        }
    }

    private static ConfigData defaults() {
        ConfigData data = new ConfigData();
        data.enabled = true;
        data.defaultElo = 1000;
        data.eloWinBase = 32;
        data.eloLossBase = 32;
        data.seasonId = "season-1";
        data.eloThresholds = new LinkedHashMap<String, Integer>();
        data.eloThresholds.put("BRONZE", 1000);
        data.eloThresholds.put("SILVER", 1150);
        data.eloThresholds.put("GOLD", 1300);
        data.eloThresholds.put("PLATINUM", 1450);
        data.eloThresholds.put("DIAMOND", 1600);
        data.eloThresholds.put("MASTER", 1750);
        data.eloThresholds.put("LEGEND", 1900);
        data.rewardMoney = new LinkedHashMap<String, Long>();
        data.rewardMoney.put("BRONZE", 5000L);
        data.rewardMoney.put("SILVER", 15000L);
        data.rewardMoney.put("GOLD", 40000L);
        data.rewardMoney.put("PLATINUM", 75000L);
        data.rewardMoney.put("DIAMOND", 120000L);
        data.rewardMoney.put("MASTER", 180000L);
        data.rewardMoney.put("LEGEND", 250000L);
        data.rewardItems = new LinkedHashMap<String, List<String>>();
        data.rewardItems.put("BRONZE", new ArrayList<String>(List.of("minecraft:iron_ingot*32", "minecraft:coal*64", "minecraft:experience_bottle*16")));
        data.rewardItems.put("SILVER", new ArrayList<String>(List.of("minecraft:gold_ingot*32", "minecraft:emerald*16", "minecraft:diamond*4", "minecraft:experience_bottle*32")));
        data.rewardItems.put("GOLD", new ArrayList<String>(List.of("minecraft:diamond*16", "minecraft:emerald*48", "minecraft:netherite_scrap*2", "minecraft:experience_bottle*64")));
        data.rewardItems.put("PLATINUM", new ArrayList<String>(List.of("minecraft:diamond*24", "minecraft:emerald*64", "minecraft:netherite_scrap*4", "minecraft:enchanted_golden_apple*1")));
        data.rewardItems.put("DIAMOND", new ArrayList<String>(List.of("minecraft:netherite_ingot*2", "minecraft:diamond*32", "minecraft:enchanted_golden_apple*2", "minecraft:totem_of_undying*1")));
        data.rewardItems.put("MASTER", new ArrayList<String>(List.of("minecraft:netherite_ingot*4", "minecraft:diamond*48", "minecraft:enchanted_golden_apple*4", "minecraft:totem_of_undying*2")));
        data.rewardItems.put("LEGEND", new ArrayList<String>(List.of("minecraft:nether_star*2", "minecraft:netherite_ingot*6", "minecraft:enchanted_golden_apple*8", "minecraft:totem_of_undying*3", "minecraft:beacon*1")));
        data.rankDisplayNames = new LinkedHashMap<String, String>();
        data.rankDisplayNames.put("BRONZE", "Bronze");
        data.rankDisplayNames.put("SILVER", "Silver");
        data.rankDisplayNames.put("GOLD", "Gold");
        data.rankDisplayNames.put("PLATINUM", "Platinum");
        data.rankDisplayNames.put("DIAMOND", "Diamond");
        data.rankDisplayNames.put("MASTER", "Master");
        data.rankDisplayNames.put("LEGEND", "Legend");
        data.rankIcons = new LinkedHashMap<String, String>();
        data.rankIcons.put("BRONZE", "[B]");
        data.rankIcons.put("SILVER", "[S]");
        data.rankIcons.put("GOLD", "[G]");
        data.rankIcons.put("PLATINUM", "[P]");
        data.rankIcons.put("DIAMOND", "[D]");
        data.rankIcons.put("MASTER", "[M]");
        data.rankIcons.put("LEGEND", "[L]");
        data.rankColors = new LinkedHashMap<String, String>();
        data.rankColors.put("BRONZE", "GOLD");
        data.rankColors.put("SILVER", "WHITE");
        data.rankColors.put("GOLD", "GOLD");
        data.rankColors.put("PLATINUM", "BLUE");
        data.rankColors.put("DIAMOND", "AQUA");
        data.rankColors.put("MASTER", "DARK_RED");
        data.rankColors.put("LEGEND", "DARK_PURPLE");
        data.rankGradients = new LinkedHashMap<String, String>();
        data.rankGradients.put("BRONZE", "&#A7590EB&#B76F0Br&#C78508o&#D69C06n&#E6B203z&#F6C800e");
        data.rankGradients.put("SILVER", "<gradient:#60656b:#c0c7cf:#f2f5f9>SILVER</gradient>");
        data.rankGradients.put("GOLD", "<gradient:#b87800:#ffd04d:#fff27a>GOLD</gradient>");
        data.rankGradients.put("PLATINUM", "<gradient:#2b4c7e:#4b7fc7:#8fc4ff>PLATINUM</gradient>");
        data.rankGradients.put("DIAMOND", "<gradient:#2de2e6:#4f8bff:#b5eeff>DIAMOND</gradient>");
        data.rankGradients.put("MASTER", "<gradient:#6b0000:#b22222:#ff6a6a>MASTER</gradient>");
        data.rankGradients.put("LEGEND", "<gradient:#8a2be2:#ff4da6:#ffb347>LEGEND</gradient>");
        data.broadcastMessages = new LinkedHashMap<String, String>();
        data.broadcastMessages.put("BRONZE", "%player% reached %rank%!");
        data.broadcastMessages.put("SILVER", "%player% reached %rank%!");
        data.broadcastMessages.put("GOLD", "%player% reached %rank%!");
        data.broadcastMessages.put("PLATINUM", "%player% reached %rank%!");
        data.broadcastMessages.put("DIAMOND", "%player% reached %rank%!");
        data.broadcastMessages.put("MASTER", "%player% reached %rank%!");
        data.broadcastMessages.put("LEGEND", "%player% reached %rank%!");
        data.antiAbuse = new AntiAbuse();
        data.antiAbuse.enabled = true;
        data.antiAbuse.minBattleSeconds = 45;
        data.antiAbuse.sameOpponentCooldownSeconds = 300;
        data.botFallback = CombatRankFileConfig.defaultBotFallback();
        data.cobbleDollarsRewardCommand = "cobbledollars add %player% %amount%";
        return data;
    }

    private static BotFallback defaultBotFallback() {
        BotFallback botFallback = new BotFallback();
        botFallback.enabled = true;
        botFallback.waitMinSeconds = 60;
        botFallback.waitMaxSeconds = 120;
        botFallback.eloWinMultiplier = 0.35;
        botFallback.eloLossMultiplier = 0.2;
        botFallback.dailyCountedWins = 3;
        botFallback.rankAiSkill = new LinkedHashMap<String, Integer>();
        botFallback.rankAiSkill.put("BRONZE", 1);
        botFallback.rankAiSkill.put("SILVER", 2);
        botFallback.rankAiSkill.put("GOLD", 3);
        botFallback.rankAiSkill.put("PLATINUM", 4);
        botFallback.rankAiSkill.put("DIAMOND", 5);
        botFallback.rankAiSkill.put("MASTER", 6);
        botFallback.rankAiSkill.put("LEGEND", 7);
        botFallback.teams = new LinkedHashMap<String, Map<String, List<BotTeamPreset>>>();
        botFallback.teams.put("BRONZE", CombatRankFileConfig.defaultTeams("Bronze Circuit", List.of("weedle level=50", "caterpie level=50", "wurmple level=50", "kakuna level=50", "metapod level=50", "silcoon level=50")));
        botFallback.teams.put("SILVER", CombatRankFileConfig.defaultTeams("Silver Circuit", List.of("beedrill level=50", "butterfree level=50", "dustox level=50", "kakuna level=50", "metapod level=50", "silcoon level=50")));
        botFallback.teams.put("GOLD", CombatRankFileConfig.defaultTeams("Gold Circuit", List.of("spiritomb level=50", "porygonz level=50", "togekiss level=50", "lucario level=50", "milotic level=50", "garchomp level=50")));
        botFallback.teams.put("PLATINUM", CombatRankFileConfig.defaultTeams("Platinum Circuit", List.of("spiritomb level=50", "porygonz level=50", "togekiss level=50", "lucario level=50", "milotic level=50", "garchomp level=50")));
        botFallback.teams.put("DIAMOND", CombatRankFileConfig.defaultTeams("Diamond Circuit", List.of("spiritomb level=50", "porygonz level=50", "togekiss level=50", "lucario level=50", "milotic level=50", "garchomp level=50")));
        botFallback.teams.put("MASTER", CombatRankFileConfig.defaultTeams("Master Circuit", List.of("spiritomb level=50", "porygonz level=50", "togekiss level=50", "lucario level=50", "milotic level=50", "garchomp level=50")));
        botFallback.teams.put("LEGEND", CombatRankFileConfig.defaultTeams("Legend Circuit", List.of("spiritomb level=50", "porygonz level=50", "togekiss level=50", "lucario level=50", "milotic level=50", "garchomp level=50")));
        return botFallback;
    }

    private static Map<String, List<BotTeamPreset>> defaultTeams(String name, List<String> pokemon) {
        LinkedHashMap<String, List<BotTeamPreset>> byFormat = new LinkedHashMap<String, List<BotTeamPreset>>();
        byFormat.put("DEFAULT", List.of(new BotTeamPreset(name, pokemon)));
        return byFormat;
    }

    private static void sanitize(ConfigData data) {
        if (data.eloThresholds == null) {
            data.eloThresholds = new LinkedHashMap<String, Integer>();
        }
        if (data.rewardMoney == null) {
            data.rewardMoney = new LinkedHashMap<String, Long>();
        }
        if (data.rewardItems == null) {
            data.rewardItems = new LinkedHashMap<String, List<String>>();
        }
        if (data.rankDisplayNames == null) {
            data.rankDisplayNames = new LinkedHashMap<String, String>();
        }
        if (data.rankIcons == null) {
            data.rankIcons = new LinkedHashMap<String, String>();
        }
        if (data.rankColors == null) {
            data.rankColors = new LinkedHashMap<String, String>();
        }
        if (data.rankGradients == null) {
            data.rankGradients = new LinkedHashMap<String, String>();
        }
        if (data.broadcastMessages == null) {
            data.broadcastMessages = new LinkedHashMap<String, String>();
        }
        if (data.antiAbuse == null) {
            data.antiAbuse = new AntiAbuse();
        }
        if (data.botFallback == null) {
            data.botFallback = CombatRankFileConfig.defaultBotFallback();
        }
        if (data.botFallback.rankAiSkill == null) {
            data.botFallback.rankAiSkill = new LinkedHashMap<String, Integer>();
        }
        if (data.botFallback.teams == null) {
            data.botFallback.teams = new LinkedHashMap<String, Map<String, List<BotTeamPreset>>>();
        }
        if (data.cobbleDollarsRewardCommand == null || data.cobbleDollarsRewardCommand.isBlank()) {
            data.cobbleDollarsRewardCommand = "cobbledollars add %player% %amount%";
        }
        if (data.seasonId == null || data.seasonId.isBlank()) {
            data.seasonId = "season-1";
        }
        ConfigData defaults = CombatRankFileConfig.defaults();
        for (String rank : RANK_ORDER) {
            data.eloThresholds.putIfAbsent(rank, defaults.eloThresholds.get(rank));
            data.rewardMoney.putIfAbsent(rank, defaults.rewardMoney.get(rank));
            data.rewardItems.putIfAbsent(rank, defaults.rewardItems.get(rank));
            data.rankDisplayNames.putIfAbsent(rank, defaults.rankDisplayNames.get(rank));
            data.rankIcons.putIfAbsent(rank, defaults.rankIcons.get(rank));
            data.rankColors.putIfAbsent(rank, defaults.rankColors.get(rank));
            data.rankGradients.putIfAbsent(rank, defaults.rankGradients.get(rank));
            data.broadcastMessages.putIfAbsent(rank, defaults.broadcastMessages.get(rank));
            data.rewardItems.put(rank, CombatRankFileConfig.normalizeRewardItems(data.rewardItems.get(rank)));
            data.botFallback.rankAiSkill.putIfAbsent(rank, defaults.botFallback.rankAiSkill.get(rank));
            data.botFallback.teams.putIfAbsent(rank, defaults.botFallback.teams.get(rank));
        }
        data.eloThresholds.put("BRONZE", defaults.eloThresholds.get("BRONZE"));
        data.botFallback.waitMinSeconds = Math.max(0, data.botFallback.waitMinSeconds);
        data.botFallback.waitMaxSeconds = Math.max(data.botFallback.waitMinSeconds, data.botFallback.waitMaxSeconds);
        data.botFallback.eloWinMultiplier = Math.max(0.0, data.botFallback.eloWinMultiplier);
        data.botFallback.eloLossMultiplier = Math.max(0.0, data.botFallback.eloLossMultiplier);
        data.botFallback.dailyCountedWins = Math.max(0, data.botFallback.dailyCountedWins);
    }

    private static List<String> normalizeRewardItems(List<String> rawItems) {
        if (rawItems == null || rawItems.isEmpty()) {
            return new ArrayList<String>();
        }
        ArrayList<String> normalized = new ArrayList<String>();
        for (String rawItem : rawItems) {
            String[] split;
            if (rawItem == null || rawItem.isBlank()) continue;
            for (String token : split = rawItem.split("[|,]")) {
                String cleaned = token.trim();
                if (cleaned.isBlank()) continue;
                normalized.add(cleaned);
            }
        }
        return normalized;
    }

    private static String toRankIntMap(Map<String, Integer> values) {
        ArrayList<String> out = new ArrayList<String>();
        for (String rank : RANK_ORDER) {
            out.add(rank + ":" + String.valueOf(values.getOrDefault(rank, 0)));
        }
        return String.join((CharSequence)",", out);
    }

    private static String toRankLongMap(Map<String, Long> values) {
        ArrayList<String> out = new ArrayList<String>();
        for (String rank : RANK_ORDER) {
            out.add(rank + ":" + String.valueOf(values.getOrDefault(rank, 0L)));
        }
        return String.join((CharSequence)",", out);
    }

    private static String toRankItemMap(Map<String, List<String>> values) {
        ArrayList<String> out = new ArrayList<String>();
        for (String rank : RANK_ORDER) {
            List<String> items = values.getOrDefault(rank, List.of());
            out.add(rank + ":" + String.join((CharSequence)"|", items));
        }
        return String.join((CharSequence)";", out);
    }

    private static String toRankStringMap(Map<String, String> values, String separator) {
        ArrayList<String> out = new ArrayList<String>();
        for (String rank : RANK_ORDER) {
            out.add(rank + ":" + values.getOrDefault(rank, ""));
        }
        return String.join((CharSequence)separator, out);
    }

    private static final class ConfigData {
        private boolean enabled;
        private int defaultElo;
        private int eloWinBase;
        private int eloLossBase;
        private String seasonId;
        private Map<String, Integer> eloThresholds;
        private Map<String, Long> rewardMoney;
        private Map<String, List<String>> rewardItems;
        private Map<String, String> rankDisplayNames;
        private Map<String, String> rankIcons;
        private Map<String, String> rankColors;
        private Map<String, String> rankGradients;
        private Map<String, String> broadcastMessages;
        private AntiAbuse antiAbuse;
        private BotFallback botFallback;
        private String cobbleDollarsRewardCommand;

        private ConfigData() {
        }
    }

    private static final class AntiAbuse {
        private boolean enabled;
        private int minBattleSeconds;
        private int sameOpponentCooldownSeconds;

        private AntiAbuse() {
        }
    }

    private static final class BotFallback {
        private boolean enabled;
        private int waitMinSeconds;
        private int waitMaxSeconds;
        private double eloWinMultiplier;
        private double eloLossMultiplier;
        private int dailyCountedWins;
        private Map<String, Integer> rankAiSkill;
        private Map<String, Map<String, List<BotTeamPreset>>> teams;

        private BotFallback() {
        }
    }

    private static final class BotTeamPreset {
        private String name;
        private List<String> pokemon;

        private BotTeamPreset(String name, List<String> pokemon) {
            this.name = name;
            this.pokemon = new ArrayList<String>(pokemon);
        }
    }
}
