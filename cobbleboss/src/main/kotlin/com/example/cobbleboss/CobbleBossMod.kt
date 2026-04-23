package com.example.cobbleboss

import com.example.cobbleboss.command.AlphaCommand
import com.example.cobbleboss.config.BossConfig
import com.example.cobbleboss.handler.AlphaCaptureHandler
import com.example.cobbleboss.handler.AlphaExperienceHandler
import com.example.cobbleboss.handler.AlphaLootHandler
import com.example.cobbleboss.handler.AlphaSpawnHandler
import net.fabricmc.api.ModInitializer
import org.slf4j.LoggerFactory

object CobbleBossMod : ModInitializer {
    val logger = LoggerFactory.getLogger("cobbleboss")

    override fun onInitialize() {
        logger.info("Initializing CobbleBoss Mod...")

        // Init Config
        BossConfig.load()

        // Register handlers and listeners
        AlphaSpawnHandler.register()
        AlphaCaptureHandler.register()
        AlphaExperienceHandler.register()
        AlphaLootHandler.register()

        // Register commands
        AlphaCommand.register()
    }
}
