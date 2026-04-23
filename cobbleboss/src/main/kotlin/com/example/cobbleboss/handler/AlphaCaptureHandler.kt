package com.example.cobbleboss.handler

import com.cobblemon.mod.common.api.Priority
import com.cobblemon.mod.common.api.events.CobblemonEvents
import com.cobblemon.mod.common.api.pokeball.catching.CaptureContext
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.text.Text
import net.minecraft.util.Formatting

object AlphaCaptureHandler {
    fun register() {
        // LAYER 1: Block the capture sequence as soon as a thrown ball hits an Alpha.
        CobblemonEvents.THROWN_POKEBALL_HIT.subscribe(Priority.HIGHEST) { event ->
            val entity = event.pokemon

            if (entity.commandTags.contains(AlphaSpawnHandler.ALPHA_TAG)) {
                event.cancel()

                (event.pokeBall.owner as? ServerPlayerEntity)?.sendMessage(
                    Text.literal("The ${AlphaSpawnHandler.getTier(entity).displayName} Boss deflects your Poke Ball! It cannot be caught!")
                        .formatted(Formatting.RED, Formatting.BOLD),
                    true
                )
            }
        }

        // LAYER 2: Keep the catch rate at zero if another mod still reaches calculation.
        CobblemonEvents.POKEMON_CATCH_RATE.subscribe(Priority.HIGHEST) { event ->
            val entity = event.pokemonEntity
            if (entity.commandTags.contains(AlphaSpawnHandler.ALPHA_TAG)) {
                event.catchRate = 0.0f
            }
        }

        // LAYER 3: Force the final capture result to fail if anything bypasses the hit event.
        CobblemonEvents.POKE_BALL_CAPTURE_CALCULATED.subscribe(Priority.HIGHEST) { event ->
            val entity = event.pokemonEntity
            if (entity.commandTags.contains(AlphaSpawnHandler.ALPHA_TAG)) {
                event.captureResult = CaptureContext(
                    numberOfShakes = 0,
                    isSuccessfulCapture = false,
                    isCriticalCapture = false
                )
            }
        }
    }
}
