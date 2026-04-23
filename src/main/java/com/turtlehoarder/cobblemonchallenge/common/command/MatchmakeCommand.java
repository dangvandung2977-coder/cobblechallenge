/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallenge;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeFormat;
import com.turtlehoarder.cobblemonchallenge.common.command.ChallengeCommand;
import com.turtlehoarder.cobblemonchallenge.common.gui.MatchmakeMenuProvider;
import com.turtlehoarder.cobblemonchallenge.common.matchmaking.ArenaMatchManager;
import com.turtlehoarder.cobblemonchallenge.common.matchmaking.MatchmakingManager;
import com.turtlehoarder.cobblemonchallenge.common.rank.BattleQueueType;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class MatchmakeCommand {
    private MatchmakeCommand() {
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal((String)"matchmake").executes(c -> MatchmakeCommand.openMenu((ServerCommandSource)c.getSource(), CobblemonChallenge.DEFAULT_CHALLENGE_LEVEL, true))).then(CommandManager.literal((String)"nopreview").executes(c -> MatchmakeCommand.openMenu((ServerCommandSource)c.getSource(), CobblemonChallenge.DEFAULT_CHALLENGE_LEVEL, false)))).then(CommandManager.literal((String)"level").then(((RequiredArgumentBuilder)CommandManager.argument((String)"setLevelTo", (ArgumentType)IntegerArgumentType.integer((int)1, (int)100)).executes(c -> MatchmakeCommand.openMenu((ServerCommandSource)c.getSource(), IntegerArgumentType.getInteger((CommandContext)c, (String)"setLevelTo"), true))).then(CommandManager.literal((String)"nopreview").executes(c -> MatchmakeCommand.openMenu((ServerCommandSource)c.getSource(), IntegerArgumentType.getInteger((CommandContext)c, (String)"setLevelTo"), false)))))).then(CommandManager.literal((String)"leave").executes(c -> MatchmakeCommand.leaveQueue((ServerCommandSource)c.getSource())))).then(CommandManager.literal((String)"cancel").executes(c -> MatchmakeCommand.leaveQueue((ServerCommandSource)c.getSource())))).then(CommandManager.literal((String)"status").executes(c -> MatchmakeCommand.status((ServerCommandSource)c.getSource())))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal((String)"arena").requires(source -> source.hasPermissionLevel(2))).then(CommandManager.literal((String)"set1").executes(c -> MatchmakeCommand.setArenaPosition((ServerCommandSource)c.getSource(), 1)))).then(CommandManager.literal((String)"set2").executes(c -> MatchmakeCommand.setArenaPosition((ServerCommandSource)c.getSource(), 2)))).then(CommandManager.literal((String)"test1").executes(c -> MatchmakeCommand.testArenaTeleport((ServerCommandSource)c.getSource(), 1)))).then(CommandManager.literal((String)"test2").executes(c -> MatchmakeCommand.testArenaTeleport((ServerCommandSource)c.getSource(), 2)))).then(CommandManager.literal((String)"testback").executes(c -> MatchmakeCommand.testArenaBack((ServerCommandSource)c.getSource())))).then(CommandManager.literal((String)"show").executes(c -> MatchmakeCommand.showArenaConfig((ServerCommandSource)c.getSource())))).then(CommandManager.literal((String)"reload").executes(c -> MatchmakeCommand.reloadArenaConfig((ServerCommandSource)c.getSource()))))).then(((LiteralArgumentBuilder)CommandManager.literal((String)"leadtest").requires(source -> source.hasPermissionLevel(2))).then(((RequiredArgumentBuilder)CommandManager.argument((String)"player", (ArgumentType)EntityArgumentType.player()).then(CommandManager.literal((String)"solo6v6").executes(c -> MatchmakeCommand.leadTest((ServerCommandSource)c.getSource(), EntityArgumentType.getPlayer((CommandContext)c, (String)"player"), ChallengeFormat.STANDARD_6V6)))).then(CommandManager.literal((String)"duo4v4").executes(c -> MatchmakeCommand.leadTest((ServerCommandSource)c.getSource(), EntityArgumentType.getPlayer((CommandContext)c, (String)"player"), ChallengeFormat.STANDARD_DOUBLES_4v4))))));
        dispatcher.register((LiteralArgumentBuilder)CommandManager.literal((String)"cancelmatchmake").executes(c -> MatchmakeCommand.leaveQueue((ServerCommandSource)c.getSource())));
    }

    private static int openMenu(ServerCommandSource source, int level, boolean preview) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError((Text)Text.literal((String)"Only players can use matchmaking."));
            return 0;
        }
        if (MatchmakingManager.INSTANCE.isQueued(player.getUuid())) {
            player.openHandledScreen((NamedScreenHandlerFactory)MatchmakeMenuProvider.queuedStatus(player));
            player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.AQUA) + "You are already in queue. Opened queue status menu.")), false);
            return 1;
        }
        if (!MatchmakeCommand.isAllowedBattleLevel(level)) {
            source.sendError((Text)Text.literal((String)"Only level 50 or 100 is allowed."));
            return 0;
        }
        player.openHandledScreen((NamedScreenHandlerFactory)new MatchmakeMenuProvider(player, level, preview));
        player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + "Matchmake setup opened: set Preview + Level, then choose Ranked or Unranked.")), false);
        return 1;
    }

    private static int leaveQueue(ServerCommandSource source) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError((Text)Text.literal((String)"Only players can leave matchmaking queue."));
            return 0;
        }
        boolean removed = MatchmakingManager.INSTANCE.removeFromQueue(player.getUuid());
        if (!removed) {
            source.sendError((Text)Text.literal((String)"You are not currently in matchmaking queue."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)"Left matchmaking queue."), false);
        return 1;
    }

    private static int status(ServerCommandSource source) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError((Text)Text.literal((String)"Only players can check matchmaking status."));
            return 0;
        }
        MatchmakingManager.QueueState state = MatchmakingManager.INSTANCE.getQueueState(player.getUuid());
        if (!state.queued() || state.queue() == null) {
            source.sendFeedback(() -> Text.literal((String)(String.valueOf(Formatting.GRAY) + "Matchmaking status: Idle")), false);
            return 1;
        }
        source.sendFeedback(() -> Text.literal((String)(String.valueOf(Formatting.AQUA) + "Matchmaking status: Queued | " + String.valueOf(Formatting.WHITE) + state.queue().format().getTitle() + String.valueOf(Formatting.GRAY) + " | " + state.queue().queueType().getDisplayName() + String.valueOf(Formatting.GRAY) + " | waiting players: " + state.waitingOpponents() + String.valueOf(Formatting.GRAY) + " | time left: " + MatchmakeCommand.formatSeconds(state.secondsRemaining()))), false);
        return 1;
    }

    private static String formatSeconds(int seconds) {
        int safe = Math.max(0, seconds);
        int minutes = safe / 60;
        int remaining = safe % 60;
        return String.format("%d:%02d", minutes, remaining);
    }

    private static int setArenaPosition(ServerCommandSource source, int slot) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError((Text)Text.literal((String)"Only players can set arena position."));
            return 0;
        }
        boolean success = ArenaMatchManager.INSTANCE.setArenaPositionFromPlayer(player, slot);
        if (!success) {
            source.sendError((Text)Text.literal((String)"Failed to set arena position."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)("Arena position " + slot + " updated from your current location.")), true);
        return 1;
    }

    private static int showArenaConfig(ServerCommandSource source) {
        ArenaMatchManager.INSTANCE.getArenaConfigInfo().forEach(line -> source.sendFeedback(() -> line, false));
        return 1;
    }

    private static int reloadArenaConfig(ServerCommandSource source) {
        ArenaMatchManager.INSTANCE.reloadConfig();
        source.sendFeedback(() -> Text.literal((String)"Arena config reloaded."), true);
        return 1;
    }

    private static int testArenaTeleport(ServerCommandSource source, int slot) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError((Text)Text.literal((String)"Only players can test arena teleports."));
            return 0;
        }
        boolean success = ArenaMatchManager.INSTANCE.testTeleportToArena(player, slot);
        if (!success) {
            source.sendError((Text)Text.literal((String)"Arena test teleport failed. Check /matchmake arena show."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)("Arena test teleport " + slot + " succeeded.")), false);
        return 1;
    }

    private static int testArenaBack(ServerCommandSource source) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError((Text)Text.literal((String)"Only players can test return teleports."));
            return 0;
        }
        boolean success = ArenaMatchManager.INSTANCE.testTeleportBack(player);
        if (!success) {
            source.sendError((Text)Text.literal((String)"No stored return position found from last arena match."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)"Return teleport succeeded."), false);
        return 1;
    }

    private static int leadTest(ServerCommandSource source, ServerPlayerEntity target, ChallengeFormat format) {
        ServerPlayerEntity challenger = source.getPlayer();
        if (challenger == null) {
            source.sendError((Text)Text.literal((String)"Only players can run lead selection tests."));
            return 0;
        }
        if (challenger.getUuid().equals(target.getUuid())) {
            source.sendError((Text)Text.literal((String)"Cannot run lead test against yourself."));
            return 0;
        }
        boolean started = ChallengeCommand.startLeadSelectionFlow(challenger, target, CobblemonChallenge.DEFAULT_CHALLENGE_LEVEL, true, format, BattleQueueType.UNRANKED);
        if (!started) {
            source.sendError((Text)Text.literal((String)"Lead selection test failed to start."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)("Lead selection test started for " + format.getTitle() + ".")), false);
        return 1;
    }

    private static boolean isAllowedBattleLevel(int level) {
        return level == 50 || level == 100;
    }
}

