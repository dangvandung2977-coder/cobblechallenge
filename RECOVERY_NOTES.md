# Cobblemon Challenge Source Recovery Notes

This project is a reconstructed source tree built from `cobblemonchallenge-fabric-2.3.0.jar`.
It is not a byte-for-byte restoration of the original authoring source. Decompiled, inferred,
and compatibility-patched sections are marked where practical.

## Phase 1 - Artifact Inventory

- Source artifact: `cobblemonchallenge-fabric-2.3.0.jar`
- Mod id: `cobblemonchallenge`
- Version in metadata: `2.3.0`
- Entrypoint: `com.turtlehoarder.cobblemonchallenge.fabric.CobblemonChallengeFabric`
- Minecraft target in metadata: `~1.21.1`
- Fabric Loader in build manifest: `0.16.5`
- Loom in build manifest: `1.7.435`
- Java in `fabric.mod.json`: `>=17`; mixin compatibility level: `JAVA_21`
- Packaged resources recovered:
  - `fabric.mod.json`
  - `mixins.cobblemon-challenge-common.json`
  - `common-common-refmap.json`
  - `cobblemonchallenge.accesswidener`
  - `pack.mcmeta`
  - `icon.png`
- Class packages recovered:
  - `com.turtlehoarder.cobblemonchallenge.common`
  - `com.turtlehoarder.cobblemonchallenge.common.battle`
  - `com.turtlehoarder.cobblemonchallenge.common.command`
  - `com.turtlehoarder.cobblemonchallenge.common.economy`
  - `com.turtlehoarder.cobblemonchallenge.common.event`
  - `com.turtlehoarder.cobblemonchallenge.common.gui`
  - `com.turtlehoarder.cobblemonchallenge.common.matchmaking`
  - `com.turtlehoarder.cobblemonchallenge.common.mixins`
  - `com.turtlehoarder.cobblemonchallenge.common.rank`
  - `com.turtlehoarder.cobblemonchallenge.common.util`
  - `com.turtlehoarder.cobblemonchallenge.fabric`
  - `com.turtlehoarder.cobblemonchallenge.fabric.config`

## Known Compatibility Patch Target

The original bytecode calls `com.cobblemon.mod.common.pokemon.Pokemon.getDisplayName()`.
Cobblemon `1.7.3` no longer provides that method, causing a `NoSuchMethodError` from
`LeadPokemonMenuProvider.setupPokemonRepresentation(...)`. The reconstructed source must replace
that call with a Cobblemon `1.7.3` compatible display-name path.

## Phase 2 - Remap and Decompile

- Downloaded CFR `0.152` into `_recovery/tools/cfr-0.152.jar`.
- Performed an initial raw decompile into `_recovery/decompiled`; this preserved intermediary
  Minecraft names such as `class_1799`.
- Remapped the mod JAR from `intermediary` to Yarn `named` using Tiny Remapper and the local
  Minecraft `1.21.1` intermediary jar as classpath.
- Named remapped JAR: `_recovery/cobblemonchallenge-named-cp.jar`
- Main decompile used for source recovery: `_recovery/decompiled_named_cp`
- CFR produced 49 Java source files. These are reconstructed sources and still require cleanup.
- Remaining unmapped calls observed after named remap:
  - `PokemonEntity.method_5476()` in `ChallengeEventHandler`
  - `CobblemonItems.POKE_BALL.method_8389()` in `LeadPokemonMenuProvider`
- Cobblemon `1.7.3` source confirms the Java-compatible replacement for the removed no-arg
  `Pokemon.getDisplayName()` is `Pokemon.getDisplayName(false)`.

## Phase 3 - Gradle/Fabric Project Reconstruction

- Copied named decompiled Java sources into `src/main/java`.
- Copied recovered resources into `src/main/resources`.
- Added a single-module Fabric Loom Gradle project:
  - `settings.gradle`
  - `build.gradle`
  - `gradle.properties`
  - Gradle wrapper generated with Gradle `8.14`
- Build dependencies target:
  - Minecraft `1.21.1`
  - Yarn `1.21.1+build.3`
  - Fabric Loader `0.17.2`
  - Fabric API `0.116.7+1.21.1`
  - Fabric Language Kotlin `1.13.6+kotlin.2.2.20`
  - Architectury Fabric `13.0.8`
  - Cobblemon Fabric `1.7.3+1.21.1`
- Adjusted recovered `fabric.mod.json` dependency constraints for Cobblemon `1.7.3` compatibility:
  - `fabricloader >=0.17.2`
  - `fabric-api >=0.116.6+1.21.1`
  - `cobblemon >=1.7.3+1.21.1`
  - `java >=21`

The dependency metadata changes are inferred/rebuilt compatibility work. The original JAR metadata
declared older lower bounds.

## Phase 4 - Decompiled Source Cleanup

The named CFR output was cleaned enough to compile as maintainable Java source:

- Removed decompiler-inserted `(Object)` casts that broke generic APIs such as `ItemStack#set`.
- Converted lore collections from `ArrayList<MutableText>` to `ArrayList<Text>` where required by
  `LoreComponent`.
- Rebuilt malformed try/finally decompiler output in config loaders as normal try-with-resources:
  - `ArenaMatchManager.loadConfig()`
  - `CombatRankFileConfig.loadConfig()`
- Repaired inferred generic types:
  - `ChallengeEventHandler` battle participants
  - `FakePartyAccessor` remaining party-slot set
- Repaired bad decompiler inference in `CombatRankFileConfig` rank-map serializers where CFR
  reconstructed `String` values as `CallSite`.
- Repaired a duplicate decompiler variable name in `ChallengeCommand.sendChallenge(...)`.
- Marked the Cobblemon/Kotlin synthetic second switch mixin as `remap=false` so the Mixin annotation
  processor does not try to remap non-Minecraft synthetic targets.

## Phase 5 - Cobblemon 1.7.3 Patch and Build Verification

- Added an explicit rebuilt compatibility helper in
  `LeadPokemonMenuProvider.getPokemonDisplayName(Pokemon)`.
- Replaced old Java calls to removed `Pokemon.getDisplayName()` with `Pokemon.getDisplayName(false)`
  through that helper.
- Replaced the remaining unmapped `CobblemonItems.POKE_BALL.method_8389()` calls with direct
  `CobblemonItems.POKE_BALL` item stack construction.
- Replaced remaining unmapped `PokemonEntity.method_5476()` with `PokemonEntity.getDisplayName()`.
- Retargeted `CallerMixin` to Cobblemon `1.7.3`'s current
  `SwitchInstruction.invoke$lambda$0$1(...)` synthetic method.
- Removed stale `SecondCallerMixin` from the active mixin config because Cobblemon `1.7.3` no
  longer contains `SwitchInstruction$Companion$createEntitySwitch$1`. The recovered source remains
  in the tree and is marked `@Pseudo`.
- Verified with `.\gradlew.bat build`.
- Build result: success.
- Built artifacts:
  - `build/libs/cobblemonchallenge-fabric-2.3.0.jar`
  - `build/libs/cobblemonchallenge-fabric-2.3.0-sources.jar`

Remaining compiler warning:

- Mixin annotation processing cannot fully resolve `CallerMixin`'s Cobblemon/Kotlin synthetic target
  on the named compile classpath because the annotation intentionally uses intermediary descriptors
  for runtime compatibility. The build succeeds, and this should be runtime-tested against the exact
  server mod set.
