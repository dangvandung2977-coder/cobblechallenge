/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.command;

import com.cobblemon.mod.common.Cobblemon;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallenge;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeFormat;
import com.turtlehoarder.cobblemonchallenge.common.gui.BattleModeMenuProvider;
import com.turtlehoarder.cobblemonchallenge.common.gui.LeadPokemonSelectionSession;
import com.turtlehoarder.cobblemonchallenge.common.matchmaking.ArenaMatchManager;
import com.turtlehoarder.cobblemonchallenge.common.matchmaking.MatchmakingManager;
import com.turtlehoarder.cobblemonchallenge.common.rank.BattleQueueType;
import com.turtlehoarder.cobblemonchallenge.common.util.ChallengeUtil;
import java.util.HashMap;
import java.util.UUID;
import net.minecraft.command.EntitySelector;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class ChallengeCommand {
    private static final float MAX_DISTANCE = CobblemonChallenge.MAX_CHALLENGE_DISTANCE;
    private static final boolean USE_DISTANCE_RESTRICTION = CobblemonChallenge.CHALLENGE_DISTANCE_RESTRICTION;
    private static final int DEFAULT_LEVEL = CobblemonChallenge.DEFAULT_CHALLENGE_LEVEL;
    private static final int CHALLENGE_COOLDOWN = CobblemonChallenge.CHALLENGE_COOLDOWN_MILLIS;
    public static HashMap<String, ChallengeRequest> CHALLENGE_REQUESTS = new HashMap();
    public static final HashMap<UUID, LeadPokemonSelection> ACTIVE_SELECTIONS = new HashMap();
    private static final HashMap<UUID, Long> LAST_SENT_CHALLENGE = new HashMap();

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        ChallengeCommand.registerChallengeFormatCommand(dispatcher, "challenge", ChallengeFormat.STANDARD_6V6);
        ChallengeCommand.registerChallengeFormatCommand(dispatcher, "challenge1v1", ChallengeFormat.STANDARD_1V1);
        ChallengeCommand.registerChallengeFormatCommand(dispatcher, "challenge2v2", ChallengeFormat.STANDARD_2V2);
        ChallengeCommand.registerChallengeFormatCommand(dispatcher, "challenge3v3", ChallengeFormat.STANDARD_3V3);
        ChallengeCommand.registerChallengeFormatCommand(dispatcher, "challenge4v4", ChallengeFormat.STANDARD_4V4);
        ChallengeCommand.registerChallengeFormatCommand(dispatcher, "challenge5v5", ChallengeFormat.STANDARD_5V5);
        ChallengeCommand.registerChallengeFormatCommand(dispatcher, "challenge6v6", ChallengeFormat.STANDARD_6V6);
        ChallengeCommand.registerChallengeFormatCommand(dispatcher, "challengedouble", ChallengeFormat.STANDARD_DOUBLES_6V6);
        ChallengeCommand.registerChallengeFormatCommand(dispatcher, "challengedouble2v2", ChallengeFormat.STANDARD_DOUBLES_2v2);
        ChallengeCommand.registerChallengeFormatCommand(dispatcher, "challengedouble3v3", ChallengeFormat.STANDARD_DOUBLES_3v3);
        ChallengeCommand.registerChallengeFormatCommand(dispatcher, "challengedouble4v4", ChallengeFormat.STANDARD_DOUBLES_4v4);
        ChallengeCommand.registerChallengeFormatCommand(dispatcher, "challengedouble5v5", ChallengeFormat.STANDARD_DOUBLES_5V5);
        ChallengeCommand.registerChallengeFormatCommand(dispatcher, "challengedouble6v6", ChallengeFormat.STANDARD_DOUBLES_6V6);
        ChallengeCommand.registerQueueGuiCommands(dispatcher);
        ChallengeCommand.registerAcceptDenyCommands(dispatcher);
    }

    private static void registerQueueGuiCommands(CommandDispatcher<ServerCommandSource> dispatcher) {
        LiteralArgumentBuilder queueBuilder = (LiteralArgumentBuilder)CommandManager.literal((String)"challengequeue").then(CommandManager.argument((String)"player", (ArgumentType)EntityArgumentType.player()).executes(c -> ChallengeCommand.openModeSelectionMenu((CommandContext<ServerCommandSource>)c, DEFAULT_LEVEL, true)));
        LiteralArgumentBuilder queueBuilderNoPreview = (LiteralArgumentBuilder)CommandManager.literal((String)"challengequeue").then(CommandManager.argument((String)"player", (ArgumentType)EntityArgumentType.player()).then(CommandManager.literal((String)"nopreview").executes(c -> ChallengeCommand.openModeSelectionMenu((CommandContext<ServerCommandSource>)c, DEFAULT_LEVEL, false))));
        LiteralArgumentBuilder queueBuilderWithLevel = (LiteralArgumentBuilder)CommandManager.literal((String)"challengequeue").then(CommandManager.argument((String)"player", (ArgumentType)EntityArgumentType.player()).then(CommandManager.literal((String)"level").then(CommandManager.argument((String)"setLevelTo", (ArgumentType)IntegerArgumentType.integer((int)1, (int)100)).executes(c -> ChallengeCommand.openModeSelectionMenu((CommandContext<ServerCommandSource>)c, IntegerArgumentType.getInteger((CommandContext)c, (String)"setLevelTo"), true)))));
        LiteralArgumentBuilder queueBuilderWithLevelNoPreview = (LiteralArgumentBuilder)CommandManager.literal((String)"challengequeue").then(CommandManager.argument((String)"player", (ArgumentType)EntityArgumentType.player()).then(CommandManager.literal((String)"level").then(CommandManager.argument((String)"setLevelTo", (ArgumentType)IntegerArgumentType.integer((int)1, (int)100)).then(CommandManager.literal((String)"nopreview").executes(c -> ChallengeCommand.openModeSelectionMenu((CommandContext<ServerCommandSource>)c, IntegerArgumentType.getInteger((CommandContext)c, (String)"setLevelTo"), false))))));
        dispatcher.register(queueBuilder);
        dispatcher.register(queueBuilderNoPreview);
        dispatcher.register(queueBuilderWithLevel);
        dispatcher.register(queueBuilderWithLevelNoPreview);
        dispatcher.register((LiteralArgumentBuilder)CommandManager.literal((String)"challengemode").then(CommandManager.argument((String)"player", (ArgumentType)EntityArgumentType.player()).executes(c -> ChallengeCommand.openModeSelectionMenu((CommandContext<ServerCommandSource>)c, DEFAULT_LEVEL, true))));
    }

    private static int openModeSelectionMenu(CommandContext<ServerCommandSource> context, int level, boolean preview) {
        try {
            ServerPlayerEntity challenger = ((ServerCommandSource)context.getSource()).getPlayer();
            ServerPlayerEntity challenged = ((EntitySelector)context.getArgument("player", EntitySelector.class)).getPlayer((ServerCommandSource)context.getSource());
            if (challenger.getUuid().equals(challenged.getUuid())) {
                ((ServerCommandSource)context.getSource()).sendError((Text)Text.literal((String)"You cannot challenge yourself."));
                return 0;
            }
            challenger.openHandledScreen((NamedScreenHandlerFactory)new BattleModeMenuProvider(challenger, challenged, level, preview));
            challenger.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + "Battle mode menu opened: Left click = Unranked, Right click = Ranked")), false);
            return 1;
        }
        catch (Exception exception) {
            ((ServerCommandSource)context.getSource()).sendError((Text)Text.literal((String)("Unable to open challenge queue menu: " + exception.getMessage())));
            return 0;
        }
    }

    private static void registerAcceptDenyCommands(CommandDispatcher<ServerCommandSource> dispatcher) {
        LiteralArgumentBuilder commandBuilderAcceptChallenge = (LiteralArgumentBuilder)CommandManager.literal((String)"acceptchallenge").then(CommandManager.argument((String)"id", (ArgumentType)StringArgumentType.string()).executes(c -> ChallengeCommand.acceptChallenge((CommandContext<ServerCommandSource>)c, StringArgumentType.getString((CommandContext)c, (String)"id"))));
        LiteralArgumentBuilder commandBuilderRejectChallenge = (LiteralArgumentBuilder)CommandManager.literal((String)"rejectchallenge").then(CommandManager.argument((String)"id", (ArgumentType)StringArgumentType.string()).executes(c -> ChallengeCommand.rejectChallenge((CommandContext<ServerCommandSource>)c, StringArgumentType.getString((CommandContext)c, (String)"id"))));
        dispatcher.register(commandBuilderAcceptChallenge);
        dispatcher.register(commandBuilderRejectChallenge);
    }

    private static void registerChallengeFormatCommand(CommandDispatcher<ServerCommandSource> dispatcher, String baseCommand, ChallengeFormat resultingFormat) {
        LiteralArgumentBuilder baseCommandBuilder = (LiteralArgumentBuilder)CommandManager.literal((String)baseCommand).then(CommandManager.argument((String)"player", (ArgumentType)EntityArgumentType.player()).executes(c -> ChallengeCommand.challengePlayer((CommandContext<ServerCommandSource>)c, DEFAULT_LEVEL, true, resultingFormat)));
        LiteralArgumentBuilder baseCommandBuilderNoPreview = (LiteralArgumentBuilder)CommandManager.literal((String)baseCommand).then(CommandManager.argument((String)"player", (ArgumentType)EntityArgumentType.player()).then(CommandManager.literal((String)"nopreview").executes(c -> ChallengeCommand.challengePlayer((CommandContext<ServerCommandSource>)c, DEFAULT_LEVEL, false, resultingFormat))));
        LiteralArgumentBuilder commandBuilderWithLevelOption = (LiteralArgumentBuilder)CommandManager.literal((String)baseCommand).then(CommandManager.argument((String)"player", (ArgumentType)EntityArgumentType.player()).then(CommandManager.literal((String)"level").then(CommandManager.argument((String)"setLevelTo", (ArgumentType)IntegerArgumentType.integer((int)1, (int)100)).executes(c -> ChallengeCommand.challengePlayer((CommandContext<ServerCommandSource>)c, IntegerArgumentType.getInteger((CommandContext)c, (String)"setLevelTo"), true, resultingFormat)))));
        LiteralArgumentBuilder commandBuilderWithLevelOptionNoPreview = (LiteralArgumentBuilder)CommandManager.literal((String)baseCommand).then(CommandManager.argument((String)"player", (ArgumentType)EntityArgumentType.player()).then(CommandManager.literal((String)"level").then(CommandManager.argument((String)"setLevelTo", (ArgumentType)IntegerArgumentType.integer((int)1, (int)100)).then(CommandManager.literal((String)"nopreview").executes(c -> ChallengeCommand.challengePlayer((CommandContext<ServerCommandSource>)c, IntegerArgumentType.getInteger((CommandContext)c, (String)"setLevelTo"), false, resultingFormat))))));
        LiteralArgumentBuilder commandBuilderWithLevelOptionNoPreviewBefore = (LiteralArgumentBuilder)CommandManager.literal((String)baseCommand).then(CommandManager.argument((String)"player", (ArgumentType)EntityArgumentType.player()).then(CommandManager.literal((String)"nopreview").then(CommandManager.literal((String)"level").then(CommandManager.argument((String)"setLevelTo", (ArgumentType)IntegerArgumentType.integer((int)1, (int)100)).executes(c -> ChallengeCommand.challengePlayer((CommandContext<ServerCommandSource>)c, IntegerArgumentType.getInteger((CommandContext)c, (String)"setLevelTo"), false, resultingFormat))))));
        dispatcher.register(commandBuilderWithLevelOption);
        dispatcher.register(commandBuilderWithLevelOptionNoPreview);
        dispatcher.register(baseCommandBuilderNoPreview);
        dispatcher.register(commandBuilderWithLevelOptionNoPreviewBefore);
        dispatcher.register(baseCommandBuilder);
    }

    public static int challengePlayer(CommandContext<ServerCommandSource> context, int level, boolean preview, ChallengeFormat format) {
        try {
            ServerPlayerEntity challengerPlayer = ((ServerCommandSource)context.getSource()).getPlayer();
            ServerPlayerEntity challengedPlayer = ((EntitySelector)context.getArgument("player", EntitySelector.class)).getPlayer((ServerCommandSource)context.getSource());
            return ChallengeCommand.sendChallenge((ServerCommandSource)context.getSource(), challengerPlayer, challengedPlayer, level, preview, format, BattleQueueType.UNRANKED);
        }
        catch (Exception e) {
            ((ServerCommandSource)context.getSource()).sendError((Text)Text.literal((String)("An unexpected error has occurred: " + e.getMessage())));
            e.printStackTrace();
            return 0;
        }
    }

    public static int sendChallengeFromMenu(ServerPlayerEntity challenger, ServerPlayerEntity challenged, int level, boolean preview, ChallengeFormat format, BattleQueueType queueType) {
        return ChallengeCommand.sendChallenge(null, challenger, challenged, level, preview, format, queueType);
    }

    public static boolean startQueuedMatch(ServerPlayerEntity playerOne, ServerPlayerEntity playerTwo, int level, boolean preview, ChallengeFormat format, BattleQueueType queueType) {
        try {
            if (playerOne == null || playerTwo == null) {
                return false;
            }
            MatchmakingManager.INSTANCE.removeFromQueue(playerOne.getUuid());
            MatchmakingManager.INSTANCE.removeFromQueue(playerTwo.getUuid());
            if (playerOne.getUuid().equals(playerTwo.getUuid())) {
                playerOne.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "You cannot challenge yourself.")), false);
                return false;
            }
            if (ChallengeUtil.isPlayerInAnyBattle(playerOne) || ChallengeUtil.isPlayerInAnyBattle(playerTwo)) {
                return false;
            }
            if (Cobblemon.INSTANCE.getStorage().getParty(playerOne).occupied() < format.getTotalPokemonSelected()) {
                playerOne.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "Queue match canceled: not enough pokemon for selected format.")), false);
                return false;
            }
            if (Cobblemon.INSTANCE.getStorage().getParty(playerTwo).occupied() < format.getTotalPokemonSelected()) {
                playerTwo.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "Queue match canceled: not enough pokemon for selected format.")), false);
                return false;
            }
            ChallengeRequest queueMatchRequest = ChallengeUtil.createChallengeRequest(playerOne, playerTwo, level, preview, format, queueType);
            String queueName = queueType.isRanked() ? "Ranked" : "Unranked";
            playerOne.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + String.valueOf(Formatting.BOLD) + ">> MATCH FOUND << ")).append((Text)Text.literal((String)(String.valueOf(Formatting.WHITE) + "Opponent: " + String.valueOf(Formatting.AQUA) + playerTwo.getGameProfile().getName()))).append((Text)Text.literal((String)(String.valueOf(Formatting.GRAY) + " | " + format.getTitle() + " | " + queueName))), false);
            playerOne.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + "Match found versus " + playerTwo.getGameProfile().getName() + " (" + format.getTitle() + ", " + queueName + ")")));
            playerTwo.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + String.valueOf(Formatting.BOLD) + ">> MATCH FOUND << ")).append((Text)Text.literal((String)(String.valueOf(Formatting.WHITE) + "Opponent: " + String.valueOf(Formatting.AQUA) + playerOne.getGameProfile().getName()))).append((Text)Text.literal((String)(String.valueOf(Formatting.GRAY) + " | " + format.getTitle() + " | " + queueName))), false);
            playerTwo.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + "Match found versus " + playerOne.getGameProfile().getName() + " (" + format.getTitle() + ", " + queueName + ")")));
            if (playerOne.getServer() != null) {
                playerOne.getServer().getPlayerManager().broadcast((Text)Text.literal((String)(String.valueOf(Formatting.DARK_AQUA) + "[Matchmaking] " + String.valueOf(Formatting.WHITE) + playerOne.getGameProfile().getName() + String.valueOf(Formatting.GRAY) + " vs " + String.valueOf(Formatting.WHITE) + playerTwo.getGameProfile().getName() + String.valueOf(Formatting.GRAY) + " | " + format.getTitle() + " | " + queueName)), false);
            }
            return ArenaMatchManager.INSTANCE.scheduleQueuedMatch(queueMatchRequest);
        }
        catch (Exception exception) {
            exception.printStackTrace();
            return false;
        }
    }

    public static boolean startLeadSelectionFlow(ServerPlayerEntity challenger, ServerPlayerEntity challenged, int level, boolean preview, ChallengeFormat format, BattleQueueType queueType) {
        if (challenger == null || challenged == null || format == null || challenger.getUuid().equals(challenged.getUuid())) {
            return false;
        }
        ChallengeRequest request = ChallengeUtil.createChallengeRequest(challenger, challenged, level, preview, format, queueType);
        ChallengeCommand.beginChallengeRequest(request);
        return true;
    }

    private static boolean shouldRequireLocalDistance() {
        return USE_DISTANCE_RESTRICTION && !ArenaMatchManager.INSTANCE.isArenaReady();
    }

    private static int sendChallenge(ServerCommandSource source, ServerPlayerEntity challengerPlayer, ServerPlayerEntity challengedPlayer, int level, boolean preview, ChallengeFormat format, BattleQueueType queueType) {
        ChallengeRequest request2;
        if (challengerPlayer.getUuid().equals(challengedPlayer.getUuid())) {
            ChallengeCommand.sendFailure(source, challengerPlayer, "You cannot challenge yourself.");
            return 0;
        }
        if (MatchmakingManager.INSTANCE.isQueued(challengerPlayer.getUuid())) {
            ChallengeCommand.sendFailure(source, challengerPlayer, "You are currently in matchmaking queue. Use /matchmake cancel first.");
            return 0;
        }
        if (MatchmakingManager.INSTANCE.isQueued(challengedPlayer.getUuid())) {
            ChallengeCommand.sendFailure(source, challengerPlayer, challengedPlayer.getGameProfile().getName() + " is currently in matchmaking queue.");
            return 0;
        }
        if (LAST_SENT_CHALLENGE.containsKey(challengerPlayer.getUuid()) && System.currentTimeMillis() - LAST_SENT_CHALLENGE.get(challengerPlayer.getUuid()) < (long)CHALLENGE_COOLDOWN) {
            ChallengeCommand.sendFailure(source, challengerPlayer, String.format("You must wait at least %d second(s) before sending another challenge", (int)Math.ceil((float)CHALLENGE_COOLDOWN / 1000.0f)));
            return 0;
        }
        for (ChallengeRequest pendingRequest : CHALLENGE_REQUESTS.values()) {
            if (!pendingRequest.challengerPlayer.getUuid().equals(challengerPlayer.getUuid())) continue;
            ChallengeCommand.sendFailure(source, challengerPlayer, String.format("You already have a pending challenge to %s", pendingRequest.challengedPlayer.getDisplayName().getString()));
            return 0;
        }
        if (ChallengeUtil.isPlayerInAnyBattle(challengerPlayer)) {
            ChallengeCommand.sendFailure(source, challengerPlayer, "Cannot send challenge while in-battle");
            return 0;
        }
        if (Cobblemon.INSTANCE.getStorage().getParty(challengerPlayer).occupied() < format.getTotalPokemonSelected()) {
            ChallengeCommand.sendFailure(source, challengerPlayer, "You don't have enough pokemon for this format!");
            return 0;
        }
        if (Cobblemon.INSTANCE.getStorage().getParty(challengerPlayer).occupied() == 0) {
            ChallengeCommand.sendFailure(source, challengerPlayer, "Cannot send challenge while you have no pokemon!");
            return 0;
        }
        float distance = challengedPlayer.distanceTo((Entity)challengerPlayer);
        if (ChallengeCommand.shouldRequireLocalDistance() && (distance > MAX_DISTANCE || challengedPlayer.getWorld() != challengerPlayer.getWorld())) {
            ChallengeCommand.sendFailure(source, challengerPlayer, String.format("Target must be less than %d blocks away to initiate a challenge", (int)MAX_DISTANCE));
            return 0;
        }
        request2 = ChallengeUtil.createChallengeRequest(challengerPlayer, challengedPlayer, level, preview, format, queueType);
        CHALLENGE_REQUESTS.put(request2.id, request2);
        Object options = "";
        if (!request2.preview()) {
            options = String.valueOf(Formatting.GOLD) + " [NoTeamPreview]";
        }
        String queueTag = request2.queueType().isRanked() ? String.valueOf(Formatting.LIGHT_PURPLE) + " [Ranked]" : String.valueOf(Formatting.GRAY) + " [Unranked]";
        MutableText notificationComponent = Text.literal((String)(String.valueOf(Formatting.YELLOW) + String.format("You have been challenged to a " + String.valueOf(Formatting.BOLD) + "level %d %s Pokemon battle" + String.valueOf(Formatting.RESET) + String.valueOf(Formatting.YELLOW) + " by %s!" + (String)options + queueTag, level, request2.format.getTitle(), challengerPlayer.getDisplayName().getString())));
        MutableText interactiveComponent = Text.literal((String)"Click to accept or deny: ");
        interactiveComponent.append((Text)Text.literal((String)(String.valueOf(Formatting.GREEN) + "Battle!")).setStyle(Style.EMPTY.withBold(Boolean.valueOf(true)).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, String.format("/acceptchallenge %s", request2.id)))));
        interactiveComponent.append((Text)Text.literal((String)" or "));
        interactiveComponent.append((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "Reject")).setStyle(Style.EMPTY.withBold(Boolean.valueOf(true)).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, String.format("/rejectchallenge %s", request2.id)))));
        challengedPlayer.sendMessage((Text)notificationComponent, false);
        challengedPlayer.sendMessage((Text)interactiveComponent, false);
        challengerPlayer.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + String.format("Challenge has been sent to %s (%s)", challengedPlayer.getDisplayName().getString(), queueType.getDisplayName()))), false);
        LAST_SENT_CHALLENGE.put(challengerPlayer.getUuid(), System.currentTimeMillis());
        return 1;
    }

    private static void sendFailure(ServerCommandSource source, ServerPlayerEntity challengerPlayer, String message) {
        if (source != null) {
            source.sendError((Text)Text.literal((String)message));
        } else {
            challengerPlayer.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + message)), false);
        }
    }

    public static int rejectChallenge(CommandContext<ServerCommandSource> c, String challengeId) {
        try {
            ChallengeRequest request = CHALLENGE_REQUESTS.get(challengeId);
            if (request == null) {
                ((ServerCommandSource)c.getSource()).sendError((Text)Text.literal((String)"Challenge request is not valid"));
                return 0;
            }
            CHALLENGE_REQUESTS.remove(request.id);
            request.challengedPlayer.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "Challenge has been rejected")), false);
            if (ChallengeUtil.isPlayerOnline(request.challengerPlayer)) {
                request.challengerPlayer.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + String.format("%s has rejected your challenge.", request.challengedPlayer.getDisplayName().getString()))), false);
            }
            return 1;
        }
        catch (Exception e) {
            ((ServerCommandSource)c.getSource()).sendError((Text)Text.literal((String)("An unexpected error has occurred: " + e.getMessage())));
            e.printStackTrace();
            return 0;
        }
    }

    public static int acceptChallenge(CommandContext<ServerCommandSource> c, String challengeId) {
        try {
            ChallengeRequest request = CHALLENGE_REQUESTS.get(challengeId);
            if (request == null) {
                ((ServerCommandSource)c.getSource()).sendError((Text)Text.literal((String)"Challenge request is not valid"));
                return 0;
            }
            if (MatchmakingManager.INSTANCE.isQueued(request.challengedPlayer.getUuid())) {
                ((ServerCommandSource)c.getSource()).sendError((Text)Text.literal((String)"Cannot accept challenge while in matchmaking queue. Use /matchmake cancel first."));
                return 0;
            }
            if (MatchmakingManager.INSTANCE.isQueued(request.challengerPlayer.getUuid())) {
                ((ServerCommandSource)c.getSource()).sendError((Text)Text.literal((String)"Cannot accept challenge: challenger is currently in matchmaking queue."));
                return 0;
            }
            if (ChallengeUtil.isPlayerInAnyBattle(request.challengedPlayer)) {
                ((ServerCommandSource)c.getSource()).sendError((Text)Text.literal((String)"Cannot accept challenge: you are already in a battle"));
                return 0;
            }
            if (ChallengeUtil.isPlayerInAnyBattle(request.challengerPlayer)) {
                ((ServerCommandSource)c.getSource()).sendError((Text)Text.literal((String)String.format("Cannot accept challenge: %s is already in a battle", request.challengerPlayer.getDisplayName().getString())));
                return 0;
            }
            if (Cobblemon.INSTANCE.getStorage().getParty(request.challengedPlayer).occupied() == 0) {
                ((ServerCommandSource)c.getSource()).sendError((Text)Text.literal((String)"Cannot accept challenge: You have no pokemon!"));
                return 0;
            }
            if (Cobblemon.INSTANCE.getStorage().getParty(request.challengerPlayer).occupied() == 0) {
                ((ServerCommandSource)c.getSource()).sendError((Text)Text.literal((String)String.format("Cannot accept challenge: %s has no pokemon... somehow!", request.challengerPlayer.getDisplayName().getString())));
                return 0;
            }
            if (Cobblemon.INSTANCE.getStorage().getParty(request.challengedPlayer).occupied() < request.format.getTotalPokemonSelected()) {
                ((ServerCommandSource)c.getSource()).sendError((Text)Text.literal((String)"Cannot accept challenge: You don't have enough pokemon for this format!"));
                return 0;
            }
            float distance = request.challengerPlayer.distanceTo((Entity)request.challengedPlayer);
            if (ChallengeCommand.shouldRequireLocalDistance() && (distance > MAX_DISTANCE || request.challengerPlayer.getWorld() != request.challengedPlayer.getWorld())) {
                ((ServerCommandSource)c.getSource()).sendError((Text)Text.literal((String)String.format("Target must be less than %d blocks away to accept a challenge", (int)MAX_DISTANCE)));
                return 0;
            }
            ChallengeRequest challengeRequestRemoved = CHALLENGE_REQUESTS.remove(challengeId);
            ServerPlayerEntity challengerPlayer = request.challengerPlayer;
            if (!ChallengeUtil.isPlayerOnline(challengerPlayer)) {
                ((ServerCommandSource)c.getSource()).sendError((Text)Text.literal((String)String.format("%s is no longer online", challengerPlayer.getDisplayName().getString())));
                return 0;
            }
            request.challengedPlayer.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + "Challenge accepted. Preparing battle...")), false);
            challengerPlayer.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + request.challengedPlayer.getDisplayName().getString() + " accepted your challenge.")), false);
            if (!ArenaMatchManager.INSTANCE.scheduleQueuedMatch(challengeRequestRemoved)) {
                CHALLENGE_REQUESTS.put(challengeRequestRemoved.id(), challengeRequestRemoved);
                ((ServerCommandSource)c.getSource()).sendError((Text)Text.literal((String)"Could not prepare the battle right now. Please try accepting again."));
                challengerPlayer.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "Challenge setup failed before battle start.")), false);
                return 0;
            }
            return 1;
        }
        catch (Exception exc) {
            ((ServerCommandSource)c.getSource()).sendError((Text)Text.literal((String)("Unexpected exception when accepting challenge: " + exc.getMessage())));
            exc.printStackTrace();
            return 1;
        }
    }

    private static void setupLeadPokemonFlow(ChallengeRequest request) {
        UUID selectionId = UUID.randomUUID();
        long creationTime = System.currentTimeMillis();
        LeadPokemonSelectionSession selectionWrapper = new LeadPokemonSelectionSession(selectionId, creationTime, request);
        ACTIVE_SELECTIONS.put(selectionId, new LeadPokemonSelection(selectionWrapper, creationTime));
        selectionWrapper.openPlayerMenus();
    }

    public static void beginChallengeRequest(ChallengeRequest request) {
        if (request == null) {
            return;
        }
        ChallengeCommand.setupLeadPokemonFlow(request);
    }

    public record ChallengeRequest(String id, ServerPlayerEntity challengerPlayer, ServerPlayerEntity challengedPlayer, int level, boolean preview, long createdTime, ChallengeFormat format, BattleQueueType queueType) {
    }

    public record LeadPokemonSelection(LeadPokemonSelectionSession selectionWrapper, long createdTime) {
    }
}
