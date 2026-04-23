/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.fabric.config;

import com.mojang.datafixers.util.Pair;
import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallenge;
import com.turtlehoarder.cobblemonchallenge.fabric.config.ChallengeConfigProvider;
import com.turtlehoarder.cobblemonchallenge.fabric.config.SimpleConfig;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import net.fabricmc.loader.api.FabricLoader;

public class ChallengeConfig {
    private static final String CONFIG_NAMESPACE = "cobblemonchallenge/main";
    private static final String LEGACY_CONFIG_FILE = "cobblemonchallenge-config.properties";
    public static SimpleConfig CONFIG;
    private static ChallengeConfigProvider configs;
    public static Boolean CHALLENGE_DISTANCE_RESTRICTION;
    public static int MAX_CHALLENGE_DISTANCE;
    public static int DEFAULT_CHALLENGE_LEVEL;
    public static int DEFAULT_HANDICAP;
    public static int REQUEST_EXPIRATION_MILLIS;
    public static int CHALLENGE_COOLDOWN_MILLIS;

    public static void registerConfigs() {
        CobblemonChallenge.LOGGER.info("Loading Challenge Configs");
        configs = new ChallengeConfigProvider();
        ChallengeConfig.createConfigs();
        ChallengeConfig.migrateLegacyConfig();
        CONFIG = SimpleConfig.of(CONFIG_NAMESPACE).provider(configs).request();
        ChallengeConfig.assignConfigs();
    }

    private static void createConfigs() {
        configs.addKeyValuePair(new Pair("challengeDistanceRestriction", true));
        configs.addKeyValuePair(new Pair("maxChallengeDistance", 50));
        configs.addKeyValuePair(new Pair("defaultChallengeLevel", 100));
        configs.addKeyValuePair(new Pair("defaultHandicap", 0));
        configs.addKeyValuePair(new Pair("challengeExpirationTime", 60000));
        configs.addKeyValuePair(new Pair("challengeCooldownTime", 5000));
        configs.addKeyValuePair(new Pair("combatRankEnabled", true));
        configs.addKeyValuePair(new Pair("combatRankDefaultElo", 1000));
        configs.addKeyValuePair(new Pair("combatRankEloWinBase", 32));
        configs.addKeyValuePair(new Pair("combatRankEloLossBase", 32));
        configs.addKeyValuePair(new Pair("combatRankSeasonId", "season-1"));
        configs.addKeyValuePair(new Pair("combatRankEloThresholds", "BRONZE:1000,SILVER:1150,GOLD:1300,PLATINUM:1450,DIAMOND:1600,MASTER:1750,LEGEND:1900"));
        configs.addKeyValuePair(new Pair("combatRankRewardMoney", "BRONZE:5000,SILVER:15000,GOLD:40000,PLATINUM:75000,DIAMOND:120000,MASTER:180000,LEGEND:250000"));
        configs.addKeyValuePair(new Pair("combatRankRewardItems", "BRONZE:minecraft:iron_ingot*32|minecraft:coal*64|minecraft:experience_bottle*16;SILVER:minecraft:gold_ingot*32|minecraft:emerald*16|minecraft:diamond*4|minecraft:experience_bottle*32;GOLD:minecraft:diamond*16|minecraft:emerald*48|minecraft:netherite_scrap*2|minecraft:experience_bottle*64;PLATINUM:minecraft:diamond*24|minecraft:emerald*64|minecraft:netherite_scrap*4|minecraft:enchanted_golden_apple*1;DIAMOND:minecraft:netherite_ingot*2|minecraft:diamond*32|minecraft:enchanted_golden_apple*2|minecraft:totem_of_undying*1;MASTER:minecraft:netherite_ingot*4|minecraft:diamond*48|minecraft:enchanted_golden_apple*4|minecraft:totem_of_undying*2;LEGEND:minecraft:nether_star*2|minecraft:netherite_ingot*6|minecraft:enchanted_golden_apple*8|minecraft:totem_of_undying*3|minecraft:beacon*1"));
        configs.addKeyValuePair(new Pair("combatRankDisplayNames", "BRONZE:Bronze,SILVER:Silver,GOLD:Gold,PLATINUM:Platinum,DIAMOND:Diamond,MASTER:Master,LEGEND:Legend"));
        configs.addKeyValuePair(new Pair("combatRankIcons", "BRONZE:[B],SILVER:[S],GOLD:[G],PLATINUM:[P],DIAMOND:[D],MASTER:[M],LEGEND:[L]"));
        configs.addKeyValuePair(new Pair("combatRankColors", "BRONZE:GOLD,SILVER:GRAY,GOLD:YELLOW,PLATINUM:BLUE,DIAMOND:AQUA,MASTER:DARK_RED,LEGEND:LIGHT_PURPLE"));
        configs.addKeyValuePair(new Pair("combatRankGradients", "BRONZE:&#A7590EB&#B76F0Br&#C78508o&#D69C06n&#E6B203z&#F6C800e,SILVER:<gradient:#60656b:#c0c7cf:#f2f5f9>SILVER</gradient>,GOLD:<gradient:#b87800:#ffd04d:#fff27a>GOLD</gradient>,PLATINUM:<gradient:#2b4c7e:#4b7fc7:#8fc4ff>PLATINUM</gradient>,DIAMOND:<gradient:#2de2e6:#4f8bff:#b5eeff>DIAMOND</gradient>,MASTER:<gradient:#6b0000:#b22222:#ff6a6a>MASTER</gradient>,LEGEND:<gradient:#8a2be2:#ff4da6:#ffb347>LEGEND</gradient>"));
        configs.addKeyValuePair(new Pair("combatRankBroadcastMessages", "BRONZE:%player% reached %rank%!;SILVER:%player% reached %rank%!;GOLD:%player% reached %rank%!;PLATINUM:%player% reached %rank%!;DIAMOND:%player% reached %rank%!;MASTER:%player% reached %rank%!;LEGEND:%player% reached %rank%!"));
        configs.addKeyValuePair(new Pair("combatRankAntiAbuseEnabled", true));
        configs.addKeyValuePair(new Pair("combatRankAntiAbuseMinBattleSeconds", 45));
        configs.addKeyValuePair(new Pair("combatRankAntiAbuseSameOpponentCooldownSeconds", 300));
        configs.addKeyValuePair(new Pair("combatRankCobbleDollarsRewardCommand", "cobbledollars add %player% %amount%"));
    }

    private static void assignConfigs() {
        CHALLENGE_COOLDOWN_MILLIS = CONFIG.getOrDefault("challengeCooldownTime", 5000);
        CHALLENGE_DISTANCE_RESTRICTION = CONFIG.getOrDefault("challengeDistanceRestriction", true);
        DEFAULT_CHALLENGE_LEVEL = CONFIG.getOrDefault("defaultChallengeLevel", 50);
        DEFAULT_HANDICAP = CONFIG.getOrDefault("defaultHandicap", 0);
        MAX_CHALLENGE_DISTANCE = CONFIG.getOrDefault("maxChallengeDistance", 50);
        REQUEST_EXPIRATION_MILLIS = CONFIG.getOrDefault("challengeExpirationTime", 60000);
    }

    private static void migrateLegacyConfig() {
        try {
            Path configDir = FabricLoader.getInstance().getConfigDir();
            Path oldPath = configDir.resolve(LEGACY_CONFIG_FILE);
            Path newPath = configDir.resolve("cobblemonchallenge").resolve("main.properties");
            if (Files.exists(oldPath, new LinkOption[0]) && Files.notExists(newPath, new LinkOption[0])) {
                Files.createDirectories(newPath.getParent(), new FileAttribute[0]);
                Files.move(oldPath, newPath, new CopyOption[0]);
            }
        }
        catch (Exception exception) {
            CobblemonChallenge.LOGGER.warn("Could not migrate legacy challenge config to config/cobblemonchallenge/main.properties", (Throwable)exception);
        }
    }
}

