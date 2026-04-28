/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallenge;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeFormat;
import com.turtlehoarder.cobblemonchallenge.common.gui.CombatRankMenuProvider;
import com.turtlehoarder.cobblemonchallenge.common.gui.CombatRewardMenuProvider;
import com.turtlehoarder.cobblemonchallenge.common.matchmaking.RankedBotMatchManager;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankManager;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankPlayerData;
import com.turtlehoarder.cobblemonchallenge.common.rank.bots.BotTeamService;
import com.turtlehoarder.cobblemonchallenge.common.rank.bots.BotTeamValidationReport;
import java.util.List;
import java.util.Locale;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class CombatRankCommand {
    private CombatRankCommand() {
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CombatRankCommand.buildRankCommand("combatrank"));
        dispatcher.register(CombatRankCommand.buildRankCommand("cobblerank")
            .then(CombatRankCommand.buildBotCommand())
            .then(BotTeamReloadCommand.buildTeamCommand()));
    }

    private static LiteralArgumentBuilder<ServerCommandSource> buildRankCommand(String commandName) {
        return CommandManager.literal(commandName)
            .executes(c -> CombatRankCommand.showSelf(c.getSource()))
            .then(CommandManager.literal("gui").executes(c -> CombatRankCommand.openGui(c.getSource())))
            .then(CommandManager.literal("rewards").executes(c -> CombatRankCommand.openRewardMenu(c.getSource())))
            .then(CommandManager.literal("claim").executes(c -> CombatRankCommand.claimRewards(c.getSource())))
            .then(CommandManager.literal("top")
                .executes(c -> CombatRankCommand.showTop(c.getSource(), 10))
                .then(CommandManager.argument("limit", IntegerArgumentType.integer(1, 50))
                    .executes(c -> CombatRankCommand.showTop(c.getSource(), IntegerArgumentType.getInteger(c, "limit")))))
            .then(CommandManager.literal("set")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.argument("player", EntityArgumentType.player())
                    .then(CommandManager.argument("rank", StringArgumentType.word())
                        .executes(c -> CombatRankCommand.setRank(c.getSource(), EntityArgumentType.getPlayer(c, "player"), StringArgumentType.getString(c, "rank"))))))
            .then(CommandManager.literal("setelo")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.argument("player", EntityArgumentType.player())
                    .then(CommandManager.argument("value", IntegerArgumentType.integer(0))
                        .executes(c -> CombatRankCommand.setElo(c.getSource(), EntityArgumentType.getPlayer(c, "player"), IntegerArgumentType.getInteger(c, "value"))))))
            .then(CommandManager.literal("addelo")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.argument("player", EntityArgumentType.player())
                    .then(CommandManager.argument("value", IntegerArgumentType.integer())
                        .executes(c -> CombatRankCommand.addElo(c.getSource(), EntityArgumentType.getPlayer(c, "player"), IntegerArgumentType.getInteger(c, "value"))))))
            .then(CommandManager.literal("reset")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.argument("player", EntityArgumentType.player())
                    .executes(c -> CombatRankCommand.resetPlayer(c.getSource(), EntityArgumentType.getPlayer(c, "player")))))
            .then(CommandManager.literal("rankup")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.argument("player", EntityArgumentType.player())
                    .executes(c -> CombatRankCommand.rankUpPlayer(c.getSource(), EntityArgumentType.getPlayer(c, "player")))))
            .then(CommandManager.literal("reload")
                .requires(source -> source.hasPermissionLevel(2))
                .executes(c -> CombatRankCommand.reload(c.getSource())));
    }

    private static LiteralArgumentBuilder<ServerCommandSource> buildBotCommand() {
        return CommandManager.literal("bot")
            .requires(source -> source.hasPermissionLevel(2))
            .then(CommandManager.literal("test")
                .then(CommandManager.argument("rank", StringArgumentType.word())
                    .then(CommandManager.argument("format", StringArgumentType.word())
                        .executes(c -> CombatRankCommand.startBotTest(c.getSource(), StringArgumentType.getString(c, "rank"), StringArgumentType.getString(c, "format"))))))
            .then(CommandManager.literal("testteam")
                .then(CommandManager.argument("teamId", StringArgumentType.word())
                    .executes(c -> CombatRankCommand.startBotTeamTest(c.getSource(), StringArgumentType.getString(c, "teamId")))));
    }

    private static int showSelf(ServerCommandSource source) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError((Text)Text.literal((String)"Only players can run this command without arguments."));
            return 0;
        }
        CombatRankPlayerData playerData = CombatRankManager.INSTANCE.getPlayerData(player.getUuid());
        if (playerData == null) {
            source.sendError((Text)Text.literal((String)"Combat Rank is not initialized yet."));
            return 0;
        }
        CombatRank currentRank = playerData.getCurrentRankEnum();
        source.sendFeedback(() -> Text.literal((String)"Combat Rank: ").formatted(Formatting.YELLOW).append(CombatRankManager.INSTANCE.getDisplayRankComponent(currentRank)), false);
        source.sendFeedback(() -> Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Solo ELO: " + String.valueOf(Formatting.WHITE) + playerData.getSoloElo() + String.valueOf(Formatting.GRAY) + " | " + String.valueOf(Formatting.YELLOW) + "Duo ELO: " + String.valueOf(Formatting.WHITE) + playerData.getDuoElo())), false);
        source.sendFeedback(() -> Text.literal((String)(String.valueOf(Formatting.GREEN) + "Solo W/L: " + playerData.getSoloWins() + "/" + playerData.getSoloLosses() + String.valueOf(Formatting.GRAY) + " | " + String.valueOf(Formatting.AQUA) + "Duo W/L: " + playerData.getDuoWins() + "/" + playerData.getDuoLosses())), false);
        return 1;
    }

    private static int openGui(ServerCommandSource source) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError((Text)Text.literal((String)"Only players can open Combat Rank GUI."));
            return 0;
        }
        player.openHandledScreen((NamedScreenHandlerFactory)new CombatRankMenuProvider(player));
        return 1;
    }

    private static int openRewardMenu(ServerCommandSource source) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError((Text)Text.literal((String)"Only players can open reward menu."));
            return 0;
        }
        player.openHandledScreen((NamedScreenHandlerFactory)new CombatRewardMenuProvider(player));
        return 1;
    }

    private static int claimRewards(ServerCommandSource source) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError((Text)Text.literal((String)"Only players can claim rewards."));
            return 0;
        }
        CombatRankManager.ClaimRewardsResult result = CombatRankManager.INSTANCE.claimAvailableRewards(player);
        if (result.claimedRanks() <= 0) {
            source.sendError((Text)Text.literal((String)"No reward available to claim."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)("Claimed " + result.claimedRanks() + " reward rank(s), +" + result.totalReward() + " CobbleDollars, +" + result.totalItems() + " item(s).")), false);
        return 1;
    }

    private static int showTop(ServerCommandSource source, int limit) {
        List<CombatRankManager.LeaderboardEntry> entries = CombatRankManager.INSTANCE.getLeaderboard(limit);
        if (entries.isEmpty()) {
            source.sendError((Text)Text.literal((String)"Combat Rank leaderboard is empty."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)(String.valueOf(Formatting.GOLD) + "Combat Rank Leaderboard")), false);
        for (int index = 0; index < entries.size(); ++index) {
            CombatRankManager.LeaderboardEntry entry = entries.get(index);
            int position = index + 1;
            source.sendFeedback(() -> Text.literal((String)("#" + position + " " + entry.playerName() + " | ")).formatted(Formatting.WHITE).append(CombatRankManager.INSTANCE.getDisplayRankComponent(entry.rank())).append((Text)Text.literal((String)(" | ELO " + entry.elo() + " | W " + entry.wins() + " / L " + entry.losses())).formatted(Formatting.WHITE)), false);
        }
        return 1;
    }

    private static int setRank(ServerCommandSource source, ServerPlayerEntity targetPlayer, String rankValue) {
        CombatRank rank;
        try {
            rank = CombatRank.valueOf(rankValue.toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException exception) {
            source.sendError((Text)Text.literal((String)"Invalid rank. Use: BRONZE, SILVER, GOLD, PLATINUM, DIAMOND, MASTER, LEGEND"));
            return 0;
        }
        CombatRankPlayerData playerData = CombatRankManager.INSTANCE.setRank(targetPlayer, rank);
        if (playerData == null) {
            source.sendError((Text)Text.literal((String)"Combat Rank is not initialized yet."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)("Set rank for " + targetPlayer.getGameProfile().getName() + " to ")).formatted(Formatting.WHITE).append(CombatRankManager.INSTANCE.getDisplayRankComponent(rank)).append((Text)Text.literal((String)(" (Solo " + playerData.getSoloElo() + ", Duo " + playerData.getDuoElo() + ")")).formatted(Formatting.WHITE)), true);
        return 1;
    }

    private static int setElo(ServerCommandSource source, ServerPlayerEntity targetPlayer, int eloValue) {
        CombatRankPlayerData playerData = CombatRankManager.INSTANCE.setElo(targetPlayer, eloValue);
        if (playerData == null) {
            source.sendError((Text)Text.literal((String)"Combat Rank is not initialized yet."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)("Set ELO for " + targetPlayer.getGameProfile().getName() + " to Solo " + playerData.getSoloElo() + " / Duo " + playerData.getDuoElo() + " (")).formatted(Formatting.WHITE).append(CombatRankManager.INSTANCE.getDisplayRankComponent(playerData.getCurrentRankEnum())).append((Text)Text.literal((String)")").formatted(Formatting.WHITE)), true);
        return 1;
    }

    private static int addElo(ServerCommandSource source, ServerPlayerEntity targetPlayer, int eloValue) {
        CombatRankPlayerData playerData = CombatRankManager.INSTANCE.addElo(targetPlayer, eloValue);
        if (playerData == null) {
            source.sendError((Text)Text.literal((String)"Combat Rank is not initialized yet."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)("Updated ELO for " + targetPlayer.getGameProfile().getName() + " to Solo " + playerData.getSoloElo() + " / Duo " + playerData.getDuoElo() + " (")).formatted(Formatting.WHITE).append(CombatRankManager.INSTANCE.getDisplayRankComponent(playerData.getCurrentRankEnum())).append((Text)Text.literal((String)")").formatted(Formatting.WHITE)), true);
        return 1;
    }

    private static int resetPlayer(ServerCommandSource source, ServerPlayerEntity targetPlayer) {
        CombatRankPlayerData playerData = CombatRankManager.INSTANCE.reset(targetPlayer);
        if (playerData == null) {
            source.sendError((Text)Text.literal((String)"Combat Rank is not initialized yet."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)("Reset Combat Rank data for " + targetPlayer.getGameProfile().getName() + " to Solo " + playerData.getSoloElo() + " / Duo " + playerData.getDuoElo())), true);
        return 1;
    }

    private static int rankUpPlayer(ServerCommandSource source, ServerPlayerEntity targetPlayer) {
        CombatRankPlayerData existingData = CombatRankManager.INSTANCE.getPlayerData(targetPlayer.getUuid());
        if (existingData == null) {
            source.sendError((Text)Text.literal((String)"Combat Rank is not initialized yet."));
            return 0;
        }
        CombatRank previousRank = existingData.getCurrentRankEnum();
        CombatRankPlayerData playerData = CombatRankManager.INSTANCE.rankUp(targetPlayer);
        if (playerData == null) {
            source.sendError((Text)Text.literal((String)"Combat Rank is not initialized yet."));
            return 0;
        }
        CombatRank newRank = playerData.getCurrentRankEnum();
        if (newRank == previousRank) {
            source.sendError((Text)Text.literal((String)(targetPlayer.getGameProfile().getName() + " is already at max rank.")));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)("Ranked up " + targetPlayer.getGameProfile().getName() + " to ")).formatted(Formatting.WHITE).append(CombatRankManager.INSTANCE.getDisplayRankComponent(newRank)).append((Text)Text.literal((String)(" (Solo " + playerData.getSoloElo() + ", Duo " + playerData.getDuoElo() + ")")).formatted(Formatting.WHITE)), true);
        return 1;
    }

    private static int startBotTest(ServerCommandSource source, String rankValue, String formatValue) {
        try {
            ServerPlayerEntity player = source.getPlayer();
            if (player == null) {
                source.sendError((Text)Text.literal((String)"Only players can start trainer tests."));
                return 0;
            }
            CombatRank rank = CombatRankCommand.parseRank(rankValue);
            if (rank == null) {
                source.sendError((Text)Text.literal((String)"Invalid rank. Use: BRONZE, SILVER, GOLD, PLATINUM, DIAMOND, MASTER, LEGEND"));
                return 0;
            }
            ChallengeFormat format = CombatRankCommand.parseFormat(formatValue);
            if (format == null) {
                source.sendError((Text)Text.literal((String)"Invalid format. Examples: STANDARD_6V6, STANDARD_DOUBLES_4v4, STANDARD_DOUBLES_6V6"));
                return 0;
            }
            RankedBotMatchManager.BotStartResult result = RankedBotMatchManager.INSTANCE.startDirectBotBattle(player, rank, format, 50, false);
            if (!result.success()) {
                source.sendError((Text)Text.literal((String)("Trainer test failed: " + result.message())));
                return 0;
            }
            source.sendFeedback(() -> Text.literal((String)("Trainer test started. " + result.message())), true);
            return 1;
        }
        catch (Exception exception) {
            CobblemonChallenge.LOGGER.error("Trainer test command failed for rank={} format={}", rankValue, formatValue, exception);
            source.sendError((Text)Text.literal((String)("Trainer test crashed: " + exception.getClass().getSimpleName() + " - " + String.valueOf(exception.getMessage()))));
            return 0;
        }
    }

    private static int startBotTeamTest(ServerCommandSource source, String teamId) {
        try {
            ServerPlayerEntity player = source.getPlayer();
            if (player == null) {
                source.sendError((Text)Text.literal((String)"Only players can start trainer tests."));
                return 0;
            }
            RankedBotMatchManager.BotStartResult result = RankedBotMatchManager.INSTANCE.startDirectBotTeamBattle(player, teamId, 50, false);
            if (!result.success()) {
                source.sendError((Text)Text.literal((String)("Trainer team test failed: " + result.message())));
                return 0;
            }
            source.sendFeedback(() -> Text.literal((String)("Trainer team test started. " + result.message())), true);
            return 1;
        }
        catch (Exception exception) {
            CobblemonChallenge.LOGGER.error("Trainer team test command failed for team={}", teamId, exception);
            source.sendError((Text)Text.literal((String)("Trainer team test crashed: " + exception.getClass().getSimpleName() + " - " + String.valueOf(exception.getMessage()))));
            return 0;
        }
    }

    private static CombatRank parseRank(String rankValue) {
        try {
            return CombatRank.valueOf(rankValue.toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static ChallengeFormat parseFormat(String formatValue) {
        if (formatValue == null || formatValue.isBlank()) {
            return null;
        }
        for (ChallengeFormat format : ChallengeFormat.values()) {
            if (format.name().equals(formatValue) || format.name().equalsIgnoreCase(formatValue)) {
                return format;
            }
        }
        return null;
    }

    private static int reload(ServerCommandSource source) {
        if (CobblemonChallenge.getImplementation() == null) {
            source.sendError((Text)Text.literal((String)"Combat Rank config provider is unavailable."));
            return 0;
        }
        CombatRankManager.INSTANCE.reloadConfig(CobblemonChallenge.getImplementation());
        BotTeamValidationReport botTeamReport = BotTeamService.INSTANCE.reload();
        source.sendFeedback(() -> Text.literal((String)("Combat Rank config reloaded. Rank bot teams: " + botTeamReport.getValidCount() + " valid, " + botTeamReport.getInvalidCount() + " invalid.")), true);
        return 1;
    }
}
