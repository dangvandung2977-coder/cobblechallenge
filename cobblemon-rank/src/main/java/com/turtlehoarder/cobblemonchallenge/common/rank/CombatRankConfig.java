/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.rank;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallengeCommonInterface;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeFormat;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankItemReward;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.util.Formatting;

public class CombatRankConfig {
    private static final Gson GSON = new Gson();
    private static final Pattern HEX_CHAR_COLOR_PATTERN = Pattern.compile("(?i)&#([0-9a-f]{6})");
    private boolean enabled;
    private int defaultElo;
    private int eloWinBase;
    private int eloLossBase;
    private String seasonId;
    private boolean antiAbuseEnabled;
    private int minRankedBattleSeconds;
    private int sameOpponentCooldownSeconds;
    private String cobbleDollarsCommandTemplate;
    private Map<CombatRank, Integer> eloThresholds;
    private Map<CombatRank, Long> rankRewards;
    private Map<CombatRank, List<CombatRankItemReward>> rankRewardItems;
    private Map<CombatRank, String> rankDisplayNames;
    private Map<CombatRank, String> rankIcons;
    private Map<CombatRank, Formatting> rankColors;
    private Map<CombatRank, List<Integer>> rankGradients;
    private Map<CombatRank, String> broadcastMessages;
    private BotFallbackConfig botFallbackConfig;

    public static CombatRankConfig from(CobblemonChallengeCommonInterface implementation) {
        CombatRankConfig config = new CombatRankConfig();
        config.enabled = implementation.getBooleanConfig("combatRankEnabled");
        config.defaultElo = Math.max(0, implementation.getIntConfig("combatRankDefaultElo"));
        config.eloWinBase = Math.max(1, implementation.getIntConfig("combatRankEloWinBase"));
        config.eloLossBase = Math.max(1, implementation.getIntConfig("combatRankEloLossBase"));
        config.seasonId = implementation.getStringConfig("combatRankSeasonId").trim();
        if (config.seasonId.isEmpty()) {
            config.seasonId = "season-1";
        }
        config.antiAbuseEnabled = implementation.getBooleanConfig("combatRankAntiAbuseEnabled");
        config.minRankedBattleSeconds = Math.max(0, implementation.getIntConfig("combatRankAntiAbuseMinBattleSeconds"));
        config.sameOpponentCooldownSeconds = Math.max(0, implementation.getIntConfig("combatRankAntiAbuseSameOpponentCooldownSeconds"));
        String economyTemplate = implementation.getStringConfig("combatRankCobbleDollarsRewardCommand").trim();
        config.cobbleDollarsCommandTemplate = economyTemplate.isEmpty() ? "cobbledollars add %player% %amount%" : economyTemplate;
        config.eloThresholds = CombatRankConfig.parseIntegerMap(implementation.getStringConfig("combatRankEloThresholds"), Map.of(CombatRank.BRONZE, 1000, CombatRank.SILVER, 1150, CombatRank.GOLD, 1300, CombatRank.PLATINUM, 1450, CombatRank.DIAMOND, 1600, CombatRank.MASTER, 1750, CombatRank.LEGEND, 1900));
        config.rankRewards = CombatRankConfig.parseLongMap(implementation.getStringConfig("combatRankRewardMoney"), Map.of(CombatRank.BRONZE, 5000L, CombatRank.SILVER, 15000L, CombatRank.GOLD, 40000L, CombatRank.PLATINUM, 75000L, CombatRank.DIAMOND, 120000L, CombatRank.MASTER, 180000L, CombatRank.LEGEND, 250000L));
        config.rankRewardItems = CombatRankConfig.parseItemRewardMap(implementation.getStringConfig("combatRankRewardItems"), Map.of(CombatRank.BRONZE, List.of(new CombatRankItemReward("minecraft:iron_ingot", 32), new CombatRankItemReward("minecraft:coal", 64), new CombatRankItemReward("minecraft:experience_bottle", 16)), CombatRank.SILVER, List.of(new CombatRankItemReward("minecraft:gold_ingot", 32), new CombatRankItemReward("minecraft:emerald", 16), new CombatRankItemReward("minecraft:diamond", 4), new CombatRankItemReward("minecraft:experience_bottle", 32)), CombatRank.GOLD, List.of(new CombatRankItemReward("minecraft:diamond", 16), new CombatRankItemReward("minecraft:emerald", 48), new CombatRankItemReward("minecraft:netherite_scrap", 2), new CombatRankItemReward("minecraft:experience_bottle", 64)), CombatRank.PLATINUM, List.of(new CombatRankItemReward("minecraft:diamond", 24), new CombatRankItemReward("minecraft:emerald", 64), new CombatRankItemReward("minecraft:netherite_scrap", 4), new CombatRankItemReward("minecraft:enchanted_golden_apple", 1)), CombatRank.DIAMOND, List.of(new CombatRankItemReward("minecraft:netherite_ingot", 2), new CombatRankItemReward("minecraft:diamond", 32), new CombatRankItemReward("minecraft:enchanted_golden_apple", 2), new CombatRankItemReward("minecraft:totem_of_undying", 1)), CombatRank.MASTER, List.of(new CombatRankItemReward("minecraft:netherite_ingot", 4), new CombatRankItemReward("minecraft:diamond", 48), new CombatRankItemReward("minecraft:enchanted_golden_apple", 4), new CombatRankItemReward("minecraft:totem_of_undying", 2)), CombatRank.LEGEND, List.of(new CombatRankItemReward("minecraft:nether_star", 2), new CombatRankItemReward("minecraft:netherite_ingot", 6), new CombatRankItemReward("minecraft:enchanted_golden_apple", 8), new CombatRankItemReward("minecraft:totem_of_undying", 3), new CombatRankItemReward("minecraft:beacon", 1))));
        config.rankDisplayNames = CombatRankConfig.parseStringMap(implementation.getStringConfig("combatRankDisplayNames"), Map.of(CombatRank.BRONZE, "Bronze", CombatRank.SILVER, "Silver", CombatRank.GOLD, "Gold", CombatRank.PLATINUM, "Platinum", CombatRank.DIAMOND, "Diamond", CombatRank.MASTER, "Master", CombatRank.LEGEND, "Legend"), ",");
        config.rankIcons = CombatRankConfig.parseStringMap(implementation.getStringConfig("combatRankIcons"), Map.of(CombatRank.BRONZE, "[B]", CombatRank.SILVER, "[S]", CombatRank.GOLD, "[G]", CombatRank.PLATINUM, "[P]", CombatRank.DIAMOND, "[D]", CombatRank.MASTER, "[M]", CombatRank.LEGEND, "[L]"), ",");
        config.rankColors = CombatRankConfig.parseColorMap(implementation.getStringConfig("combatRankColors"), Map.of(CombatRank.BRONZE, Formatting.GOLD, CombatRank.SILVER, Formatting.GRAY, CombatRank.GOLD, Formatting.YELLOW, CombatRank.PLATINUM, Formatting.BLUE, CombatRank.DIAMOND, Formatting.AQUA, CombatRank.MASTER, Formatting.DARK_RED, CombatRank.LEGEND, Formatting.LIGHT_PURPLE));
        config.rankGradients = CombatRankConfig.parseGradientMap(implementation.getStringConfig("combatRankGradients"), Map.of(CombatRank.BRONZE, List.of(Integer.valueOf(0x2C2C2C), Integer.valueOf(16758861), Integer.valueOf(0xFFAA00)), CombatRank.SILVER, List.of(Integer.valueOf(6317419), Integer.valueOf(12634063), Integer.valueOf(15922681)), CombatRank.GOLD, List.of(Integer.valueOf(12089344), Integer.valueOf(16765005), Integer.valueOf(16773754)), CombatRank.PLATINUM, List.of(Integer.valueOf(2837630), Integer.valueOf(4947911), Integer.valueOf(9422079)), CombatRank.DIAMOND, List.of(Integer.valueOf(3007206), Integer.valueOf(5213183), Integer.valueOf(11923199)), CombatRank.MASTER, List.of(Integer.valueOf(0x6B0000), Integer.valueOf(0xB22222), Integer.valueOf(0xFF6A6A)), CombatRank.LEGEND, List.of(Integer.valueOf(9055202), Integer.valueOf(16731558), Integer.valueOf(16757575))));
        config.broadcastMessages = CombatRankConfig.parseStringMap(implementation.getStringConfig("combatRankBroadcastMessages"), Map.of(CombatRank.BRONZE, "%player% reached %rank% rank!", CombatRank.SILVER, "%player% reached %rank% rank!", CombatRank.GOLD, "%player% reached %rank% rank!", CombatRank.PLATINUM, "%player% reached %rank% rank!", CombatRank.DIAMOND, "%player% reached %rank% rank!", CombatRank.MASTER, "%player% reached %rank% rank!", CombatRank.LEGEND, "%player% reached %rank% rank!"), ";");
        config.botFallbackConfig = BotFallbackConfig.from(implementation);
        return config;
    }

    private static Map<CombatRank, Integer> parseIntegerMap(String rawValue, Map<CombatRank, Integer> defaults) {
        EnumMap<CombatRank, Integer> parsedValues = new EnumMap<CombatRank, Integer>(CombatRank.class);
        parsedValues.putAll(defaults);
        if (rawValue == null || rawValue.isBlank()) {
            return parsedValues;
        }
        for (String token : rawValue.split(",")) {
            String[] splitToken = token.split(":", 2);
            if (splitToken.length != 2) continue;
            try {
                CombatRank rank = CombatRank.valueOf(splitToken[0].trim().toUpperCase(Locale.ROOT));
                int value = Integer.parseInt(splitToken[1].trim());
                parsedValues.put(rank, Math.max(0, value));
            }
            catch (IllegalArgumentException illegalArgumentException) {
                // empty catch block
            }
        }
        return parsedValues;
    }

    private static Map<CombatRank, Long> parseLongMap(String rawValue, Map<CombatRank, Long> defaults) {
        EnumMap<CombatRank, Long> parsedValues = new EnumMap<CombatRank, Long>(CombatRank.class);
        parsedValues.putAll(defaults);
        if (rawValue == null || rawValue.isBlank()) {
            return parsedValues;
        }
        for (String token : rawValue.split(",")) {
            String[] splitToken = token.split(":", 2);
            if (splitToken.length != 2) continue;
            try {
                CombatRank rank = CombatRank.valueOf(splitToken[0].trim().toUpperCase(Locale.ROOT));
                long value = Long.parseLong(splitToken[1].trim());
                parsedValues.put(rank, Math.max(0L, value));
            }
            catch (IllegalArgumentException illegalArgumentException) {
                // empty catch block
            }
        }
        return parsedValues;
    }

    private static Map<CombatRank, String> parseStringMap(String rawValue, Map<CombatRank, String> defaults, String separator) {
        EnumMap<CombatRank, String> parsedValues = new EnumMap<CombatRank, String>(CombatRank.class);
        parsedValues.putAll(defaults);
        if (rawValue == null || rawValue.isBlank()) {
            return parsedValues;
        }
        for (String token : rawValue.split(separator)) {
            String[] splitToken = token.split(":", 2);
            if (splitToken.length != 2) continue;
            try {
                CombatRank rank = CombatRank.valueOf(splitToken[0].trim().toUpperCase(Locale.ROOT));
                parsedValues.put(rank, splitToken[1].trim());
            }
            catch (IllegalArgumentException illegalArgumentException) {
                // empty catch block
            }
        }
        return parsedValues;
    }

    private static Map<CombatRank, List<CombatRankItemReward>> parseItemRewardMap(String rawValue, Map<CombatRank, List<CombatRankItemReward>> defaults) {
        EnumMap<CombatRank, List<CombatRankItemReward>> parsedValues = new EnumMap<CombatRank, List<CombatRankItemReward>>(CombatRank.class);
        parsedValues.putAll(defaults);
        if (rawValue == null || rawValue.isBlank()) {
            return parsedValues;
        }
        for (String rankToken : rawValue.split(";")) {
            String[] splitToken = rankToken.split(":", 2);
            if (splitToken.length != 2) continue;
            try {
                CombatRank rank = CombatRank.valueOf(splitToken[0].trim().toUpperCase(Locale.ROOT));
                String itemsRaw = splitToken[1].trim();
                if (itemsRaw.isBlank()) {
                    parsedValues.put(rank, List.of());
                    continue;
                }
                ArrayList<CombatRankItemReward> rewards = new ArrayList<CombatRankItemReward>();
                for (String itemToken : itemsRaw.split("[|,]")) {
                    String trimmedToken = itemToken.trim();
                    if (trimmedToken.isBlank()) continue;
                    int count = 1;
                    String itemId = trimmedToken;
                    int multiplierIndex = trimmedToken.lastIndexOf(42);
                    if (multiplierIndex < 0) {
                        multiplierIndex = trimmedToken.lastIndexOf(120);
                    }
                    if (multiplierIndex > -1 && multiplierIndex + 1 < trimmedToken.length()) {
                        itemId = trimmedToken.substring(0, multiplierIndex).trim();
                        try {
                            count = Math.max(1, Integer.parseInt(trimmedToken.substring(multiplierIndex + 1).trim()));
                        }
                        catch (NumberFormatException ignored) {
                            count = 1;
                        }
                    }
                    if (itemId.isBlank()) continue;
                    rewards.add(new CombatRankItemReward(itemId, count));
                }
                parsedValues.put(rank, rewards);
            }
            catch (IllegalArgumentException illegalArgumentException) {
                // empty catch block
            }
        }
        return parsedValues;
    }

    private static Map<CombatRank, Formatting> parseColorMap(String rawValue, Map<CombatRank, Formatting> defaults) {
        EnumMap<CombatRank, Formatting> parsedValues = new EnumMap<CombatRank, Formatting>(CombatRank.class);
        parsedValues.putAll(defaults);
        if (rawValue == null || rawValue.isBlank()) {
            return parsedValues;
        }
        for (String token : rawValue.split(",")) {
            String[] splitToken = token.split(":", 2);
            if (splitToken.length != 2) continue;
            try {
                CombatRank rank = CombatRank.valueOf(splitToken[0].trim().toUpperCase(Locale.ROOT));
                Formatting color = Formatting.byName((String)splitToken[1].trim().toLowerCase(Locale.ROOT));
                if (color == null) continue;
                parsedValues.put(rank, color);
            }
            catch (IllegalArgumentException illegalArgumentException) {
                // empty catch block
            }
        }
        return parsedValues;
    }

    private static Map<CombatRank, List<Integer>> parseGradientMap(String rawValue, Map<CombatRank, List<Integer>> defaults) {
        EnumMap<CombatRank, List<Integer>> parsedValues = new EnumMap<CombatRank, List<Integer>>(CombatRank.class);
        parsedValues.putAll(defaults);
        if (rawValue == null || rawValue.isBlank()) {
            return parsedValues;
        }
        for (String token : rawValue.split(",")) {
            String[] splitToken = token.split(":", 2);
            if (splitToken.length != 2) continue;
            try {
                CombatRank rank = CombatRank.valueOf(splitToken[0].trim().toUpperCase(Locale.ROOT));
                List<Integer> gradient = CombatRankConfig.parseGradientStops(splitToken[1].trim());
                if (gradient.isEmpty()) continue;
                parsedValues.put(rank, gradient);
            }
            catch (IllegalArgumentException illegalArgumentException) {
                // empty catch block
            }
        }
        return parsedValues;
    }

    private static List<Integer> parseGradientStops(String rawGradient) {
        int startIndex;
        int closeIndex;
        ArrayList<Integer> colors = new ArrayList<Integer>();
        if (rawGradient == null || rawGradient.isBlank()) {
            return colors;
        }
        String trimmed = rawGradient.trim();
        Matcher matcher = HEX_CHAR_COLOR_PATTERN.matcher(trimmed);
        while (matcher.find()) {
            try {
                colors.add(Integer.parseInt(matcher.group(1), 16) & 0xFFFFFF);
            }
            catch (NumberFormatException numberFormatException) {}
        }
        if (!colors.isEmpty()) {
            return colors;
        }
        if (trimmed.startsWith("<gradient:") && (closeIndex = trimmed.indexOf(62, startIndex = "<gradient:".length())) > startIndex) {
            String colorSection = trimmed.substring(startIndex, closeIndex);
            for (String token : colorSection.split(":")) {
                Integer parsed = CombatRankConfig.parseColorToken(token);
                if (parsed == null) continue;
                colors.add(parsed);
            }
            return colors;
        }
        for (String token : trimmed.split("[>|]")) {
            Integer parsed = CombatRankConfig.parseColorToken(token);
            if (parsed == null) continue;
            colors.add(parsed);
        }
        return colors;
    }

    private static Integer parseColorToken(String rawToken) {
        if (rawToken == null) {
            return null;
        }
        String token = rawToken.trim();
        if (token.isBlank()) {
            return null;
        }
        if (token.startsWith("#")) {
            try {
                return Integer.parseInt(token.substring(1), 16) & 0xFFFFFF;
            }
            catch (NumberFormatException ignored) {
                return null;
            }
        }
        Formatting format = Formatting.byName((String)token.toLowerCase(Locale.ROOT));
        if (format == null || !format.isColor() || format.getColorValue() == null) {
            return null;
        }
        return format.getColorValue();
    }

    private static double parseDouble(String rawValue, double fallback) {
        if (rawValue == null || rawValue.isBlank()) {
            return fallback;
        }
        try {
            return Double.parseDouble(rawValue.trim());
        }
        catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static Map<CombatRank, Map<String, List<BotTeamPreset>>> parseBotTeams(String rawJson) {
        EnumMap<CombatRank, Map<String, List<BotTeamPreset>>> parsed = new EnumMap<CombatRank, Map<String, List<BotTeamPreset>>>(CombatRank.class);
        if (rawJson == null || rawJson.isBlank()) {
            return parsed;
        }
        try {
            JsonObject root = GSON.fromJson(rawJson, JsonObject.class);
            if (root == null) {
                return parsed;
            }
            for (CombatRank rank : CombatRank.values()) {
                JsonElement rankElement = root.get(rank.name());
                if (rankElement == null) {
                    rankElement = root.get(rank.name().toLowerCase(Locale.ROOT));
                }
                if (rankElement == null || rankElement.isJsonNull()) {
                    continue;
                }
                Map<String, List<BotTeamPreset>> formatTeams = new java.util.LinkedHashMap<String, List<BotTeamPreset>>();
                if (rankElement.isJsonArray()) {
                    List<BotTeamPreset> teams = CombatRankConfig.parseBotTeamArray(rankElement.getAsJsonArray());
                    if (!teams.isEmpty()) {
                        formatTeams.put("DEFAULT", teams);
                    }
                } else if (rankElement.isJsonObject()) {
                    JsonObject rankObject = rankElement.getAsJsonObject();
                    for (Map.Entry<String, JsonElement> entry : rankObject.entrySet()) {
                        String formatName = entry.getKey() == null ? "DEFAULT" : entry.getKey().trim().toUpperCase(Locale.ROOT);
                        if (formatName.isBlank()) {
                            formatName = "DEFAULT";
                        }
                        JsonElement formatElement = entry.getValue();
                        if (formatElement == null || !formatElement.isJsonArray()) {
                            continue;
                        }
                        List<BotTeamPreset> teams = CombatRankConfig.parseBotTeamArray(formatElement.getAsJsonArray());
                        if (!teams.isEmpty()) {
                            formatTeams.put(formatName, teams);
                        }
                    }
                }
                if (!formatTeams.isEmpty()) {
                    parsed.put(rank, formatTeams);
                }
            }
        }
        catch (Exception ignored) {
            return parsed;
        }
        return parsed;
    }

    private static List<BotTeamPreset> parseBotTeamArray(JsonArray teamArray) {
        ArrayList<BotTeamPreset> presets = new ArrayList<BotTeamPreset>();
        if (teamArray == null) {
            return presets;
        }
        for (JsonElement teamElement : teamArray) {
            if (teamElement == null || !teamElement.isJsonObject()) {
                continue;
            }
            JsonObject teamObject = teamElement.getAsJsonObject();
            String name = teamObject.has("name") ? teamObject.get("name").getAsString().trim() : "Ranked Bot";
            JsonArray pokemonArray = teamObject.has("pokemon") && teamObject.get("pokemon").isJsonArray() ? teamObject.get("pokemon").getAsJsonArray() : null;
            ArrayList<String> pokemon = new ArrayList<String>();
            if (pokemonArray != null) {
                for (JsonElement pokemonElement : pokemonArray) {
                    if (pokemonElement == null || pokemonElement.isJsonNull()) {
                        continue;
                    }
                    String pokemonSpec = pokemonElement.getAsString().trim();
                    if (!pokemonSpec.isBlank()) {
                        pokemon.add(pokemonSpec);
                    }
                }
            }
            if (!pokemon.isEmpty()) {
                presets.add(new BotTeamPreset(name.isBlank() ? "Ranked Bot" : name, pokemon));
            }
        }
        return presets;
    }

    public CombatRank resolveRank(int elo) {
        CombatRank resolvedRank = CombatRank.BRONZE;
        for (CombatRank rank : CombatRank.values()) {
            int threshold = this.eloThresholds.getOrDefault(rank, 0);
            if (elo < threshold || rank.ordinal() < resolvedRank.ordinal()) continue;
            resolvedRank = rank;
        }
        return resolvedRank;
    }

    public int getMinimumEloForRank(CombatRank rank) {
        return this.eloThresholds.getOrDefault(rank, 0);
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public int getDefaultElo() {
        return this.defaultElo;
    }

    public int getEloWinBase() {
        return this.eloWinBase;
    }

    public int getEloLossBase() {
        return this.eloLossBase;
    }

    public String getSeasonId() {
        return this.seasonId;
    }

    public boolean isAntiAbuseEnabled() {
        return this.antiAbuseEnabled;
    }

    public int getMinRankedBattleSeconds() {
        return this.minRankedBattleSeconds;
    }

    public int getSameOpponentCooldownSeconds() {
        return this.sameOpponentCooldownSeconds;
    }

    public String getCobbleDollarsCommandTemplate() {
        return this.cobbleDollarsCommandTemplate;
    }

    public long getRewardForRank(CombatRank rank) {
        return this.rankRewards.getOrDefault(rank, 0L);
    }

    public List<CombatRankItemReward> getRewardItemsForRank(CombatRank rank) {
        return this.rankRewardItems.getOrDefault(rank, Collections.emptyList());
    }

    public String getRankDisplayName(CombatRank rank) {
        return this.rankDisplayNames.getOrDefault(rank, rank.getDisplayName());
    }

    public String getRankIcon(CombatRank rank) {
        return this.rankIcons.getOrDefault(rank, "");
    }

    public String getRankTag(CombatRank rank) {
        String icon = this.getRankIcon(rank).trim();
        String displayName = this.getRankDisplayName(rank);
        if (icon.isEmpty()) {
            return displayName;
        }
        return icon + " " + displayName;
    }

    public Formatting getRankColor(CombatRank rank) {
        return this.rankColors.getOrDefault(rank, rank.getColor());
    }

    public List<Integer> getRankGradient(CombatRank rank) {
        Integer fallbackColor = this.getRankColor(rank).getColorValue();
        List<Integer> fallback = List.of(Integer.valueOf(fallbackColor == null ? 0xFFFFFF : fallbackColor));
        List<Integer> configured = this.rankGradients.get(rank);
        if (configured == null || configured.isEmpty()) {
            return fallback;
        }
        return configured;
    }

    public String getBroadcastMessage(CombatRank rank) {
        return this.broadcastMessages.getOrDefault(rank, "%player% reached %rank% rank!");
    }

    public BotFallbackConfig getBotFallbackConfig() {
        return this.botFallbackConfig == null ? BotFallbackConfig.disabled() : this.botFallbackConfig;
    }

    public static final class BotFallbackConfig {
        private final boolean enabled;
        private final int waitMinSeconds;
        private final int waitMaxSeconds;
        private final double eloWinMultiplier;
        private final double eloLossMultiplier;
        private final int dailyCountedWins;
        private final Map<CombatRank, Integer> rankAiSkill;
        private final Map<CombatRank, Map<String, List<BotTeamPreset>>> teams;

        private BotFallbackConfig(boolean enabled, int waitMinSeconds, int waitMaxSeconds, double eloWinMultiplier, double eloLossMultiplier, int dailyCountedWins, Map<CombatRank, Integer> rankAiSkill, Map<CombatRank, Map<String, List<BotTeamPreset>>> teams) {
            this.enabled = enabled;
            this.waitMinSeconds = Math.max(0, waitMinSeconds);
            this.waitMaxSeconds = Math.max(this.waitMinSeconds, waitMaxSeconds);
            this.eloWinMultiplier = Math.max(0.0, eloWinMultiplier);
            this.eloLossMultiplier = Math.max(0.0, eloLossMultiplier);
            this.dailyCountedWins = Math.max(0, dailyCountedWins);
            this.rankAiSkill = rankAiSkill == null ? new EnumMap<CombatRank, Integer>(CombatRank.class) : rankAiSkill;
            this.teams = teams == null ? new EnumMap<CombatRank, Map<String, List<BotTeamPreset>>>(CombatRank.class) : teams;
        }

        private static BotFallbackConfig from(CobblemonChallengeCommonInterface implementation) {
            Map<CombatRank, Integer> skills = CombatRankConfig.parseIntegerMap(implementation.getStringConfig("combatRankBotFallbackRankAiSkill"), Map.of(CombatRank.BRONZE, 1, CombatRank.SILVER, 2, CombatRank.GOLD, 4, CombatRank.PLATINUM, 5, CombatRank.DIAMOND, 6, CombatRank.MASTER, 7, CombatRank.LEGEND, 8));
            return new BotFallbackConfig(
                implementation.getBooleanConfig("combatRankBotFallbackEnabled"),
                implementation.getIntConfig("combatRankBotFallbackWaitMinSeconds"),
                implementation.getIntConfig("combatRankBotFallbackWaitMaxSeconds"),
                CombatRankConfig.parseDouble(implementation.getStringConfig("combatRankBotFallbackEloWinMultiplier"), 0.35),
                CombatRankConfig.parseDouble(implementation.getStringConfig("combatRankBotFallbackEloLossMultiplier"), 0.2),
                implementation.getIntConfig("combatRankBotFallbackDailyCountedWins"),
                skills,
                CombatRankConfig.parseBotTeams(implementation.getStringConfig("combatRankBotFallbackTeams"))
            );
        }

        private static BotFallbackConfig disabled() {
            return new BotFallbackConfig(false, 60, 120, 0.35, 0.2, 3, Map.of(), Map.of());
        }

        public boolean isEnabled() {
            return this.enabled;
        }

        public int getWaitMinSeconds() {
            return this.waitMinSeconds;
        }

        public int getWaitMaxSeconds() {
            return this.waitMaxSeconds;
        }

        public double getEloWinMultiplier() {
            return this.eloWinMultiplier;
        }

        public double getEloLossMultiplier() {
            return this.eloLossMultiplier;
        }

        public int getDailyCountedWins() {
            return this.dailyCountedWins;
        }

        public int getAiSkill(CombatRank rank) {
            return Math.max(1, this.rankAiSkill.getOrDefault(rank == null ? CombatRank.BRONZE : rank, 1));
        }

        public List<BotTeamPreset> getTeamPresets(CombatRank rank, ChallengeFormat format) {
            Map<String, List<BotTeamPreset>> byFormat = this.teams.get(rank == null ? CombatRank.BRONZE : rank);
            if (byFormat == null || byFormat.isEmpty()) {
                return List.of();
            }
            String formatName = format == null ? "DEFAULT" : format.name().toUpperCase(Locale.ROOT);
            List<BotTeamPreset> exact = byFormat.get(formatName);
            if (exact != null && !exact.isEmpty()) {
                return exact;
            }
            List<BotTeamPreset> defaults = byFormat.get("DEFAULT");
            return defaults == null ? List.of() : defaults;
        }
    }

    public static final class BotTeamPreset {
        private final String name;
        private final List<String> pokemon;

        public BotTeamPreset(String name, List<String> pokemon) {
            this.name = name == null || name.isBlank() ? "Ranked Bot" : name;
            this.pokemon = pokemon == null ? List.of() : List.copyOf(pokemon);
        }

        public String getName() {
            return this.name;
        }

        public List<String> getPokemon() {
            return this.pokemon;
        }
    }
}
