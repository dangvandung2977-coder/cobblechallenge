/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.battle;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.storage.party.PlayerPartyStore;
import com.cobblemon.mod.common.battles.BattleBuilder;
import com.cobblemon.mod.common.battles.BattleFormat;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeBuilderException;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeFormat;
import com.turtlehoarder.cobblemonchallenge.common.battle.FakePartyAccessor;
import com.turtlehoarder.cobblemonchallenge.common.command.ChallengeCommand;
import com.turtlehoarder.cobblemonchallenge.common.matchmaking.ArenaMatchManager;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankManager;
import java.util.List;
import java.util.Set;
import java.util.Vector;
import java.util.concurrent.atomic.AtomicBoolean;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;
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
}

