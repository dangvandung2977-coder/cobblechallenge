/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallenge;
import com.turtlehoarder.cobblemonchallenge.common.gui.CombatRankMenuProvider;
import com.turtlehoarder.cobblemonchallenge.common.gui.CombatRewardMenuProvider;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankManager;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankPlayerData;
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
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal((String)"combatrank").executes(c -> CombatRankCommand.showSelf((ServerCommandSource)c.getSource()))).then(CommandManager.literal((String)"gui").executes(c -> CombatRankCommand.openGui((ServerCommandSource)c.getSource())))).then(CommandManager.literal((String)"rewards").executes(c -> CombatRankCommand.openRewardMenu((ServerCommandSource)c.getSource())))).then(CommandManager.literal((String)"claim").executes(c -> CombatRankCommand.claimRewards((ServerCommandSource)c.getSource())))).then(((LiteralArgumentBuilder)CommandManager.literal((String)"top").executes(c -> CombatRankCommand.showTop((ServerCommandSource)c.getSource(), 10))).then(CommandManager.argument((String)"limit", (ArgumentType)IntegerArgumentType.integer((int)1, (int)50)).executes(c -> CombatRankCommand.showTop((ServerCommandSource)c.getSource(), IntegerArgumentType.getInteger((CommandContext)c, (String)"limit")))))).then(((LiteralArgumentBuilder)CommandManager.literal((String)"set").requires(source -> source.hasPermissionLevel(2))).then(CommandManager.argument((String)"player", (ArgumentType)EntityArgumentType.player()).then(CommandManager.argument((String)"rank", (ArgumentType)StringArgumentType.word()).executes(c -> CombatRankCommand.setRank((ServerCommandSource)c.getSource(), EntityArgumentType.getPlayer((CommandContext)c, (String)"player"), StringArgumentType.getString((CommandContext)c, (String)"rank"))))))).then(((LiteralArgumentBuilder)CommandManager.literal((String)"setelo").requires(source -> source.hasPermissionLevel(2))).then(CommandManager.argument((String)"player", (ArgumentType)EntityArgumentType.player()).then(CommandManager.argument((String)"value", (ArgumentType)IntegerArgumentType.integer((int)0)).executes(c -> CombatRankCommand.setElo((ServerCommandSource)c.getSource(), EntityArgumentType.getPlayer((CommandContext)c, (String)"player"), IntegerArgumentType.getInteger((CommandContext)c, (String)"value"))))))).then(((LiteralArgumentBuilder)CommandManager.literal((String)"addelo").requires(source -> source.hasPermissionLevel(2))).then(CommandManager.argument((String)"player", (ArgumentType)EntityArgumentType.player()).then(CommandManager.argument((String)"value", (ArgumentType)IntegerArgumentType.integer()).executes(c -> CombatRankCommand.addElo((ServerCommandSource)c.getSource(), EntityArgumentType.getPlayer((CommandContext)c, (String)"player"), IntegerArgumentType.getInteger((CommandContext)c, (String)"value"))))))).then(((LiteralArgumentBuilder)CommandManager.literal((String)"reset").requires(source -> source.hasPermissionLevel(2))).then(CommandManager.argument((String)"player", (ArgumentType)EntityArgumentType.player()).executes(c -> CombatRankCommand.resetPlayer((ServerCommandSource)c.getSource(), EntityArgumentType.getPlayer((CommandContext)c, (String)"player")))))).then(((LiteralArgumentBuilder)CommandManager.literal((String)"rankup").requires(source -> source.hasPermissionLevel(2))).then(CommandManager.argument((String)"player", (ArgumentType)EntityArgumentType.player()).executes(c -> CombatRankCommand.rankUpPlayer((ServerCommandSource)c.getSource(), EntityArgumentType.getPlayer((CommandContext)c, (String)"player")))))).then(((LiteralArgumentBuilder)CommandManager.literal((String)"reload").requires(source -> source.hasPermissionLevel(2))).executes(c -> CombatRankCommand.reload((ServerCommandSource)c.getSource()))));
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

    private static int reload(ServerCommandSource source) {
        if (CobblemonChallenge.getImplementation() == null) {
            source.sendError((Text)Text.literal((String)"Combat Rank config provider is unavailable."));
            return 0;
        }
        CombatRankManager.INSTANCE.reloadConfig(CobblemonChallenge.getImplementation());
        source.sendFeedback(() -> Text.literal((String)"Combat Rank config reloaded."), true);
        return 1;
    }
}

