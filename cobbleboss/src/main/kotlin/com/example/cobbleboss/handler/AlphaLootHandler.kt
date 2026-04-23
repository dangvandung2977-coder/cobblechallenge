package com.example.cobbleboss.handler

import com.cobblemon.mod.common.api.Priority
import com.cobblemon.mod.common.api.events.CobblemonEvents
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents
import net.minecraft.entity.ItemEntity
import net.minecraft.item.ItemStack
import net.minecraft.registry.Registries
import net.minecraft.util.Identifier
import kotlin.random.Random

object AlphaLootHandler {
    fun register() {
        // Entry point 1: When an Alpha Pokemon faints (is defeated in battle).
        CobblemonEvents.POKEMON_FAINTED.subscribe(Priority.NORMAL) { event ->
            val entity = event.pokemon.entity ?: return@subscribe
            if (entity.commandTags.contains(AlphaSpawnHandler.ALPHA_TAG)) {
                AlphaExperienceHandler.markDefeatedAlpha(entity)
                dropLoot(entity)
            }
        }

        // Entry point 2: Physical death (sword slashes, falling, void) bypassed battle systems
        ServerLivingEntityEvents.AFTER_DEATH.register { entity, damageSource ->
            if (entity is PokemonEntity && entity.commandTags.contains(AlphaSpawnHandler.ALPHA_TAG)) {
                AlphaExperienceHandler.markDefeatedAlpha(entity)
                dropLoot(entity)
            }
        }
    }

    private fun dropLoot(entity: PokemonEntity) {
        val world = entity.world
        if (world.isClient) return
        
        // Ensure loot only drops once (remove tag after dropping)
        entity.removeCommandTag(AlphaSpawnHandler.ALPHA_TAG)

        // Drop primary MVP loot: 1 Nether Star as Boss Material Substitute
        val item = Registries.ITEM.get(Identifier.of("minecraft", "nether_star"))
        val dropStack = ItemStack(item, 1)
        val itemEntity = ItemEntity(world, entity.x, entity.y, entity.z, dropStack)
        world.spawnEntity(itemEntity)

        // Optional 50% chance for Rare Candy
        if (Random.nextBoolean()) {
            val rareCandyItem = Registries.ITEM.get(Identifier.of("cobblemon", "rare_candy"))
            if (rareCandyItem != Registries.ITEM.get(Registries.ITEM.defaultId)) { // Prevent fallback
                val candyStack = ItemStack(rareCandyItem, 1)
                val candyEntity = ItemEntity(world, entity.x, entity.y, entity.z, candyStack)
                world.spawnEntity(candyEntity)
            }
        }
    }
}
