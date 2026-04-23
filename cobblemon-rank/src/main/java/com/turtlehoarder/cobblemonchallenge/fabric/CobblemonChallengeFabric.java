/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.fabric;

import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallenge;
import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallengeCommonInterface;
import com.turtlehoarder.cobblemonchallenge.common.event.ChallengeEventHandler;
import com.turtlehoarder.cobblemonchallenge.fabric.config.ChallengeConfig;
import com.turtlehoarder.cobblemonchallenge.fabric.config.CombatRankFileConfig;
import net.fabricmc.api.ModInitializer;

public class CobblemonChallengeFabric
extends CobblemonChallengeCommonInterface
implements ModInitializer {
    public static String MODID = "cobblemonchallenge";

    public void onInitialize() {
        ChallengeConfig.registerConfigs();
        CombatRankFileConfig.initialize();
        CobblemonChallenge challenge = new CobblemonChallenge();
        challenge.initializeChallenge(this);
    }

    @Override
    public int getIntConfig(String configName) {
        int defaultValue = ChallengeConfig.CONFIG.getOrDefault(configName, 0);
        if (configName.startsWith("combatRank")) {
            return CombatRankFileConfig.getInt(configName, defaultValue);
        }
        return defaultValue;
    }

    @Override
    public boolean getBooleanConfig(String configName) {
        boolean defaultValue = ChallengeConfig.CONFIG.getOrDefault(configName, false);
        if (configName.startsWith("combatRank")) {
            return CombatRankFileConfig.getBoolean(configName, defaultValue);
        }
        return defaultValue;
    }

    @Override
    public String getStringConfig(String configName) {
        if (configName.startsWith("combatRank")) {
            return CombatRankFileConfig.getString(configName, ChallengeConfig.CONFIG.getOrDefault(configName, ""));
        }
        return ChallengeConfig.CONFIG.getOrDefault(configName, "");
    }

    @Override
    public void registerEvents() {
        ChallengeEventHandler.registerEvents();
    }

    @Override
    public void registerCommands() {
        CobblemonChallenge.registerCommands();
    }
}

