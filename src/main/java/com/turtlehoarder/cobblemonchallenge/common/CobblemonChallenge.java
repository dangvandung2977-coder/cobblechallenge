/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common;

import com.mojang.brigadier.CommandDispatcher;
import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallengeCommonInterface;
import com.turtlehoarder.cobblemonchallenge.common.command.BotTeamReloadCommand;
import com.turtlehoarder.cobblemonchallenge.common.command.ChallengeCommand;
import com.turtlehoarder.cobblemonchallenge.common.command.CombatRankCommand;
import com.turtlehoarder.cobblemonchallenge.common.command.MatchmakeCommand;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankManager;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import net.minecraft.server.command.ServerCommandSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CobblemonChallenge {
    public static final Logger LOGGER = LoggerFactory.getLogger((String)"cobblemonchallenge");
    public static final String MODID = "cobblemonchallenge";
    public static Boolean CHALLENGE_DISTANCE_RESTRICTION;
    public static int MAX_CHALLENGE_DISTANCE;
    public static int DEFAULT_CHALLENGE_LEVEL;
    public static int DEFAULT_HANDICAP;
    public static int REQUEST_EXPIRATION_MILLIS;
    public static int CHALLENGE_COOLDOWN_MILLIS;
    public static final String CHALLENGE_DISTANCE_CONFIG_NAME = "challengeDistanceRestriction";
    public static final String MAX_CHALLENGE_DISTANCE_CONFIG_NAME = "maxChallengeDistance";
    public static final String DEFAULT_CHALLENGE_LEVEL_CONFIG_NAME = "defaultChallengeLevel";
    public static final String DEFAULT_HANDICAP_CONFIG_NAME = "defaultHandicap";
    public static final String CHALLENGE_EXPIRATION_TIME_CONFIG_NAME = "challengeExpirationTime";
    public static final String CHALLENGE_COOLDOWN_CONFIG_NAME = "challengeCooldownTime";
    public static final String COMBAT_RANK_ENABLED_CONFIG_NAME = "combatRankEnabled";
    public static final String COMBAT_RANK_DEFAULT_ELO_CONFIG_NAME = "combatRankDefaultElo";
    public static final String COMBAT_RANK_ELO_WIN_CONFIG_NAME = "combatRankEloWinBase";
    public static final String COMBAT_RANK_ELO_LOSS_CONFIG_NAME = "combatRankEloLossBase";
    public static final String COMBAT_RANK_SEASON_ID_CONFIG_NAME = "combatRankSeasonId";
    public static final String COMBAT_RANK_THRESHOLDS_CONFIG_NAME = "combatRankEloThresholds";
    public static final String COMBAT_RANK_REWARDS_CONFIG_NAME = "combatRankRewardMoney";
    public static final String COMBAT_RANK_REWARD_ITEMS_CONFIG_NAME = "combatRankRewardItems";
    public static final String COMBAT_RANK_DISPLAY_NAMES_CONFIG_NAME = "combatRankDisplayNames";
    public static final String COMBAT_RANK_ICONS_CONFIG_NAME = "combatRankIcons";
    public static final String COMBAT_RANK_COLORS_CONFIG_NAME = "combatRankColors";
    public static final String COMBAT_RANK_GRADIENTS_CONFIG_NAME = "combatRankGradients";
    public static final String COMBAT_RANK_BROADCAST_MESSAGES_CONFIG_NAME = "combatRankBroadcastMessages";
    public static final String COMBAT_RANK_ANTI_ABUSE_ENABLED_CONFIG_NAME = "combatRankAntiAbuseEnabled";
    public static final String COMBAT_RANK_MIN_BATTLE_SECONDS_CONFIG_NAME = "combatRankAntiAbuseMinBattleSeconds";
    public static final String COMBAT_RANK_OPPONENT_COOLDOWN_SECONDS_CONFIG_NAME = "combatRankAntiAbuseSameOpponentCooldownSeconds";
    public static final String COMBAT_RANK_COBBLEDOLLARS_COMMAND_CONFIG_NAME = "combatRankCobbleDollarsRewardCommand";
    private static CobblemonChallengeCommonInterface implementation;

    public void initializeChallenge(CobblemonChallengeCommonInterface implementation) {
        CobblemonChallenge.implementation = implementation;
        CHALLENGE_DISTANCE_RESTRICTION = implementation.getBooleanConfig(CHALLENGE_DISTANCE_CONFIG_NAME);
        MAX_CHALLENGE_DISTANCE = implementation.getIntConfig(MAX_CHALLENGE_DISTANCE_CONFIG_NAME);
        DEFAULT_CHALLENGE_LEVEL = implementation.getIntConfig(DEFAULT_CHALLENGE_LEVEL_CONFIG_NAME);
        DEFAULT_HANDICAP = implementation.getIntConfig(DEFAULT_HANDICAP_CONFIG_NAME);
        REQUEST_EXPIRATION_MILLIS = implementation.getIntConfig(CHALLENGE_EXPIRATION_TIME_CONFIG_NAME);
        CHALLENGE_COOLDOWN_MILLIS = implementation.getIntConfig(CHALLENGE_COOLDOWN_CONFIG_NAME);
        CombatRankManager.INSTANCE.configure(implementation);
        implementation.registerCommands();
        implementation.registerEvents();
    }

    public static void registerCommands() {
        CommandRegistrationEvent.EVENT.register((commandDispatcher, commandBuildContext, commandSelection) -> {
            ChallengeCommand.register((CommandDispatcher<ServerCommandSource>)commandDispatcher);
            CombatRankCommand.register((CommandDispatcher<ServerCommandSource>)commandDispatcher);
            MatchmakeCommand.register((CommandDispatcher<ServerCommandSource>)commandDispatcher);
            BotTeamReloadCommand.register((CommandDispatcher<ServerCommandSource>)commandDispatcher);
        });
    }

    public static CobblemonChallengeCommonInterface getImplementation() {
        return implementation;
    }
}
