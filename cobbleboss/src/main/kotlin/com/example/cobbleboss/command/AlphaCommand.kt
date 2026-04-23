package com.example.cobbleboss.command

import com.cobblemon.mod.common.api.pokemon.PokemonProperties
import com.example.cobbleboss.handler.AlphaSpawnHandler
import com.mojang.brigadier.arguments.StringArgumentType
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import net.minecraft.server.command.CommandManager
import net.minecraft.server.command.ServerCommandSource
import net.minecraft.text.Text

object AlphaCommand {
    fun register() {
        CommandRegistrationCallback.EVENT.register { dispatcher, _, _ ->
            dispatcher.register(
                CommandManager.literal("alphaboss")
                    .requires { it.hasPermissionLevel(2) } // Admin command
                    .then(
                        CommandManager.literal("spawn")
                            .then(
                                CommandManager.argument("species", StringArgumentType.string())
                                    .then(
                                        CommandManager.argument("tier", StringArgumentType.word())
                                            .executes { context ->
                                                val species = StringArgumentType.getString(context, "species")
                                                val tier = StringArgumentType.getString(context, "tier")
                                                spawnBoss(context.source, species, tier)
                                                1
                                            }
                                    )
                                    .executes { context ->
                                        val species = StringArgumentType.getString(context, "species")
                                        spawnBoss(context.source, species)
                                        1
                                    }
                            )
                            .executes { context ->
                                spawnBoss(context.source, "gyarados")
                                1
                            }
                    )
                    .then(
                        CommandManager.literal("force")
                            .executes { context ->
                                AlphaSpawnHandler.forceNextSpawnAlpha = true
                                context.source.sendMessage(Text.literal("The next natural wild spawn will be forced into an Alpha Boss!").formatted(net.minecraft.util.Formatting.GREEN))
                                1
                            }
                    )
            )
        }
    }

    private fun spawnBoss(source: ServerCommandSource, species: String, tierId: String? = null) {
        val player = source.player ?: run {
            source.sendMessage(Text.literal("You must be a player to execute this command."))
            return
        }

        if (tierId != null && !AlphaSpawnHandler.isKnownTier(tierId)) {
            source.sendMessage(Text.literal("Unknown boss tier '$tierId'. Valid tiers: alpha, elite, champion, mythic."))
            return
        }

        try {
            val prop = PokemonProperties.parse(species)
            val pokemon = prop.create()
            
            // In modern Cobblemon, sendOut function is typically used.
            val entity = pokemon.sendOut(player.serverWorld, player.pos.add(2.0, 0.0, 2.0), null)
            if (entity != null) {
                AlphaSpawnHandler.makeAlpha(entity, tierIdOverride = tierId)
                val tierName = AlphaSpawnHandler.getTier(entity).displayName
                source.sendMessage(Text.literal("Successfully spawned a $tierName $species!"))
            } else {
                source.sendMessage(Text.literal("Failed to create the entity in the world."))
            }
        } catch (e: Exception) {
            source.sendMessage(Text.literal("Error spawning boss: ${e.message}"))
            e.printStackTrace()
        }
    }
}
