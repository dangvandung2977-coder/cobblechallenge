/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.util;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.battles.ActiveBattlePokemon;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.util.LocalizationUtilsKt;
import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallenge;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeBattleBuilder;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeFormat;
import com.turtlehoarder.cobblemonchallenge.common.command.ChallengeCommand;
import com.turtlehoarder.cobblemonchallenge.common.rank.BattleQueueType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.block.Blocks;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class ChallengeUtil {
    private static volatile Method battleLookupMethod;
    private static volatile boolean battleLookupIsStatic;
    private static volatile boolean battleLookupResolved;
    private static volatile boolean battleLookupWarned;

    public static boolean isPokemonPartOfChallenge(PokemonEntity pokemonEntity) {
        if (!pokemonEntity.isBattling() || pokemonEntity.getBattleId() == null) {
            return false;
        }
        UUID battleId = pokemonEntity.getBattleId();
        for (PokemonBattle battle : ChallengeBattleBuilder.challengeBattles) {
            if (!battleId.equals(battle.getBattleId())) continue;
            return true;
        }
        return false;
    }

    public static PokemonBattle getAssociatedBattle(PokemonEntity pokemonEntity) {
        if (!pokemonEntity.isBattling() || pokemonEntity.getBattleId() == null) {
            return null;
        }
        UUID battleId = pokemonEntity.getBattleId();
        for (PokemonBattle battle : ChallengeBattleBuilder.challengeBattles) {
            if (!battleId.equals(battle.getBattleId())) continue;
            return battle;
        }
        return null;
    }

    public static boolean isBattleChallenge(UUID battleId) {
        return ChallengeBattleBuilder.challengeBattles.stream().anyMatch(battle -> battle.getBattleId().equals(battleId));
    }

    public static PokemonBattle getBattleFromBattleId(UUID battleId) {
        for (PokemonBattle pb : ChallengeBattleBuilder.challengeBattles) {
            if (!pb.getBattleId().equals(battleId)) continue;
            return pb;
        }
        return null;
    }

    public static boolean isPlayerOnline(ServerPlayerEntity player) {
        return player.getServer().getPlayerManager().getPlayer(player.getUuid()) != null;
    }

    public static boolean isPlayerInAnyBattle(ServerPlayerEntity player) {
        block6: {
            if (player == null) {
                return false;
            }
            try {
                Method lookupMethod;
                BattleRegistry battleRegistry = Cobblemon.INSTANCE.getBattleRegistry();
                if (battleRegistry != null && (lookupMethod = ChallengeUtil.resolveBattleLookupMethod(battleRegistry, player)) != null) {
                    Object battle;
                    Object object = battle = battleLookupIsStatic ? lookupMethod.invoke(null, player) : lookupMethod.invoke(battleRegistry, player);
                    if (battle != null) {
                        return true;
                    }
                }
            }
            catch (Throwable throwable) {
                if (battleLookupWarned) break block6;
                battleLookupWarned = true;
                CobblemonChallenge.LOGGER.warn("Failed to check Cobblemon battle state via registry API. Falling back to challenge battle tracking.", throwable);
            }
        }
        for (PokemonBattle battle : ChallengeBattleBuilder.challengeBattles) {
            if (!battle.getPlayers().contains(player)) continue;
            return true;
        }
        return false;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static Method resolveBattleLookupMethod(Object battleRegistry, ServerPlayerEntity player) {
        if (battleLookupResolved) {
            return battleLookupMethod;
        }
        Class<ChallengeUtil> clazz = ChallengeUtil.class;
        synchronized (ChallengeUtil.class) {
            if (battleLookupResolved) {
                // ** MonitorExit[var2_2] (shouldn't be in output)
                return battleLookupMethod;
            }
            Class<?> playerClass = player.getClass();
            for (Method method : battleRegistry.getClass().getMethods()) {
                Class<?> parameterType;
                if (!method.getName().equals("getBattleByParticipatingPlayer") || method.getParameterCount() != 1 || !(parameterType = method.getParameterTypes()[0]).isAssignableFrom(playerClass)) continue;
                battleLookupMethod = method;
                battleLookupIsStatic = Modifier.isStatic(method.getModifiers());
                battleLookupResolved = true;
                // ** MonitorExit[var2_2] (shouldn't be in output)
                return battleLookupMethod;
            }
            battleLookupResolved = true;
            // ** MonitorExit[var2_2] (shouldn't be in output)
            return null;
        }
    }

    public static ChallengeCommand.ChallengeRequest createChallengeRequest(ServerPlayerEntity challengerPlayer, ServerPlayerEntity challengedPlayer, int level, boolean preview, ChallengeFormat format, BattleQueueType queueType) {
        String key = UUID.randomUUID().toString().replaceAll("-", "");
        return new ChallengeCommand.ChallengeRequest(key, challengerPlayer, challengedPlayer, level, preview, System.currentTimeMillis(), format, queueType);
    }

    public static ItemConvertible getDisplayBlockForPokemon(Pokemon pokemon) {
        ElementalType type = pokemon.getPrimaryType();
        return switch (type.getName()) {
            case "normal" -> Blocks.WHITE_STAINED_GLASS_PANE;
            case "fire" -> Blocks.RED_STAINED_GLASS_PANE;
            case "water", "dragon" -> Blocks.BLUE_STAINED_GLASS_PANE;
            case "grass" -> Items.TALL_GRASS;
            case "electric" -> Blocks.YELLOW_STAINED_GLASS_PANE;
            case "ice" -> Blocks.CYAN_STAINED_GLASS_PANE;
            case "fighting" -> Items.RED_STAINED_GLASS_PANE;
            case "poison" -> Blocks.PURPLE_STAINED_GLASS_PANE;
            case "ground" -> Blocks.BROWN_STAINED_GLASS_PANE;
            case "flying" -> Items.FEATHER;
            case "psychic" -> Blocks.MAGENTA_STAINED_GLASS_PANE;
            case "bug" -> Items.COBWEB;
            case "rock" -> Blocks.COBBLESTONE;
            case "ghost", "dark" -> Blocks.BLACK_STAINED_GLASS;
            case "steel" -> Blocks.IRON_BARS;
            case "fairy" -> Blocks.PINK_STAINED_GLASS_PANE;
            default -> Blocks.GLASS_PANE;
        };
    }

    public static LoreComponent generateLoreTagForPokemon(Pokemon pokemon) {
        ArrayList<Text> components = new ArrayList<Text>();
        MutableText abilityComponent = Text.literal((String)String.format(String.valueOf(Formatting.GRAY) + "Ability: %s", String.valueOf(Formatting.YELLOW) + LocalizationUtilsKt.lang((String)String.format("ability.%s", pokemon.getAbility().getName()), (Object[])new Object[0]).getString()));
        String natureKey = pokemon.getNature().getName().toTranslationKey();
        MutableText natureComponent = Text.literal((String)String.format(String.valueOf(Formatting.GRAY) + "Nature: %s", String.valueOf(Formatting.YELLOW) + LocalizationUtilsKt.lang((String)String.format("nature.%s", natureKey.substring(natureKey.lastIndexOf(46) + 1)), (Object[])new Object[0]).getString()));
        String statSeparator = String.valueOf(Formatting.GRAY) + " / ";
        MutableText statsPartOne = Text.literal((String)String.format(String.valueOf(Formatting.RED) + "HP: %d" + statSeparator + String.valueOf(Formatting.GOLD) + "Atk: %d" + statSeparator + String.valueOf(Formatting.YELLOW) + "Def: %d", pokemon.getHp(), pokemon.getAttack(), pokemon.getDefence()));
        MutableText statsPartTwo = Text.literal((String)String.format(String.valueOf(Formatting.AQUA) + "SpA: %d" + statSeparator + String.valueOf(Formatting.GREEN) + "SpD: %d" + statSeparator + String.valueOf(Formatting.LIGHT_PURPLE) + "Spe: %d", pokemon.getSpecialAttack(), pokemon.getSpecialDefence(), pokemon.getSpeed()));
        MutableText moveSeperator = Text.literal((String)"Moves:");
        components.add(abilityComponent);
        components.add(natureComponent);
        components.add(statsPartOne);
        components.add(statsPartTwo);
        components.add(moveSeperator);
        pokemon.getMoveSet().getMoves().forEach(move -> {
            MutableText moveComponent = Text.literal((String)(String.valueOf(Formatting.WHITE) + String.format("%s - %d/%d", move.getDisplayName().getString() + String.valueOf(Formatting.GRAY), move.getMaxPp(), move.getMaxPp())));
            components.add(moveComponent);
        });
        return new LoreComponent(components);
    }

    public static UUID getOwnerUuidOfClonedPokemon(PokemonBattle battle, PokemonEntity pokemonEntity) {
        for (ActiveBattlePokemon abp : battle.getActivePokemon()) {
            if (abp.getBattlePokemon() == null || !pokemonEntity.getPokemon().getUuid().equals(abp.getBattlePokemon().getEffectedPokemon().getUuid())) continue;
            return abp.getBattlePokemon().getOriginalPokemon().getOwnerUUID();
        }
        return null;
    }

    public static BattlePokemon applyFormatTransformations(ChallengeFormat format, BattlePokemon pokemon, int level) {
        pokemon.getEffectedPokemon().setLevel(level);
        pokemon.getEffectedPokemon().heal();
        return pokemon;
    }

    public static int getBattlePokemonAdjustedLevel(int actualLevel, int minLevel, int maxLevel, int handicap) {
        int adjustedLevel = actualLevel < minLevel ? minLevel + handicap : Math.min(actualLevel, maxLevel) + handicap;
        return adjustedLevel < 1 ? 1 : Math.min(adjustedLevel, 100);
    }
}

