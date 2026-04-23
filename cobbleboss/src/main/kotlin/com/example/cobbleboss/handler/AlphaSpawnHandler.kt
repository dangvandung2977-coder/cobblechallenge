package com.example.cobbleboss.handler

import com.cobblemon.mod.common.Cobblemon
import com.cobblemon.mod.common.api.Priority
import com.cobblemon.mod.common.api.events.CobblemonEvents
import com.cobblemon.mod.common.api.pokemon.stats.Stat
import com.cobblemon.mod.common.api.pokemon.stats.Stats
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon
import com.cobblemon.mod.common.battles.runner.ShowdownService
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity
import com.cobblemon.mod.common.pokemon.EVs
import com.cobblemon.mod.common.pokemon.FormData
import com.cobblemon.mod.common.pokemon.IVs
import com.cobblemon.mod.common.pokemon.Pokemon
import com.cobblemon.mod.common.pokemon.Species
import com.example.cobbleboss.CobbleBossMod
import com.example.cobbleboss.config.AlphaProfile
import com.example.cobbleboss.config.BossSettings
import com.example.cobbleboss.config.BossTier
import com.example.cobbleboss.config.BossConfig
import com.example.cobbleboss.config.defaultBossTiers
import com.google.gson.Gson
import net.minecraft.entity.attribute.EntityAttributes
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.text.Text
import net.minecraft.util.Formatting
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.random.Random

object AlphaSpawnHandler {
    const val ALPHA_TAG = "cobbleboss_alpha"
    const val TIER_TAG_PREFIX = "cobbleboss_tier_"
    const val DEFAULT_TIER_ID = "alpha"
    
    var forceNextSpawnAlpha = false 

    private val showdownGson = Gson()
    private val bossBattleForms = mutableMapOf<String, FormData>()
    private val registeredShowdownSpecies = mutableSetOf<String>()
    private val formBaseStatsField by lazy {
        FormData::class.java.getDeclaredField("_baseStats").apply {
            isAccessible = true
        }
    }

    fun register() {
        // Intercept entity spawn
        CobblemonEvents.POKEMON_ENTITY_SPAWN.subscribe(Priority.NORMAL) { event ->
            val entity = event.entity
            val pokemon = entity.pokemon
            val settings = BossConfig.settings

            // Only care if config is enabled
            if (!settings.enabled) return@subscribe

            // Already marked as alpha? Let's just enforce visuals in case of reload
            if (entity.commandTags.contains(ALPHA_TAG)) {
                applyBossStats(entity.pokemon, getTier(entity))
                enforceVisuals(entity)
                return@subscribe
            }

            // Check Universal Eligibility
            if (!isEligible(pokemon, settings)) return@subscribe
            
            val speciesName = pokemon.species.name.lowercase()
            val profile = settings.speciesOverrides[speciesName]
            
            // Check force flag first
            if (forceNextSpawnAlpha) {
                forceNextSpawnAlpha = false
                makeAlpha(entity, profile)
                return@subscribe
            }

            // Universal probability check
            val chance = profile?.spawnChance ?: settings.globalSpawnChance
            if (Random.nextDouble() <= chance) {
                makeAlpha(entity, profile)
            }
        }

        CobblemonEvents.BATTLE_STARTED_PRE.subscribe(Priority.NORMAL) { event ->
            event.battle.actors
                .flatMap { it.pokemonList }
                .forEach(::applyBattleBaseStatBuff)
        }
    }

    private fun isEligible(pokemon: Pokemon, settings: BossSettings): Boolean {
        val exclusions = settings.exclusions
        val speciesName = pokemon.species.name.lowercase()
        
        // 1. Check blacklist
        if (exclusions.blacklist.contains(speciesName)) return false
        
        // 2. Check labels for specific tiers if configured to exclude them
        try {
            val labels = pokemon.form.labels
            if (exclusions.excludeLegendary && labels.contains("legendary")) return false
            if (exclusions.excludeMythical && labels.contains("mythical")) return false
            if (exclusions.excludeUltraBeasts && labels.contains("ultra-beast")) return false
        } catch (e: Exception) {
            // Failsafe if Cobblemon API for labels changes drastically, we default to eligible 
            // since this is just an optional filter.
        }
        
        return true
    }

    fun makeAlpha(entity: PokemonEntity, profile: AlphaProfile? = null, tierIdOverride: String? = null) {
        val world = entity.world
        if (world.isClient) return

        val pokemon = entity.pokemon
        val settings = BossConfig.settings
        
        // Use profile overrides or fallback to globals
        val usedProfile = profile ?: settings.speciesOverrides[pokemon.species.name.lowercase()]
        val (tierId, tier) = selectTier(settings, usedProfile, tierIdOverride)
        val offset = (usedProfile?.levelOffset ?: settings.globalLevelOffset) + tier.levelOffsetBonus
        val minLvl = usedProfile?.minLevel ?: settings.minLevel
        val maxLvl = usedProfile?.maxLevel ?: settings.maxLevel
        
        // Mark as alpha securely using scoreboard tags (persists across unloads)
        entity.addCommandTag(ALPHA_TAG)
        setTierTag(entity, tierId)

        // 1. Calculate and set Level based on nearest player
        val nearestPlayer = world.getClosestPlayer(entity.x, entity.y, entity.z, 64.0, false) as? ServerPlayerEntity
        var maxPartyLevel = 1
        
        if (nearestPlayer != null) {
            val party = Cobblemon.storage.getParty(nearestPlayer)
            var highest = 1
            for (p in party) {
                if (p.level > highest) {
                    highest = p.level
                }
            }
            maxPartyLevel = highest
        }

        val targetLevel = (maxPartyLevel + offset).coerceIn(minLvl, maxLvl)
            
        pokemon.level = targetLevel
        applyBossStats(pokemon, tier)
        
        // Heal up since setting level changes max health
        pokemon.heal()

        // 2. Set visuals
        enforceVisuals(entity)

        CobbleBossMod.logger.info("Spawned ${tier.displayName} ${pokemon.species.name} at level $targetLevel (Nearest Player Max Lv: $maxPartyLevel) at ${entity.blockPos}")
    }

    private fun enforceVisuals(entity: PokemonEntity) {
        val speciesName = entity.pokemon.species.name.replaceFirstChar { it.uppercase() }
        val settings = BossConfig.settings
        val profile = settings.speciesOverrides[speciesName.lowercase()]
        val tier = getTier(entity)
        val scale = (profile?.sizeMultiplier ?: settings.globalSizeMultiplier) * tier.sizeScale

        // Custom display name
        val color = getGlowColor(tier)
        val colorLabel = formatGlowColorLabel(getGlowColorName(tier))
        entity.customName = Text.literal("${tier.displayName} $colorLabel $speciesName").formatted(color, Formatting.BOLD, Formatting.ITALIC)
        entity.isCustomNameVisible = true

        // Scale multiplier
        entity.getAttributeInstance(EntityAttributes.GENERIC_SCALE)?.baseValue = scale.toDouble()
        
        // Glowing effect for polish. Team color controls the outline color client-side.
        applyGlowTeam(entity, getTierId(entity), tier, color)
        entity.isGlowing = true
    }

    fun getTier(entity: PokemonEntity): BossTier = getTier(getTierId(entity))

    fun getTier(tierId: String): BossTier {
        val tiers = safeTiers(BossConfig.settings)
        return tiers[tierId.lowercase()] ?: tiers[DEFAULT_TIER_ID] ?: defaultBossTiers().getValue(DEFAULT_TIER_ID)
    }

    fun getTierId(entity: PokemonEntity): String {
        return entity.commandTags
            .firstOrNull { it.startsWith(TIER_TAG_PREFIX) }
            ?.removePrefix(TIER_TAG_PREFIX)
            ?.lowercase()
            ?: DEFAULT_TIER_ID
    }

    fun getExpMultiplier(entity: PokemonEntity): Double {
        val pokemon = entity.pokemon
        val settings = BossConfig.settings
        val profile = settings.speciesOverrides[pokemon.species.name.lowercase()]
        val baseMultiplier = profile?.expMultiplier ?: settings.globalExpMultiplier
        return baseMultiplier * getTier(entity).expScale
    }

    fun isKnownTier(tierId: String): Boolean = safeTiers(BossConfig.settings).containsKey(tierId.lowercase())

    private fun selectTier(settings: BossSettings, profile: AlphaProfile?, tierIdOverride: String?): Pair<String, BossTier> {
        val tiers = safeTiers(settings)
        val requestedTier = tierIdOverride?.lowercase()
        if (requestedTier != null && tiers.containsKey(requestedTier)) {
            return requestedTier to tiers.getValue(requestedTier)
        }

        val weights = profile?.tierWeights?.takeIf { it.isNotEmpty() }
            ?: tiers.mapValues { it.value.weight }
        val weightedTiers = weights
            .mapKeys { it.key.lowercase() }
            .filter { (tierId, weight) -> weight > 0.0 && tiers.containsKey(tierId) }

        val totalWeight = weightedTiers.values.sum()
        if (totalWeight <= 0.0) {
            return DEFAULT_TIER_ID to getTier(DEFAULT_TIER_ID)
        }

        var roll = Random.nextDouble(totalWeight)
        for ((tierId, weight) in weightedTiers) {
            roll -= weight
            if (roll <= 0.0) {
                return tierId to tiers.getValue(tierId)
            }
        }

        val fallbackId = weightedTiers.keys.first()
        return fallbackId to tiers.getValue(fallbackId)
    }

    private fun safeTiers(settings: BossSettings): Map<String, BossTier> {
        val defaults = defaultBossTiers()
        val configured = settings.tiers.takeIf { it.isNotEmpty() } ?: return defaults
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

    private fun setTierTag(entity: PokemonEntity, tierId: String) {
        entity.commandTags
            .filter { it.startsWith(TIER_TAG_PREFIX) }
            .forEach(entity::removeCommandTag)
        entity.addCommandTag("$TIER_TAG_PREFIX$tierId")
    }

    private fun applyBossStats(pokemon: Pokemon, tier: BossTier) {
        val ivValue = tier.ivValue.coerceIn(0, IVs.MAX_VALUE)
        val evs = calculateEvs(tier)

        Stats.PERMANENT.forEach { stat ->
            pokemon.setIV(stat, ivValue)
        }

        Stats.PERMANENT.forEach { stat ->
            pokemon.setEV(stat, 0)
        }

        Stats.PERMANENT.forEach { stat ->
            pokemon.setEV(stat, evs[stat] ?: 0)
        }
    }

    private fun applyBattleBaseStatBuff(battlePokemon: BattlePokemon) {
        val entity = getBossEntity(battlePokemon) ?: return
        val tierId = getTierId(entity)
        val tier = getTier(tierId)
        if (!hasBaseStatBuff(tier)) return

        val pokemon = battlePokemon.effectedPokemon
        val originalForm = pokemon.form
        val originalAbility = pokemon.ability
        val originalForcedAspects = pokemon.forcedAspects
        val boostedBaseStats = calculateBattleBaseStats(pokemon, tier)
        val bossForm = getOrCreateBossBattleForm(pokemon.species, originalForm, tierId, tier, boostedBaseStats)
        val formAspect = bossForm.aspects.firstOrNull()

        if (formAspect != null) {
            pokemon.forcedAspects = pokemon.forcedAspects + formAspect
        }
        pokemon.form = bossForm
        pokemon.updateAbility(originalAbility)
        pokemon.heal()

        battlePokemon.postBattlePokemonOperations.add { endedBattlePokemon ->
            val endedPokemon = endedBattlePokemon.effectedPokemon
            if (endedPokemon === pokemon) {
                endedPokemon.forcedAspects = originalForcedAspects
            }
            if (endedPokemon.form == bossForm) {
                endedPokemon.form = originalForm
            }
            endedPokemon.updateAbility(originalAbility)
        }

        CobbleBossMod.logger.info(
            "Applied base stat buff to ${tier.displayName} ${pokemon.species.name}: ${formatBaseStatsForLog(boostedBaseStats)}"
        )
    }

    private fun getBossEntity(battlePokemon: BattlePokemon): PokemonEntity? {
        return listOfNotNull(battlePokemon.originalPokemon.entity, battlePokemon.effectedPokemon.entity)
            .firstOrNull { it.commandTags.contains(ALPHA_TAG) }
    }

    private fun hasBaseStatBuff(tier: BossTier): Boolean {
        return effectiveBaseStatScale(tier) != 1.0 ||
            effectiveBaseStatBonus(tier) != 0 ||
            !tier.baseStats.isNullOrEmpty()
    }

    private fun calculateBattleBaseStats(pokemon: Pokemon, tier: BossTier): Map<Stat, Int> {
        val scale = effectiveBaseStatScale(tier)
        val bonus = effectiveBaseStatBonus(tier)

        return Stats.PERMANENT.associateWith { stat ->
            val configuredValue = tier.baseStats
                ?.entries
                ?.firstOrNull { (key, _) -> statFromConfigKey(key) == stat }
                ?.value

            configuredValue?.coerceIn(MIN_BASE_STAT, MAX_BASE_STAT)
                ?: (((pokemon.form.baseStats[stat] ?: pokemon.species.baseStats[stat] ?: MIN_BASE_STAT) * scale).roundToInt() + bonus)
                    .coerceIn(MIN_BASE_STAT, MAX_BASE_STAT)
        }
    }

    private fun getOrCreateBossBattleForm(
        species: Species,
        sourceForm: FormData,
        tierId: String,
        tier: BossTier,
        baseStats: Map<Stat, Int>
    ): FormData {
        val fingerprint = baseStatsFingerprint(baseStats)
        val sourceFormId = sourceForm.formOnlyShowdownId()
        val cacheKey = "${species.resourceIdentifier}|$sourceFormId|${tierId.lowercase()}|$fingerprint"
        bossBattleForms[cacheKey]?.let { return it }

        val safeTierId = tierId.lowercase().filter { it.isLetterOrDigit() }.ifEmpty { DEFAULT_TIER_ID }
        val formName = "CobbleBoss ${sourceFormId.replaceFirstChar { it.uppercase() }} ${safeTierId.replaceFirstChar { it.uppercase() }} $fingerprint"
        species.forms.firstOrNull { it.name == formName }?.let { existing ->
            bossBattleForms[cacheKey] = existing
            registerShowdownBossSpecies(species, sourceForm, existing, baseStats)
            return existing
        }

        val form = FormData(formName)
        setFormBaseStats(form, baseStats)
        form.aspects = mutableListOf("cobbleboss_${sourceFormId}_${safeTierId}_$fingerprint")
        form.initialize(species)
        species.forms.add(form)

        bossBattleForms[cacheKey] = form
        registerShowdownBossSpecies(species, sourceForm, form, baseStats)
        CobbleBossMod.logger.info("Created battle-only form ${form.showdownId()} for ${tier.displayName}")
        return form
    }

    private fun setFormBaseStats(form: FormData, baseStats: Map<Stat, Int>) {
        formBaseStatsField.set(form, baseStats.toMutableMap())
    }

    private fun registerShowdownBossSpecies(
        species: Species,
        sourceForm: FormData,
        form: FormData,
        baseStats: Map<Stat, Int>
    ) {
        val showdownName = "${createShowdownName(species)}-${form.name}"
        val key = normalizeShowdownKey(showdownName)
        if (!registeredShowdownSpecies.add(key)) return

        val maleRatio = sourceForm.maleRatio
        val gender = when (maleRatio) {
            0.0f -> "F"
            1.0f -> "M"
            -1.0f, 1.125f -> "N"
            else -> null
        }
        val genderRatio = if (gender == null) {
            mapOf("maleRatio" to maleRatio, "femaleRation" to (1.0f - maleRatio))
        } else {
            null
        }

        val data = ShowdownBossSpecies(
            num = species.nationalPokedexNumber,
            name = showdownName,
            baseSpecies = createShowdownName(species),
            forme = form.name,
            otherFormes = emptyList(),
            formeOrder = emptyList(),
            abilities = mapOf(
                "0" to "No Ability",
                "1" to "No Ability",
                "H" to "No Ability",
                "S" to "No Ability"
            ),
            types = sourceForm.types.map { it.name },
            preevo = null,
            evos = if (sourceForm.evolutions.isEmpty()) emptyList() else listOf(""),
            nfe = sourceForm.evolutions.isNotEmpty(),
            eggGroups = emptyList(),
            gender = gender,
            genderRatio = genderRatio,
            baseStats = showdownBaseStats(baseStats),
            heightm = sourceForm.height / 10.0f,
            weightkg = sourceForm.weight / 10.0f,
            maxHP = if (species.showdownId() == "shedinja") 1 else null,
            canGigantamax = sourceForm.gigantamaxMove?.name,
            cannotDynamax = sourceForm.dynamaxBlocked,
            requiredMove = sourceForm.requiredMove,
            requiredItem = sourceForm.requiredItem,
            requiredItems = sourceForm.requiredItems
        )

        ShowdownService.service.sendRegistryData(mapOf(key to showdownGson.toJson(data)), "species")
    }

    private fun createShowdownName(species: Species): String {
        return if (species.resourceIdentifier.namespace == Cobblemon.MODID) {
            species.name
        } else {
            "${species.resourceIdentifier.namespace}:${species.name}"
        }
    }

    private fun showdownBaseStats(baseStats: Map<Stat, Int>): Map<String, Int> = mapOf(
        "hp" to (baseStats[Stats.HP] ?: MIN_BASE_STAT),
        "atk" to (baseStats[Stats.ATTACK] ?: MIN_BASE_STAT),
        "def" to (baseStats[Stats.DEFENCE] ?: MIN_BASE_STAT),
        "spa" to (baseStats[Stats.SPECIAL_ATTACK] ?: MIN_BASE_STAT),
        "spd" to (baseStats[Stats.SPECIAL_DEFENCE] ?: MIN_BASE_STAT),
        "spe" to (baseStats[Stats.SPEED] ?: MIN_BASE_STAT)
    )

    private fun baseStatsFingerprint(baseStats: Map<Stat, Int>): String {
        val raw = Stats.PERMANENT.joinToString("|") { stat -> "${stat.showdownId}:${baseStats[stat] ?: MIN_BASE_STAT}" }
        return Integer.toHexString(raw.hashCode()).takeLast(8)
    }

    private fun normalizeShowdownKey(name: String): String {
        return name.lowercase().filter { it in 'a'..'z' || it in '0'..'9' }
    }

    private fun formatBaseStatsForLog(baseStats: Map<Stat, Int>): String {
        return showdownBaseStats(baseStats).entries.joinToString(", ") { (stat, value) -> "$stat=$value" }
    }

    private fun calculateEvs(tier: BossTier): Map<Stat, Int> {
        val desired = if (tier.evs.isNullOrEmpty()) {
            Stats.PERMANENT.associateWith { tier.evPerStat.coerceIn(0, EVs.MAX_STAT_VALUE) }
        } else {
            Stats.PERMANENT.associateWith { stat ->
                tier.evs.entries
                    .firstOrNull { (key, _) -> statFromConfigKey(key) == stat }
                    ?.value
                    ?.coerceIn(0, EVs.MAX_STAT_VALUE)
                    ?: 0
            }
        }

        val total = desired.values.sum()
        if (total <= EVs.MAX_TOTAL_VALUE) {
            return desired
        }

        val scale = EVs.MAX_TOTAL_VALUE.toDouble() / total
        val scaled = desired.mapValues { (_, value) -> floor(value * scale).toInt().coerceIn(0, EVs.MAX_STAT_VALUE) }.toMutableMap()
        var remaining = EVs.MAX_TOTAL_VALUE - scaled.values.sum()

        while (remaining > 0) {
            val target = Stats.PERMANENT
                .filter { stat -> (scaled[stat] ?: 0) < (desired[stat] ?: 0) && (scaled[stat] ?: 0) < EVs.MAX_STAT_VALUE }
                .maxByOrNull { stat -> (desired[stat] ?: 0) - (scaled[stat] ?: 0) }
                ?: break

            scaled[target] = (scaled[target] ?: 0) + 1
            remaining--
        }

        return scaled
    }

    private fun statFromConfigKey(key: String): Stat? {
        return when (key.lowercase().replace("-", "_").replace(" ", "_")) {
            "hp" -> Stats.HP
            "atk", "attack" -> Stats.ATTACK
            "def", "defense", "defence" -> Stats.DEFENCE
            "spa", "sp_atk", "special_attack", "specialattack" -> Stats.SPECIAL_ATTACK
            "spd", "sp_def", "special_defense", "special_defence", "specialdefense", "specialdefence" -> Stats.SPECIAL_DEFENCE
            "spe", "speed" -> Stats.SPEED
            else -> null
        }
    }

    private fun getGlowColor(tier: BossTier): Formatting {
        return getGlowColorName(tier)
            .let(Formatting::byName)
            ?.takeIf { it.isColor }
            ?: Formatting.AQUA
    }

    private fun getGlowColorName(tier: BossTier): String {
        val normalized = tier.glowColor
            ?.trim()
            ?.lowercase()
            ?.replace("-", "_")
            ?.replace(" ", "_")

        return normalized
            ?.takeIf { Formatting.byName(it)?.isColor == true }
            ?: "aqua"
    }

    private fun formatGlowColorLabel(colorName: String): String {
        return colorName
            .split("_")
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
    }

    private fun effectiveBaseStatScale(tier: BossTier): Double {
        return tier.baseStatScale?.takeIf { it > 0.0 } ?: 1.0
    }

    private fun effectiveBaseStatBonus(tier: BossTier): Int {
        return tier.baseStatBonus?.takeIf { it >= 0 } ?: 0
    }

    private fun applyGlowTeam(entity: PokemonEntity, tierId: String, tier: BossTier, color: Formatting) {
        val scoreboard = entity.server?.scoreboard ?: return
        val scoreHolderName = entity.nameForScoreboard
        val teamName = "cboss_${tierId.lowercase().filter { it.isLetterOrDigit() }}".take(MAX_TEAM_NAME_LENGTH)
        val team = scoreboard.getTeam(teamName) ?: scoreboard.addTeam(teamName).also {
            it.displayName = Text.literal(tier.displayName)
        }

        if (team.color != color) {
            team.color = color
        }

        val currentTeam = scoreboard.getScoreHolderTeam(scoreHolderName)
        if (currentTeam != null && currentTeam.name != team.name && currentTeam.name.startsWith("cboss_")) {
            scoreboard.removeScoreHolderFromTeam(scoreHolderName, currentTeam)
        }

        if (scoreboard.getScoreHolderTeam(scoreHolderName)?.name != team.name) {
            scoreboard.addScoreHolderToTeam(scoreHolderName, team)
        }
    }

    private const val MAX_TEAM_NAME_LENGTH = 16
    private const val MIN_BASE_STAT = 1
    private const val MAX_BASE_STAT = 999

    private data class ShowdownBossSpecies(
        val num: Int,
        val name: String,
        val baseSpecies: String,
        val forme: String,
        val otherFormes: List<String>,
        val formeOrder: List<String>,
        val abilities: Map<String, String>,
        val types: List<String>,
        val preevo: String?,
        val evos: List<String>,
        val nfe: Boolean,
        val eggGroups: List<String>,
        val gender: String?,
        val genderRatio: Map<String, Float>?,
        val baseStats: Map<String, Int>,
        val heightm: Float,
        val weightkg: Float,
        val maxHP: Int?,
        val canGigantamax: String?,
        val cannotDynamax: Boolean,
        val requiredMove: String?,
        val requiredItem: String?,
        val requiredItems: List<String>?
    )
}
