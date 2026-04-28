/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.battle;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.CobblemonNetwork;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.net.NetworkPacket;
import com.cobblemon.mod.common.api.storage.party.NPCPartyStore;
import com.cobblemon.mod.common.api.storage.party.PartyStore;
import com.cobblemon.mod.common.api.storage.party.PlayerPartyStore;
import com.cobblemon.mod.common.battles.BattleBuilder;
import com.cobblemon.mod.common.battles.BattleFormat;
import com.cobblemon.mod.common.entity.npc.NPCEntity;
import com.cobblemon.mod.common.net.messages.client.storage.party.InitializePartyPacket;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeBuilderException;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeFormat;
import com.turtlehoarder.cobblemonchallenge.common.battle.FakePartyAccessor;
import com.turtlehoarder.cobblemonchallenge.common.command.ChallengeCommand;
import com.turtlehoarder.cobblemonchallenge.common.matchmaking.ArenaMatchManager;
import com.turtlehoarder.cobblemonchallenge.common.matchmaking.RankedBotMatchManager;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankManager;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.Vector;
import java.util.concurrent.atomic.AtomicBoolean;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.server.network.ServerPlayerEntity;

public class ChallengeBattleBuilder {
    public static Vector<PokemonBattle> challengeBattles = new Vector();

    public void lvlxpvp(ServerPlayerEntity player1, ServerPlayerEntity player2, int level, List<Integer> player1Selection, List<Integer> player2Selection, ChallengeFormat format, ChallengeCommand.ChallengeRequest challengeRequest) throws ChallengeBuilderException {
        try {
            PlayerPartyStore p1Party = Cobblemon.INSTANCE.getStorage().getParty(player1);
            PlayerPartyStore p2Party = Cobblemon.INSTANCE.getStorage().getParty(player2);
            Set<String> rules = Set.of("Obtainable", "+Past", "+Unobtainable");
            BattleFormat bf = new BattleFormat("cobblemon", format.getBattleType(), rules, 9, level);
            FakePartyAccessor accessor = new FakePartyAccessor(player1Selection, player2Selection, player1, player2, format);
            AtomicBoolean started = new AtomicBoolean(false);
            BattleBuilder.INSTANCE.pvp1v1(player1, player2, null, null, bf, true, true, (Function1)accessor).ifSuccessful(battle -> {
                started.set(true);
                challengeBattles.add((PokemonBattle)battle);
                CombatRankManager.INSTANCE.registerBattleContext(battle.getBattleId(), challengeRequest);
                ArenaMatchManager.INSTANCE.onBattleStarted(battle.getBattleId(), challengeRequest);
                return Unit.INSTANCE;
            });
            if (!started.get()) {
                throw new ChallengeBuilderException();
            }
        }
        catch (Exception exc) {
            exc.printStackTrace();
            throw new ChallengeBuilderException();
        }
    }

    public void lvlxpvbot(ServerPlayerEntity player, NPCEntity botEntity, NPCPartyStore botParty, int level, List<Integer> playerSelection, ChallengeFormat format, RankedBotMatchManager.BotChallengeRequest botRequest) throws ChallengeBuilderException {
        try {
            if (player == null || botEntity == null || botParty == null || botRequest == null) {
                throw new ChallengeBuilderException();
            }
            PartyStore playerBattleParty = this.createSelectedPartyStore(player, playerSelection, format);
            botEntity.setParty(botParty);
            Set<String> rules = Set.of("Obtainable", "+Past", "+Unobtainable");
            BattleFormat bf = new BattleFormat("cobblemon", format.getBattleType(), rules, 9, level);
            AtomicBoolean started = new AtomicBoolean(false);
            BattleBuilder.INSTANCE.pvn(player, botEntity, null, bf, true, true, playerBattleParty).ifSuccessful(battle -> {
                started.set(true);
                challengeBattles.add((PokemonBattle)battle);
                CombatRankManager.INSTANCE.registerBotBattleContext(battle.getBattleId(), player.getUuid(), botRequest.queueType(), botRequest.format().name(), botRequest.botRank(), botRequest.virtualOpponentElo(), botRequest.botName(), botRequest.winMultiplier(), botRequest.lossMultiplier());
                ArenaMatchManager.INSTANCE.onBotBattleStarted(battle.getBattleId(), botRequest);
                RankedBotMatchManager.INSTANCE.onBattleStarted(battle.getBattleId(), botRequest);
                return Unit.INSTANCE;
            });
            if (!started.get()) {
                throw new ChallengeBuilderException();
            }
        }
        catch (Exception exc) {
            exc.printStackTrace();
            throw new ChallengeBuilderException();
        }
    }

    private PartyStore createSelectedPartyStore(ServerPlayerEntity player, List<Integer> selectedSlots, ChallengeFormat format) {
        PlayerPartyStore originalPartyStore = Cobblemon.INSTANCE.getStorage().getParty(player);
        UUID challengeBattleStoreUUID = UUID.randomUUID();
        PartyStore challengeBattleStore = new PartyStore(challengeBattleStoreUUID);
        CobblemonNetwork.INSTANCE.sendPacketToPlayer(player, (NetworkPacket)new InitializePartyPacket(false, challengeBattleStoreUUID, format.getTotalPokemonSlots()));
        challengeBattleStore.setObserverUUIDs(List.of(player.getUuid()));
        DynamicRegistryManager.Immutable registryAccess = player.getServer().getRegistryManager();
        java.util.Set<Integer> remainingSlots = new java.util.LinkedHashSet<Integer>();
        for (int slot = 0; slot < originalPartyStore.size(); ++slot) {
            remainingSlots.add(slot);
        }
        List<Integer> safeSelection = selectedSlots == null ? List.of() : selectedSlots;
        for (int slotSelected : safeSelection) {
            if (slotSelected < 0 || slotSelected >= originalPartyStore.size() || originalPartyStore.get(slotSelected) == null) {
                continue;
            }
            challengeBattleStore.add(originalPartyStore.get(slotSelected).clone(true, (DynamicRegistryManager)registryAccess));
            remainingSlots.remove(slotSelected);
        }
        if (format.getTotalPokemonSlots() > format.getTotalPokemonSelected()) {
            for (int remainingSlot : remainingSlots) {
                if (originalPartyStore.get(remainingSlot) == null) {
                    continue;
                }
                challengeBattleStore.add(originalPartyStore.get(remainingSlot).clone(true, (DynamicRegistryManager)registryAccess));
            }
        }
        return challengeBattleStore;
    }
}
