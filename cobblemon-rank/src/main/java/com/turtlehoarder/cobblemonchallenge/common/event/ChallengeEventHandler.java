/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.event;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallenge;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeBattleBuilder;
import com.turtlehoarder.cobblemonchallenge.common.command.ChallengeCommand;
import com.turtlehoarder.cobblemonchallenge.common.gui.LeadPokemonSelectionSession;
import com.turtlehoarder.cobblemonchallenge.common.matchmaking.ArenaMatchManager;
import com.turtlehoarder.cobblemonchallenge.common.matchmaking.MatchmakingManager;
import com.turtlehoarder.cobblemonchallenge.common.matchmaking.RankedBotMatchManager;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankManager;
import com.turtlehoarder.cobblemonchallenge.common.rank.RankedBattleContext;
import com.turtlehoarder.cobblemonchallenge.common.rank.RankedBattleOutcome;
import com.turtlehoarder.cobblemonchallenge.common.rank.RankedBattleResult;
import com.turtlehoarder.cobblemonchallenge.common.rank.bots.BotTeamService;
import com.turtlehoarder.cobblemonchallenge.common.util.ChallengeUtil;
import dev.architectury.event.CompoundEventResult;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import kotlin.Unit;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public class ChallengeEventHandler {
    public static void registerEvents() {
        ChallengeEventHandler.registerPostVictoryEvent();
        ChallengeEventHandler.registerCobblemonSavePrevention();
        ChallengeEventHandler.registerMatchmakingRestrictions();
        PlayerEvent.PLAYER_JOIN.register(CombatRankManager.INSTANCE::onPlayerJoin);
        PlayerEvent.PLAYER_QUIT.register(ChallengeEventHandler::onPlayerLoggedOut);
        TickEvent.SERVER_POST.register(ChallengeEventHandler::onServerTick);
        LifecycleEvent.SERVER_STARTED.register(server -> {
            BotTeamService.INSTANCE.initialize();
            CombatRankManager.INSTANCE.onServerStarted((MinecraftServer)server);
            ArenaMatchManager.INSTANCE.onServerStarted((MinecraftServer)server);
        });
        LifecycleEvent.SERVER_STOPPING.register(server -> {
            CombatRankManager.INSTANCE.onServerStopping();
            MatchmakingManager.INSTANCE.clearAll();
            RankedBotMatchManager.INSTANCE.clearAll();
            ArenaMatchManager.INSTANCE.onServerStopping();
        });
    }

    public static boolean registerPostVictoryEvent() {
        CobblemonEvents.BATTLE_VICTORY.subscribe(Priority.NORMAL, battleVictoryEvent -> {
            UUID battleId = battleVictoryEvent.getBattle().getBattleId();
            if (ChallengeUtil.isBattleChallenge(battleId)) {
                PokemonBattle battle = battleVictoryEvent.getBattle();
                ArrayList<ServerPlayerEntity> participants = new ArrayList<>(battle.getPlayers());
                HashSet<UUID> winnerUuids = new HashSet<UUID>();
                for (BattleActor actor : battleVictoryEvent.getWinners()) {
                    for (UUID winnerUuid : actor.getPlayerUUIDs()) {
                        winnerUuids.add(winnerUuid);
                    }
                }
                ServerPlayerEntity winner = null;
                ServerPlayerEntity loser = null;
                for (ServerPlayerEntity player2 : participants) {
                    if (winnerUuids.contains(player2.getUuid())) {
                        player2.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GREEN) + String.valueOf(Formatting.BOLD) + "VICTORY! " + String.valueOf(Formatting.WHITE) + "You won the battle.")), false);
                        player2.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GREEN) + "Battle Result: WIN")), true);
                        ChallengeEventHandler.sendBattleResultTitle(player2, true);
                        if (winner != null) continue;
                        winner = player2;
                        continue;
                    }
                    player2.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + String.valueOf(Formatting.BOLD) + "DEFEAT! " + String.valueOf(Formatting.WHITE) + "You lost the battle.")), false);
                    player2.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "Battle Result: LOSS")), true);
                    ChallengeEventHandler.sendBattleResultTitle(player2, false);
                    if (loser != null) continue;
                    loser = player2;
                }
                RankedBattleContext battleContext = CombatRankManager.INSTANCE.removeBattleContext(battleId);
                if (battleContext != null && battleContext.isRanked() && battleContext.isBotBattle()) {
                    ServerPlayerEntity player = null;
                    for (ServerPlayerEntity participant : participants) {
                        if (!participant.getUuid().equals(battleContext.challengerId())) continue;
                        player = participant;
                        break;
                    }
                    if (player != null) {
                        boolean playerWon = winnerUuids.contains(player.getUuid());
                        RankedBattleResult rankedResult = CombatRankManager.INSTANCE.applyRankedBotResult(player, playerWon, battleContext);
                        if (rankedResult != null) {
                            ChallengeEventHandler.sendRankedResultMessage(player, playerWon, rankedResult);
                        }
                    }
                } else if (battleContext != null && battleContext.isRanked() && winner != null && loser != null) {
                    RankedBattleOutcome rankedOutcome = CombatRankManager.INSTANCE.applyRankedResult(winner, loser, battleContext);
                    if (rankedOutcome != null) {
                        ChallengeEventHandler.sendRankedResultMessage(winner, true, rankedOutcome.winnerResult());
                        ChallengeEventHandler.sendRankedResultMessage(loser, false, rankedOutcome.loserResult());
                    }
                } else if (battleContext != null && !battleContext.isRanked()) {
                    participants.forEach(player -> player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GRAY) + "Unranked battle completed: no ELO changes.")), false));
                }
                ArenaMatchManager.INSTANCE.onBattleFinished(battleId);
            }
            Iterator<PokemonBattle> challengeBattleIterator = ChallengeBattleBuilder.challengeBattles.iterator();
            while (challengeBattleIterator.hasNext()) {
                PokemonBattle battle = challengeBattleIterator.next();
                if (!battle.getBattleId().equals(battleVictoryEvent.getBattle().getBattleId())) continue;
                challengeBattleIterator.remove();
                CobblemonChallenge.LOGGER.debug(String.format("Removing tracked Challenge battle id: %s", battleVictoryEvent.getBattle().getBattleId()));
            }
            return Unit.INSTANCE;
        });
        return true;
    }

    private static void sendRankedResultMessage(ServerPlayerEntity player, boolean isWinner, RankedBattleResult result) {
        String ladderLabel;
        String string = ladderLabel = result.ladder() == null || result.ladder().isBlank() ? "Ranked" : result.ladder() + " Ranked";
        if (!result.counted()) {
            player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + (isWinner ? "Win" : "Loss") + " | " + ladderLabel + " ELO: 0 (" + result.reason() + ")")), false);
            player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GRAY) + "ELO +0")), true);
            return;
        }
        String sign = result.eloDelta() >= 0 ? "+" : "";
        Formatting resultColor = isWinner ? Formatting.GREEN : Formatting.RED;
        player.sendMessage((Text)Text.literal((String)(String.valueOf(resultColor) + (isWinner ? "Win" : "Loss") + String.valueOf(Formatting.WHITE) + " | " + ladderLabel + " ELO " + sign + result.eloDelta() + " (" + result.oldElo() + " -> " + result.newElo() + ")")), false);
        player.sendMessage((Text)Text.literal((String)(String.valueOf(result.eloDelta() >= 0 ? Formatting.GREEN : Formatting.RED) + "ELO " + sign + result.eloDelta())), true);
        if (result.rankChanged()) {
            player.sendMessage((Text)Text.literal((String)"New Rank: ").formatted(Formatting.AQUA).append(CombatRankManager.INSTANCE.getDisplayRankComponent(result.newRank())), false);
        }
        if (result.rewardedMoney() > 0L) {
            player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + "Rank Reward: +" + result.rewardedMoney() + " CobbleDollars")), false);
        }
        if (result.rewardedItems() > 0) {
            player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + "Item Reward: +" + result.rewardedItems() + " item(s)")), false);
        }
    }

    private static void sendBattleResultTitle(ServerPlayerEntity player, boolean winner) {
        if (player == null || player.getServer() == null) {
            return;
        }
        String playerName = player.getGameProfile().getName();
        String titleText = winner ? "VICTORY" : "DEFEAT";
        String subtitleText = winner ? "You won the battle!" : "You lost the battle!";
        String color = winner ? "green" : "red";
        ChallengeEventHandler.runServerCommand(player.getServer(), "title " + playerName + " times 5 40 10");
        ChallengeEventHandler.runServerCommand(player.getServer(), "title " + playerName + " title {\"text\":\"" + titleText + "\",\"color\":\"" + color + "\",\"bold\":true}");
        ChallengeEventHandler.runServerCommand(player.getServer(), "title " + playerName + " subtitle {\"text\":\"" + subtitleText + "\",\"color\":\"white\"}");
    }

    private static void runServerCommand(MinecraftServer server, String command) {
        if (server == null || command == null || command.isBlank()) {
            return;
        }
        try {
            String normalized = command.startsWith("/") ? command.substring(1) : command;
            server.getCommandManager().getDispatcher().execute(normalized, server.getCommandSource().withLevel(4).withSilent());
        }
        catch (Exception exception) {
            // empty catch block
        }
    }

    private static void registerCobblemonSavePrevention() {
        CobblemonEvents.POKEMON_ENTITY_SAVE_TO_WORLD.subscribe(Priority.HIGHEST, saveEvent -> {
            PokemonEntity pokemonEntity = saveEvent.getPokemonEntity();
            if (ChallengeUtil.isPokemonPartOfChallenge(pokemonEntity)) {
                CobblemonChallenge.LOGGER.debug(String.format(String.format("Cancelling save event for challenge-mon: %s", pokemonEntity.getDisplayName().getString()), new Object[0]));
                saveEvent.cancel();
            }
            return Unit.INSTANCE;
        });
    }

    private static void registerMatchmakingRestrictions() {
        InteractionEvent.RIGHT_CLICK_ITEM.register((player, hand) -> {
            if (!(player instanceof ServerPlayerEntity)) {
                return CompoundEventResult.pass();
            }
            ServerPlayerEntity serverPlayer = (ServerPlayerEntity)player;
            if (!MatchmakingManager.INSTANCE.isQueued(serverPlayer.getUuid())) {
                return CompoundEventResult.pass();
            }
            ItemStack stack = serverPlayer.getStackInHand(hand);
            if (!ChallengeEventHandler.isPotentialCatchItem(stack)) {
                return CompoundEventResult.pass();
            }
            serverPlayer.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "You cannot catch Pokemon while queued in matchmaking. Use /matchmake cancel to leave queue.")), true);
            return CompoundEventResult.interruptFalse(stack);
        });
        InteractionEvent.RIGHT_CLICK_BLOCK.register((player, hand, pos, face) -> {
            if (!(player instanceof ServerPlayerEntity)) {
                return EventResult.pass();
            }
            ServerPlayerEntity serverPlayer = (ServerPlayerEntity)player;
            if (!MatchmakingManager.INSTANCE.isQueued(serverPlayer.getUuid())) {
                return EventResult.pass();
            }
            ItemStack stack = serverPlayer.getStackInHand(hand);
            if (!ChallengeEventHandler.isPotentialCatchItem(stack)) {
                return EventResult.pass();
            }
            serverPlayer.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "You cannot catch Pokemon while queued in matchmaking. Use /matchmake cancel to leave queue.")), true);
            return EventResult.interruptFalse();
        });
        InteractionEvent.INTERACT_ENTITY.register((player, entity, hand) -> {
            if (!(player instanceof ServerPlayerEntity)) {
                return EventResult.pass();
            }
            ServerPlayerEntity serverPlayer = (ServerPlayerEntity)player;
            if (!MatchmakingManager.INSTANCE.isQueued(serverPlayer.getUuid())) {
                return EventResult.pass();
            }
            if (entity instanceof PokemonEntity) {
                ItemStack stack = serverPlayer.getStackInHand(hand);
                if (ChallengeEventHandler.isPotentialCatchItem(stack)) {
                    serverPlayer.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "You cannot catch Pokemon while queued in matchmaking. Use /matchmake cancel to leave queue.")), true);
                } else {
                    serverPlayer.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "You cannot start battles while queued in matchmaking. Use /matchmake cancel to leave queue.")), true);
                }
                return EventResult.interruptFalse();
            }
            ItemStack stack = serverPlayer.getStackInHand(hand);
            if (!ChallengeEventHandler.isPotentialCatchItem(stack)) {
                return EventResult.pass();
            }
            serverPlayer.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "You cannot catch Pokemon while queued in matchmaking. Use /matchmake cancel to leave queue.")), true);
            return EventResult.interruptFalse();
        });
    }

    private static boolean isPotentialCatchItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Identifier itemId = Registries.ITEM.getId(stack.getItem());
        if (itemId == null || !"cobblemon".equals(itemId.getNamespace())) {
            return false;
        }
        String itemPath = itemId.getPath().toLowerCase(Locale.ROOT);
        return itemPath.contains("ball");
    }

    public static void onPlayerLoggedOut(ServerPlayerEntity serverPlayer) {
        MatchmakingManager.INSTANCE.removeFromQueue(serverPlayer.getUuid());
        ArenaMatchManager.INSTANCE.onPlayerQuit(serverPlayer);
        Iterator<PokemonBattle> battleIterator = ChallengeBattleBuilder.challengeBattles.iterator();
        while (battleIterator.hasNext()) {
            PokemonBattle battle = battleIterator.next();
            if (!battle.getPlayers().contains(serverPlayer)) continue;
            CobblemonChallenge.LOGGER.debug(String.format("Found hanging battle! (%s)", battle.getBattleId()));
            RankedBattleContext battleContext = CombatRankManager.INSTANCE.removeBattleContext(battle.getBattleId());
            if (battleContext != null && battleContext.isRanked() && battleContext.isBotBattle()) {
                RankedBattleResult forfeitResult = CombatRankManager.INSTANCE.applyRankedBotResult(serverPlayer, false, battleContext);
                if (forfeitResult != null) {
                    ChallengeEventHandler.sendRankedResultMessage(serverPlayer, false, forfeitResult);
                }
            } else if (battleContext != null && battleContext.isRanked()) {
                RankedBattleOutcome forfeitOutcome;
                ServerPlayerEntity opponent = null;
                for (ServerPlayerEntity participant : battle.getPlayers()) {
                    if (participant.getUuid().equals(serverPlayer.getUuid())) continue;
                    opponent = participant;
                    break;
                }
                if (opponent != null && (forfeitOutcome = CombatRankManager.INSTANCE.applyRankedForfeit(opponent, serverPlayer, battleContext)) != null) {
                    ChallengeEventHandler.sendRankedResultMessage(opponent, true, forfeitOutcome.winnerResult());
                    opponent.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + "Opponent disconnected. Ranked forfeit counted as a win.")), false);
                }
            }
            battleIterator.remove();
            ArenaMatchManager.INSTANCE.onBattleFinished(battle.getBattleId());
        }
    }

    public static void onServerTick(MinecraftServer server) {
        ArenaMatchManager.INSTANCE.enforceLocks(server);
        int tickCount = server.getTicks();
        if (tickCount % 20 == 0) {
            long nowTime = System.currentTimeMillis();
            Iterator<Map.Entry<String, ChallengeCommand.ChallengeRequest>> requestIterator = ChallengeCommand.CHALLENGE_REQUESTS.entrySet().iterator();
            while (requestIterator.hasNext()) {
                Map.Entry<String, ChallengeCommand.ChallengeRequest> requestMap = requestIterator.next();
                ChallengeCommand.ChallengeRequest request = requestMap.getValue();
                if (request.createdTime() + (long)CobblemonChallenge.REQUEST_EXPIRATION_MILLIS >= nowTime) continue;
                if (ChallengeUtil.isPlayerOnline(request.challengedPlayer())) {
                    request.challengedPlayer().sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + String.format("Challenge from %s has expired", request.challengerPlayer().getDisplayName().getString()))), false);
                }
                if (ChallengeUtil.isPlayerOnline(request.challengerPlayer())) {
                    request.challengerPlayer().sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + String.format("Challenge to %s has expired", request.challengedPlayer().getDisplayName().getString()))), false);
                }
                requestIterator.remove();
            }
            Iterator<Map.Entry<UUID, ChallengeCommand.LeadPokemonSelection>> selectionIterator = ChallengeCommand.ACTIVE_SELECTIONS.entrySet().iterator();
            while (selectionIterator.hasNext()) {
                LeadPokemonSelectionSession selectionSession = selectionIterator.next().getValue().selectionWrapper();
                selectionSession.doTick();
                if (selectionSession.hasTimedOut() || selectionSession.creationTime + (long)LeadPokemonSelectionSession.LEAD_TIMEOUT_MILLIS >= nowTime) continue;
                selectionSession.timeoutRequest();
            }
            Iterator<LeadPokemonSelectionSession> cancelSessions = LeadPokemonSelectionSession.SESSIONS_TO_CANCEL.iterator();
            while (cancelSessions.hasNext()) {
                LeadPokemonSelectionSession session = cancelSessions.next();
                ChallengeCommand.ACTIVE_SELECTIONS.remove(session.getUuid());
                cancelSessions.remove();
            }
            RankedBotMatchManager.INSTANCE.tickSelections();
            MatchmakingManager.INSTANCE.tick(server, nowTime);
            ArenaMatchManager.INSTANCE.tickSecond(server);
        }
    }
}
