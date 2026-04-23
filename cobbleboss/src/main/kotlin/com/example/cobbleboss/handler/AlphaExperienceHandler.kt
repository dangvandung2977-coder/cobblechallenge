package com.example.cobbleboss.handler

import com.cobblemon.mod.common.api.Priority
import com.cobblemon.mod.common.api.events.CobblemonEvents
import com.cobblemon.mod.common.api.pokemon.experience.BattleExperienceSource
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity
import com.example.cobbleboss.config.BossConfig
import java.util.UUID
import kotlin.math.roundToInt

object AlphaExperienceHandler {
    private val defeatedAlphaPokemon = mutableSetOf<UUID>()
    private val defeatedAlphaExpMultipliers = mutableMapOf<UUID, Double>()

    fun register() {
        CobblemonEvents.EXPERIENCE_GAINED_EVENT_PRE.subscribe(Priority.NORMAL) { event ->
            val source = event.source as? BattleExperienceSource ?: return@subscribe
            val multiplier = source.facedPokemon
                .filter(::isAlphaOpponent)
                .map(::getExpMultiplier)
                .maxOrNull()
                ?: return@subscribe

            if (multiplier > 1.0 && event.experience > 0) {
                event.experience = (event.experience * multiplier).roundToInt().coerceAtLeast(event.experience)
            }
        }

        CobblemonEvents.BATTLE_VICTORY.subscribe(Priority.LOWEST) { event ->
            forgetBattlePokemon(event.battle.actors.flatMap { it.pokemonList })
        }

        CobblemonEvents.BATTLE_FLED.subscribe(Priority.LOWEST) { event ->
            forgetBattlePokemon(event.battle.actors.flatMap { it.pokemonList })
        }
    }

    fun markDefeatedAlpha(entity: PokemonEntity) {
        val uuid = entity.pokemon.uuid
        defeatedAlphaPokemon.add(uuid)
        defeatedAlphaExpMultipliers[uuid] = AlphaSpawnHandler.getExpMultiplier(entity)
    }

    private fun isAlphaOpponent(battlePokemon: BattlePokemon): Boolean {
        val originalEntity = battlePokemon.originalPokemon.entity
        val effectedEntity = battlePokemon.effectedPokemon.entity

        return originalEntity?.commandTags?.contains(AlphaSpawnHandler.ALPHA_TAG) == true ||
            effectedEntity?.commandTags?.contains(AlphaSpawnHandler.ALPHA_TAG) == true ||
            defeatedAlphaPokemon.contains(battlePokemon.originalPokemon.uuid) ||
            defeatedAlphaPokemon.contains(battlePokemon.effectedPokemon.uuid)
    }

    private fun getExpMultiplier(battlePokemon: BattlePokemon): Double {
        defeatedAlphaExpMultipliers[battlePokemon.originalPokemon.uuid]?.let { return it }
        defeatedAlphaExpMultipliers[battlePokemon.effectedPokemon.uuid]?.let { return it }

        val entity = battlePokemon.originalPokemon.entity ?: battlePokemon.effectedPokemon.entity
        if (entity != null) {
            return AlphaSpawnHandler.getExpMultiplier(entity)
        }

        val settings = BossConfig.settings
        val speciesName = battlePokemon.originalPokemon.species.name.lowercase()
        return settings.speciesOverrides[speciesName]?.expMultiplier ?: settings.globalExpMultiplier
    }

    private fun forgetBattlePokemon(pokemon: List<BattlePokemon>) {
        pokemon.forEach {
            defeatedAlphaPokemon.remove(it.originalPokemon.uuid)
            defeatedAlphaPokemon.remove(it.effectedPokemon.uuid)
            defeatedAlphaExpMultipliers.remove(it.originalPokemon.uuid)
            defeatedAlphaExpMultipliers.remove(it.effectedPokemon.uuid)
        }
    }
}
