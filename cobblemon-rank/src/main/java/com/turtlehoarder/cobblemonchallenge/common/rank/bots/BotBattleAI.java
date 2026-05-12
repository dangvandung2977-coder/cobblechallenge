package com.turtlehoarder.cobblemonchallenge.common.rank.bots;

import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.battles.model.ai.BattleAI;
import com.cobblemon.mod.common.api.moves.Move;
import com.cobblemon.mod.common.api.moves.MoveTemplate;
import com.cobblemon.mod.common.api.moves.Moves;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.battles.ActiveBattlePokemon;
import com.cobblemon.mod.common.battles.InBattleGimmickMove;
import com.cobblemon.mod.common.battles.BattleSide;
import com.cobblemon.mod.common.battles.InBattleMove;
import com.cobblemon.mod.common.battles.MoveActionResponse;
import com.cobblemon.mod.common.battles.ShowdownActionResponse;
import com.cobblemon.mod.common.battles.ShowdownMoveset;
import com.cobblemon.mod.common.battles.SwitchActionResponse;
import com.cobblemon.mod.common.battles.ai.StrongBattleAI;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.net.messages.client.battle.BattleHealthChangePacket;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * A board-evaluation driven AI for ranked bots.
 *
 * <p>The goal here is not to bolt on isolated special cases, but to score the current turn state:
 * pressure, survivability, damage, switch value, and plan bias from the configured bot team.</p>
 */
public class BotBattleAI implements BattleAI {
    private static final Set<String> SETUP_MOVES = Set.of(
        "swordsdance", "dragondance", "nastyplot", "calmmind", "quiverdance",
        "bulkup", "curse", "shellsmash", "agility", "rockpolish", "irondefense",
        "amnesia", "workup", "trailblaze"
    );
    private static final Set<String> RECOVERY_MOVES = Set.of(
        "recover", "roost", "slackoff", "softboiled", "shoreup", "moonlight",
        "morningsun", "synthesis", "milkdrink", "healorder", "rest"
    );
    private static final Set<String> HAZARD_MOVES = Set.of(
        "stealthrock", "spikes", "toxicspikes", "stickyweb"
    );
    private static final Set<String> PROTECT_MOVES = Set.of(
        "protect", "detect", "kingsshield", "spikyshield", "banefulbunker",
        "obstruct", "silktrap", "burningbulwark"
    );
    private static final Set<String> PIVOT_MOVES = Set.of(
        "uturn", "voltswitch", "flipturn", "partingshot", "batonpass", "teleport", "chillyreception"
    );
    private static final Set<String> DISRUPTION_MOVES = Set.of(
        "taunt", "encore", "thunderwave", "willowisp", "toxic", "spore",
        "sleeppowder", "stunspore", "glare", "yawn", "trick", "switcheroo",
        "haze", "clearsmog", "tailwind", "trickroom", "fakeout", "followme", "ragepowder"
    );

    private final BotTeam team;
    private final ChallengeFormat format;
    private final int skill;
    private final BattleAI fallback;
    private final Map<String, BotPokemonSpec> matchedSpecs = new HashMap<>();

    public BotBattleAI(BotTeam team, ChallengeFormat format, int skill) {
        this.team = team;
        this.format = format;
        this.skill = Math.max(1, skill);
        this.fallback = new StrongBattleAI(Math.max(1, Math.min(5, (this.skill + 1) / 2)));
    }

    @Override
    public ShowdownActionResponse choose(ActiveBattlePokemon activeBattlePokemon, PokemonBattle battle, BattleSide aiSide, ShowdownMoveset moveset, boolean forceSwitch) {
        try {
            if (forceSwitch || activeBattlePokemon.isGone()) {
                ScoredAction forced = this.bestSwitch(activeBattlePokemon, battle, aiSide, true);
                return forced != null ? forced.response() : this.fallback.choose(activeBattlePokemon, battle, aiSide, moveset, forceSwitch);
            }
            if (moveset == null) {
                return this.fallback.choose(activeBattlePokemon, battle, aiSide, null, false);
            }
            ScoredAction bestMove = this.bestMove(activeBattlePokemon, battle, aiSide, moveset);
            ScoredAction bestSwitch = null;
            if (!moveset.getTrapped() && this.allowStrategicSwitching()) {
                bestSwitch = this.bestSwitch(activeBattlePokemon, battle, aiSide, false);
            }
            if (bestMove == null && bestSwitch == null) {
                return this.fallback.choose(activeBattlePokemon, battle, aiSide, moveset, false);
            }
            if (bestSwitch != null && (bestMove == null || bestSwitch.score() > bestMove.score())) {
                return bestSwitch.response();
            }
            return bestMove == null ? this.fallback.choose(activeBattlePokemon, battle, aiSide, moveset, false) : bestMove.response();
        } catch (Exception exception) {
            return this.fallback.choose(activeBattlePokemon, battle, aiSide, moveset, forceSwitch);
        }
    }

    @Override
    public void onHealthChange(BattleHealthChangePacket packet) {
        this.fallback.onHealthChange(packet);
    }

    private ScoredAction bestMove(ActiveBattlePokemon activeBattlePokemon, PokemonBattle battle, BattleSide aiSide, ShowdownMoveset moveset) {
        double incomingThreat = this.estimateIncomingThreat(activeBattlePokemon, aiSide);
        double bestReserveScore = this.peekBestReserveScore(activeBattlePokemon, battle, aiSide);
        ArrayList<ScoredAction> actions = new ArrayList<>();
        for (InBattleMove move : moveset.getMoves()) {
            if (!move.canBeUsed()) {
                continue;
            }
            List<?> targets = move.mustBeUsed() ? null : move.getTargets(activeBattlePokemon);
            if (targets == null || targets.isEmpty()) {
                double score = this.scoreMove(activeBattlePokemon, aiSide, move, null, incomingThreat, bestReserveScore);
                actions.add(new ScoredAction(score, this.decorateWithGimmick(moveset, activeBattlePokemon, move, null, score), "self"));
                continue;
            }
            for (Object candidate : targets) {
                if (!(candidate instanceof ActiveBattlePokemon target)) {
                    continue;
                }
                double score = this.scoreMove(activeBattlePokemon, aiSide, move, target, incomingThreat, bestReserveScore);
                actions.add(new ScoredAction(score, this.decorateWithGimmick(moveset, activeBattlePokemon, move, target, score), "target"));
            }
        }
        return actions.stream().max(Comparator.comparingDouble(ScoredAction::score)).orElse(null);
    }

    private ShowdownActionResponse decorateWithGimmick(ShowdownMoveset moveset, ActiveBattlePokemon activeBattlePokemon, InBattleMove move, ActiveBattlePokemon target, double baseScore) {
        String targetPnx = target == null ? null : target.getPNX();
        MoveActionResponse base = new MoveActionResponse(move.getId(), targetPnx, null);
        InBattleGimmickMove gimmickMove = move.getGimmickMove();
        if (gimmickMove == null) {
            return base;
        }
        if (moveset.getCanZMove() != null) {
            double score = this.scoreMove(activeBattlePokemon, activeBattlePokemon.getSide(), move, target, 0.0, 0.0, Moves.getByName(gimmickMove.getMove())) + 22.0;
            if (score > baseScore + 18.0) {
                return new MoveActionResponse(move.getId(), targetPnx, ShowdownMoveset.Gimmick.Z_POWER.getId());
            }
        }
        if (moveset.getCanDynamax() && moveset.getMaxMoves() != null) {
            double score = this.scoreMove(activeBattlePokemon, activeBattlePokemon.getSide(), move, target, 0.0, 0.0, Moves.getByName(gimmickMove.getMove())) + 16.0;
            if (score > baseScore + 14.0) {
                return new MoveActionResponse(move.getId(), targetPnx, ShowdownMoveset.Gimmick.DYNAMAX.getId());
            }
        }
        if (moveset.getCanMegaEvo() && baseScore > 150.0) {
            return new MoveActionResponse(move.getId(), targetPnx, ShowdownMoveset.Gimmick.MEGA_EVOLUTION.getId());
        }
        if (moveset.getCanTerastallize() != null) {
            MoveTemplate template = Moves.getByName(move.getId());
            if (template != null && normalize(moveset.getCanTerastallize()).equals(normalize(template.getEffectiveElementalType(this.getPokemon(activeBattlePokemon)).showdownId())) && baseScore > 135.0) {
                return new MoveActionResponse(move.getId(), targetPnx, ShowdownMoveset.Gimmick.TERASTALLIZATION.getId());
            }
        }
        return base;
    }

    private ScoredAction bestSwitch(ActiveBattlePokemon activeBattlePokemon, PokemonBattle battle, BattleSide aiSide, boolean forced) {
        BattlePokemon current = activeBattlePokemon.getBattlePokemon();
        double incomingThreat = this.estimateIncomingThreat(activeBattlePokemon, aiSide);
        ArrayList<ScoredAction> actions = new ArrayList<>();
        for (BattlePokemon candidate : activeBattlePokemon.getActor().getPokemonList()) {
            if (candidate == null || !candidate.canBeSentOut()) {
                continue;
            }
            double score = this.scoreSwitchCandidate(candidate, aiSide, incomingThreat, current);
            if (!forced) {
                score -= this.switchTax();
            }
            actions.add(new ScoredAction(score, new SwitchActionResponse(candidate.getUuid()), candidate.getUuid().toString()));
        }
        ScoredAction best = actions.stream().max(Comparator.comparingDouble(ScoredAction::score)).orElse(null);
        if (best != null && best.response() instanceof SwitchActionResponse switchAction) {
            for (BattlePokemon candidate : activeBattlePokemon.getActor().getPokemonList()) {
                if (candidate != null && candidate.getUuid().equals(switchAction.getNewPokemonId())) {
                    candidate.setWillBeSwitchedIn(true);
                    break;
                }
            }
        }
        return best;
    }

    private double scoreSwitchCandidate(BattlePokemon candidate, BattleSide aiSide, double incomingThreat, BattlePokemon current) {
        Pokemon pokemon = candidate.getEffectedPokemon();
        if (pokemon == null) {
            return -9999.0;
        }
        double bestAttack = 0.0;
        double safestIncoming = 0.0;
        int opponentCount = 0;
        for (ActiveBattlePokemon opponent : this.opponents(aiSide)) {
            Pokemon opposingPokemon = this.getPokemon(opponent);
            if (opposingPokemon == null) {
                continue;
            }
            opponentCount++;
            bestAttack = Math.max(bestAttack, this.bestDamageFraction(pokemon, opposingPokemon));
            safestIncoming = Math.max(safestIncoming, this.bestDamageFraction(opposingPokemon, pokemon));
        }
        double hpFraction = hpFraction(pokemon);
        double score = bestAttack * 170.0;
        score += (1.5 - Math.min(1.5, safestIncoming)) * 85.0;
        score += hpFraction * 30.0;
        score += this.speedValue(pokemon) * 12.0;
        if (opponentCount == 0) {
            score += 20.0;
        }
        if (incomingThreat > 0.7) {
            score += 18.0 * this.threatSensitivity();
        }
        if (current != null && this.shouldPreserveCurrent(current.getEffectedPokemon())) {
            score += 22.0;
        }
        return score;
    }

    private double scoreMove(ActiveBattlePokemon activeBattlePokemon, BattleSide aiSide, InBattleMove move, ActiveBattlePokemon target, double incomingThreat, double bestReserveScore) {
        return this.scoreMove(activeBattlePokemon, aiSide, move, target, incomingThreat, bestReserveScore, null);
    }

    private double scoreMove(ActiveBattlePokemon activeBattlePokemon, BattleSide aiSide, InBattleMove move, ActiveBattlePokemon target, double incomingThreat, double bestReserveScore, MoveTemplate overrideTemplate) {
        Pokemon attacker = this.getPokemon(activeBattlePokemon);
        if (attacker == null) {
            return -9999.0;
        }
        MoveTemplate template = overrideTemplate == null ? Moves.getByName(move.getId()) : overrideTemplate;
        if (template == null) {
            return -9999.0;
        }
        double score = this.moveWeightBonus(move.getId());
        if (this.isPreferredPriority(move.getId()) && target != null && this.isFaster(target, attacker)) {
            score += 18.0;
        }
        if (!this.isStatusMove(template)) {
            if (target == null || target.isAllied(activeBattlePokemon)) {
                return -500.0;
            }
            Pokemon defender = this.getPokemon(target);
            if (defender == null) {
                return -9999.0;
            }
            DamageEstimate estimate = this.estimateDamage(attacker, defender, template, this.isSpreadMove(move, activeBattlePokemon));
            double defenderHpFraction = hpFraction(defender);
            boolean likelyKo = estimate.fraction() >= defenderHpFraction * 0.95;
            double targetThreat = this.bestDamageFraction(defender, attacker);
            score += estimate.fraction() * 185.0;
            score += (estimate.effectiveness() - 1.0) * 34.0;
            score += this.finisherBonus(estimate.fraction(), defenderHpFraction);
            if (likelyKo) {
                score += this.hasInitiative(attacker, defender, template) ? 120.0 : 70.0;
                score += targetThreat * 55.0;
            } else {
                score -= incomingThreat * 62.0 * this.threatSensitivity();
            }
            if (template.getPriority() > 0) {
                score += 10.0;
            }
            if (PIVOT_MOVES.contains(normalize(move.getId()))) {
                score += Math.max(0.0, bestReserveScore - (estimate.fraction() * 100.0)) * 0.22;
            }
            if (this.isPreferredSpread(move.getId()) && this.isSpreadMove(move, activeBattlePokemon)) {
                score += 24.0;
            }
        } else {
            score += this.scoreStatusMove(activeBattlePokemon, aiSide, move, target, incomingThreat, bestReserveScore);
        }
        if (template.getAccuracy() > 0.0) {
            score -= (1.0 - (Math.min(100.0, template.getAccuracy()) / 100.0)) * 28.0;
        }
        return score;
    }

    private double scoreStatusMove(ActiveBattlePokemon activeBattlePokemon, BattleSide aiSide, InBattleMove move, ActiveBattlePokemon target, double incomingThreat, double bestReserveScore) {
        Pokemon attacker = this.getPokemon(activeBattlePokemon);
        if (attacker == null) {
            return -9999.0;
        }
        String moveId = normalize(move.getId());
        double hpFraction = hpFraction(attacker);
        double boardPressure = this.bestMovePressure(activeBattlePokemon, aiSide);
        double score = 0.0;
        if (SETUP_MOVES.contains(moveId) || this.isEarlySetupMove(moveId)) {
            score += (this.isEarlyBattle(activeBattlePokemon.getBattle()) ? 48.0 : 20.0);
            score += boardPressure * 55.0;
            score -= incomingThreat * 72.0 * this.threatSensitivity();
            if (this.shouldPreserveCurrent(attacker)) {
                score += 14.0;
            }
        }
        if (RECOVERY_MOVES.contains(moveId)) {
            score += (1.0 - hpFraction) * 135.0;
            score -= incomingThreat * 22.0 * this.threatSensitivity();
            if (this.shouldPreserveCurrent(attacker)) {
                score += 18.0;
            }
        }
        if (PROTECT_MOVES.contains(moveId)) {
            score += incomingThreat * 95.0;
            score += (1.0 - hpFraction) * 45.0;
            score -= boardPressure * 42.0;
            if (this.isDoubles() && this.useProtectInDoubles()) {
                score += 16.0;
            }
        }
        if (HAZARD_MOVES.contains(moveId)) {
            score += this.remainingBackline(aiSide.getOppositeSide()) * 18.0;
            score += this.isEarlyBattle(activeBattlePokemon.getBattle()) ? 34.0 : 8.0;
            score -= incomingThreat * 38.0 * this.threatSensitivity();
        }
        if (DISRUPTION_MOVES.contains(moveId)) {
            double disruptionTargetThreat = target == null ? this.estimateIncomingThreat(activeBattlePokemon, aiSide) : this.bestDamageFraction(this.getPokemon(target), attacker);
            score += disruptionTargetThreat * 65.0;
            score += (target != null ? (1.0 - hpFraction(this.getPokemon(target))) * 16.0 : 0.0);
        }
        if (PIVOT_MOVES.contains(moveId)) {
            score += bestReserveScore * 0.28;
            score += incomingThreat * 18.0 * this.threatSensitivity();
        }
        if (score == 0.0) {
            score += this.moveWeightBonus(moveId);
            score += boardPressure * 10.0;
            score -= incomingThreat * 12.0 * this.threatSensitivity();
        }
        return score;
    }

    private double bestMovePressure(ActiveBattlePokemon activeBattlePokemon, BattleSide aiSide) {
        Pokemon attacker = this.getPokemon(activeBattlePokemon);
        if (attacker == null) {
            return 0.0;
        }
        double best = 0.0;
        for (ActiveBattlePokemon opponent : this.opponents(aiSide)) {
            Pokemon defender = this.getPokemon(opponent);
            if (defender == null) {
                continue;
            }
            best = Math.max(best, this.bestDamageFraction(attacker, defender));
        }
        return best;
    }

    private double estimateIncomingThreat(ActiveBattlePokemon activeBattlePokemon, BattleSide aiSide) {
        Pokemon defender = this.getPokemon(activeBattlePokemon);
        if (defender == null) {
            return 0.0;
        }
        double threat = 0.0;
        for (ActiveBattlePokemon opponent : this.opponents(aiSide)) {
            Pokemon attacker = this.getPokemon(opponent);
            if (attacker == null) {
                continue;
            }
            threat = Math.max(threat, this.bestDamageFraction(attacker, defender));
        }
        return threat;
    }

    private double bestDamageFraction(Pokemon attacker, Pokemon defender) {
        double best = 0.0;
        if (attacker == null || defender == null || attacker.getMoveSet() == null) {
            return 0.0;
        }
        for (Move move : attacker.getMoveSet().getMoves()) {
            if (move == null) {
                continue;
            }
            MoveTemplate template = Moves.getByName(move.getName());
            if (template == null || this.isStatusMove(template)) {
                continue;
            }
            best = Math.max(best, this.estimateDamage(attacker, defender, template, false).fraction());
        }
        return best;
    }

    private DamageEstimate estimateDamage(Pokemon attacker, Pokemon defender, MoveTemplate template, boolean spreadPenalty) {
        if (attacker == null || defender == null || template == null || this.isStatusMove(template)) {
            return DamageEstimate.ZERO;
        }
        ElementalType moveType = template.getEffectiveElementalType(attacker);
        double effectiveness = 1.0;
        for (ElementalType defenderType : defender.getTypes()) {
            effectiveness *= com.cobblemon.mod.common.battles.ai.strongBattleAI.AIUtility.INSTANCE.getDamageMultiplier(moveType, defenderType);
        }
        if (effectiveness <= 0.0) {
            return new DamageEstimate(0.0, 0.0);
        }
        boolean physical = this.isPhysicalMove(template);
        double attackStat = physical ? attacker.getAttack() : attacker.getSpecialAttack();
        double defenceStat = physical ? Math.max(1, defender.getDefence()) : Math.max(1, defender.getSpecialDefence());
        double stab = this.stabMultiplier(attacker, moveType);
        double accuracyFactor = template.getAccuracy() <= 0.0 ? 1.0 : Math.min(1.0, template.getAccuracy() / 100.0);
        double spreadFactor = spreadPenalty ? 0.75 : 1.0;
        double baseDamage = (((2.0 * attacker.getLevel() / 5.0) + 2.0) * template.getPower() * (attackStat / defenceStat) / 50.0) + 2.0;
        double damage = baseDamage * stab * effectiveness * accuracyFactor * spreadFactor;
        return new DamageEstimate(damage / Math.max(1.0, defender.getMaxHealth()), effectiveness);
    }

    private double stabMultiplier(Pokemon attacker, ElementalType moveType) {
        boolean nativeType = false;
        for (ElementalType type : attacker.getTypes()) {
            if (Objects.equals(type, moveType)) {
                nativeType = true;
                break;
            }
        }
        if (!nativeType) {
            return 1.0;
        }
        return normalize(attacker.getAbility().getName()).equals("adaptability") ? 2.0 : 1.5;
    }

    private boolean hasInitiative(Pokemon attacker, Pokemon defender, MoveTemplate template) {
        return attacker.getSpeed() + (template.getPriority() * 1000) >= defender.getSpeed();
    }

    private boolean isFaster(ActiveBattlePokemon activeBattlePokemon, Pokemon reference) {
        Pokemon pokemon = this.getPokemon(activeBattlePokemon);
        return pokemon != null && pokemon.getSpeed() > reference.getSpeed();
    }

    private double finisherBonus(double damageFraction, double defenderHpFraction) {
        if (damageFraction >= defenderHpFraction * 0.95) {
            return 55.0 + ((1.0 - defenderHpFraction) * 35.0);
        }
        return Math.max(0.0, damageFraction - (defenderHpFraction * 0.5)) * 35.0;
    }

    private boolean isSpreadMove(InBattleMove move, ActiveBattlePokemon activeBattlePokemon) {
        List<?> targets = move.getTargets(activeBattlePokemon);
        if (targets == null || targets.size() <= 1) {
            return false;
        }
        int opponents = 0;
        for (Object target : targets) {
            if (target instanceof ActiveBattlePokemon activeTarget && !activeTarget.isAllied(activeBattlePokemon)) {
                opponents++;
            }
        }
        return opponents > 1;
    }

    private int remainingBackline(BattleSide battleSide) {
        int total = 0;
        for (var actor : battleSide.getActors()) {
            total += actor.getPokemonList().stream().map(BattlePokemon::getHealth).filter(health -> health > 0).count();
        }
        return total - battleSide.getActivePokemon().size();
    }

    private boolean shouldPreserveCurrent(Pokemon pokemon) {
        BotPokemonSpec spec = this.matchSpec(pokemon);
        if (spec == null) {
            return false;
        }
        if (this.hasTag(spec, "win_condition", "cleanup", "late_game", "setup", "sweeper")) {
            return true;
        }
        if (this.team == null || this.team.getAiPlan() == null) {
            return false;
        }
        for (String role : this.team.getAiPlan().getPreserveRoles()) {
            if (this.hasTag(spec, role)) {
                return true;
            }
        }
        return false;
    }

    private BotPokemonSpec matchSpec(Pokemon pokemon) {
        if (pokemon == null || this.team == null) {
            return null;
        }
        String key = pokemon.getUuid().toString();
        if (this.matchedSpecs.containsKey(key)) {
            return this.matchedSpecs.get(key);
        }
        String species = normalize(pokemon.getSpecies().showdownId());
        Set<String> moveNames = new HashSet<>();
        for (Move move : pokemon.getMoveSet().getMoves()) {
            moveNames.add(normalize(move.getName()));
        }
        BotPokemonSpec best = null;
        int bestScore = Integer.MIN_VALUE;
        for (BotPokemonSpec spec : this.team.getPokemon()) {
            int score = 0;
            if (species.equals(normalize(spec.getResolvedSpecies()))) {
                score += 100;
            }
            for (String moveName : spec.getMoves()) {
                if (moveNames.contains(normalize(moveName))) {
                    score += 18;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                best = spec;
            }
        }
        if (bestScore >= 100) {
            this.matchedSpecs.put(key, best);
        }
        return bestScore >= 100 ? best : null;
    }

    private boolean hasTag(BotPokemonSpec spec, String... rawTags) {
        if (spec == null) {
            return false;
        }
        Set<String> values = new HashSet<>();
        values.add(normalize(spec.getRole()));
        spec.getTags().forEach(tag -> values.add(normalize(tag)));
        for (String rawTag : rawTags) {
            String normalized = normalize(rawTag);
            if (normalized.isBlank()) {
                continue;
            }
            if (values.stream().anyMatch(value -> value.contains(normalized))) {
                return true;
            }
        }
        return false;
    }

    private boolean allowStrategicSwitching() {
        return this.team == null || this.team.getAiPlan() == null || this.team.getAiPlan().getSwitchRules().allowStrategicSwitching();
    }

    private boolean useProtectInDoubles() {
        return this.team != null && this.team.getAiPlan() != null && this.team.getAiPlan().getProtectRules().useProtectInDoubles();
    }

    private boolean isEarlySetupMove(String moveId) {
        return this.team != null && this.team.getAiPlan() != null && this.team.getAiPlan().getMoveRules().getEarlySetupMoves().stream().map(BotBattleAI::normalize).anyMatch(moveId::equals);
    }

    private boolean isPreferredPriority(String moveId) {
        return this.team != null && this.team.getAiPlan() != null && this.team.getAiPlan().getMoveRules().getPriorityMoves().stream().map(BotBattleAI::normalize).anyMatch(normalize(moveId)::equals);
    }

    private boolean isPreferredSpread(String moveId) {
        return this.team != null && this.team.getAiPlan() != null && this.team.getAiPlan().getMoveRules().getSpreadMoves().stream().map(BotBattleAI::normalize).anyMatch(normalize(moveId)::equals);
    }

    private double moveWeightBonus(String moveId) {
        if (this.team == null || this.team.getAiPlan() == null) {
            return 0.0;
        }
        String normalized = normalize(moveId);
        return this.team.getAiPlan().getMoveRules().getMoveWeights().entrySet().stream()
            .filter(entry -> normalized.equals(normalize(entry.getKey())))
            .map(Map.Entry::getValue)
            .findFirst()
            .orElse(0) * 1.4;
    }

    private double peekBestReserveScore(ActiveBattlePokemon activeBattlePokemon, PokemonBattle battle, BattleSide aiSide) {
        ScoredAction best = this.bestSwitch(activeBattlePokemon, battle, aiSide, false);
        return best == null ? 0.0 : best.score();
    }

    private List<ActiveBattlePokemon> opponents(BattleSide aiSide) {
        return new ArrayList<>(aiSide.getOppositeSide().getActivePokemon().stream().filter(ActiveBattlePokemon::hasPokemon).toList());
    }

    private static Pokemon getPokemon(ActiveBattlePokemon activeBattlePokemon) {
        BattlePokemon battlePokemon = activeBattlePokemon == null ? null : activeBattlePokemon.getBattlePokemon();
        return battlePokemon == null ? null : battlePokemon.getEffectedPokemon();
    }

    private boolean isEarlyBattle(PokemonBattle battle) {
        return battle != null && battle.getTurn() <= 2;
    }

    private boolean isStatusMove(MoveTemplate template) {
        return template != null && normalize(template.getDamageCategory().getName()).equals("status");
    }

    private boolean isPhysicalMove(MoveTemplate template) {
        return template != null && normalize(template.getDamageCategory().getName()).equals("physical");
    }

    private boolean isDoubles() {
        return this.format != null && this.format.name().contains("_DOUBLES_");
    }

    private double threatSensitivity() {
        return 0.7 + (Math.min(10, this.skill) / 10.0) * 0.7;
    }

    private double switchTax() {
        return Math.max(8.0, 24.0 - (this.skill * 1.2));
    }

    private double speedValue(Pokemon pokemon) {
        return Math.min(1.0, pokemon.getSpeed() / 200.0);
    }

    private static double hpFraction(Pokemon pokemon) {
        if (pokemon == null || pokemon.getMaxHealth() <= 0) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, pokemon.getCurrentHealth() / (double)pokemon.getMaxHealth()));
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "").replace(" ", "");
    }

    private record DamageEstimate(double fraction, double effectiveness) {
        private static final DamageEstimate ZERO = new DamageEstimate(0.0, 0.0);
    }

    private record ScoredAction(double score, ShowdownActionResponse response, String reason) {
    }
}
