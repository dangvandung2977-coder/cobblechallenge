package com.example.cobbleboss.config

import com.google.gson.GsonBuilder
import net.fabricmc.loader.api.FabricLoader
import java.io.File
import java.io.FileReader
import java.io.FileWriter

data class AlphaProfile(
    val sizeMultiplier: Float? = null,
    val levelOffset: Int? = null,
    val minLevel: Int? = null,
    val maxLevel: Int? = null,
    val spawnChance: Double? = null,
    val expMultiplier: Double? = null,
    val tierWeights: Map<String, Double>? = null
)

data class BossTier(
    val displayName: String = "Alpha",
    val weight: Double = 65.0,
    val levelOffsetBonus: Int = 0,
    val sizeScale: Float = 1.0f,
    val expScale: Double = 1.0,
    val ivValue: Int = 31,
    val evPerStat: Int = 85,
    val evs: Map<String, Int>? = null,
    val glowColor: String? = "aqua",
    val baseStatScale: Double? = null,
    val baseStatBonus: Int? = null,
    val baseStats: Map<String, Int>? = null
)

fun defaultBossTiers(): Map<String, BossTier> = linkedMapOf(
    "alpha" to BossTier(
        displayName = "Alpha",
        weight = 65.0,
        levelOffsetBonus = 0,
        sizeScale = 1.0f,
        expScale = 1.0,
        evPerStat = 60,
        glowColor = "aqua",
        baseStatScale = 1.10,
        baseStatBonus = 0
    ),
    "elite" to BossTier(
        displayName = "Alpha Elite",
        weight = 25.0,
        levelOffsetBonus = 10,
        sizeScale = 1.2f,
        expScale = 1.5,
        evPerStat = 75,
        glowColor = "gold",
        baseStatScale = 1.20,
        baseStatBonus = 5
    ),
    "champion" to BossTier(
        displayName = "Alpha Champion",
        weight = 8.0,
        levelOffsetBonus = 20,
        sizeScale = 1.4f,
        expScale = 2.25,
        evPerStat = 85,
        glowColor = "red",
        baseStatScale = 1.35,
        baseStatBonus = 10
    ),
    "mythic" to BossTier(
        displayName = "Alpha Mythic",
        weight = 2.0,
        levelOffsetBonus = 35,
        sizeScale = 1.65f,
        expScale = 3.0,
        evPerStat = 85,
        glowColor = "light_purple",
        baseStatScale = 1.55,
        baseStatBonus = 20
    )
)

data class Exclusions(
    val blacklist: List<String> = listOf("rattata", "pidgey"),
    val excludeLegendary: Boolean = true,
    val excludeMythical: Boolean = true,
    val excludeUltraBeasts: Boolean = true
)

data class BossSettings(
    val enabled: Boolean = true,
    val globalSpawnChance: Double = 0.005, // Universal 0.5% chance
    val globalLevelOffset: Int = 10,
    val globalSizeMultiplier: Float = 1.5f,
    val globalExpMultiplier: Double = 2.0,
    val minLevel: Int = 10,
    val maxLevel: Int = 100,
    val tiers: Map<String, BossTier> = defaultBossTiers(),
    val exclusions: Exclusions = Exclusions(),
    val speciesOverrides: Map<String, AlphaProfile> = mapOf(
        "gyarados" to AlphaProfile(
            sizeMultiplier = 1.8f,
            levelOffset = 15,
            spawnChance = 0.02,
            expMultiplier = 2.5,
            tierWeights = mapOf("alpha" to 55.0, "elite" to 30.0, "champion" to 12.0, "mythic" to 3.0)
        )
    )
)

object BossConfig {
    var settings = BossSettings()
    private val gson = GsonBuilder().setPrettyPrinting().create()

    fun load() {
        val configDir = FabricLoader.getInstance().configDir.toFile()
        if (!configDir.exists()) configDir.mkdirs()

        val configFile = File(configDir, "cobbleboss.json")
        if (configFile.exists()) {
            try {
                FileReader(configFile).use { reader ->
                    settings = gson.fromJson(reader, BossSettings::class.java) ?: BossSettings()
                }
                settings = settings.withSafeDefaults()
            } catch (e: Exception) {
                e.printStackTrace()
                // Keep default settings if load fails
            }
        }

        // Save back to ensure defaults populate missing fields
        try {
            FileWriter(configFile).use { writer ->
                gson.toJson(settings, writer)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun BossSettings.withSafeDefaults(): BossSettings {
        val defaults = BossSettings()
        val configuredTiers = tiers as Map<String, BossTier>?
        val safeTiers = if (configuredTiers.isNullOrEmpty()) {
            defaults.tiers
        } else {
            mergeTierDefaults(defaults.tiers, configuredTiers)
        }

        return copy(
            globalSpawnChance = globalSpawnChance.takeIf { it >= 0.0 } ?: defaults.globalSpawnChance,
            globalLevelOffset = globalLevelOffset.takeIf { it >= 0 } ?: defaults.globalLevelOffset,
            globalSizeMultiplier = globalSizeMultiplier.takeIf { it > 0.0f } ?: defaults.globalSizeMultiplier,
            globalExpMultiplier = globalExpMultiplier.takeIf { it > 0.0 } ?: defaults.globalExpMultiplier,
            minLevel = minLevel.takeIf { it > 0 } ?: defaults.minLevel,
            maxLevel = maxLevel.takeIf { it > 0 } ?: defaults.maxLevel,
            tiers = safeTiers
        )
    }

    private fun mergeTierDefaults(defaults: Map<String, BossTier>, configured: Map<String, BossTier>): Map<String, BossTier> {
        val normalizedConfigured = configured.mapKeys { it.key.lowercase() }
        return (defaults.keys + normalizedConfigured.keys).associateWith { tierId ->
            val fallback = defaults[tierId] ?: BossTier(
                displayName = tierId.replaceFirstChar { it.uppercase() },
                glowColor = "aqua"
            )
            val tier = normalizedConfigured[tierId] ?: return@associateWith fallback

            tier.copy(
                glowColor = tier.glowColor ?: fallback.glowColor,
                ivValue = tier.ivValue.takeIf { it > 0 } ?: fallback.ivValue,
                evPerStat = tier.evPerStat.takeIf { it >= 0 } ?: fallback.evPerStat,
                sizeScale = tier.sizeScale.takeIf { it > 0.0f } ?: fallback.sizeScale,
                expScale = tier.expScale.takeIf { it > 0.0 } ?: fallback.expScale,
                baseStatScale = tier.baseStatScale?.takeIf { it > 0.0 } ?: fallback.baseStatScale,
                baseStatBonus = tier.baseStatBonus?.takeIf { it >= 0 } ?: fallback.baseStatBonus,
                baseStats = tier.baseStats ?: fallback.baseStats
            )
        }
    }
}
