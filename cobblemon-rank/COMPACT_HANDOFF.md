# Compact Handoff

## Current State

- Workspace: `D:\codex\pokemon\challenge`
- Artifact: `cobblemonchallenge-fabric-2.3.0.jar`
- This is a source reconstruction from bytecode, not the original source.

## Completed

- Phase 1: Inventoried the JAR.
- Extracted original classes/resources into `_recovery/original_jar`.
- Identified Fabric metadata, mixin config, access widener, entrypoint, and package layout.
- Confirmed the known crash target is `LeadPokemonMenuProvider.setupPokemonRepresentation(...)`
  calling removed Cobblemon API `Pokemon.getDisplayName()`.
- Phase 2: Remapped the intermediary mod JAR to Yarn named with Tiny Remapper plus the local
  Minecraft `1.21.1` intermediary classpath.
- Decompiled the named JAR with CFR into `_recovery/decompiled_named_cp`.
- Found 49 reconstructed Java files.
- Cobblemon `1.7.3` source shows `Pokemon.getDisplayName(showTitle: Boolean = false)` only exposes
  `getDisplayName(boolean)` to Java; patch old no-arg calls to `getDisplayName(false)`.
- Phase 3: Created Gradle/Fabric project files and copied sources/resources to `src/main`.
- Generated Gradle wrapper `8.14`.
- Updated `fabric.mod.json` lower bounds for Cobblemon `1.7.3` compatibility.
- Phase 4: Cleaned decompiler generics, config loader try/finally output, bad `CallSite` inference,
  raw collection types, and duplicate local variable names.
- Phase 5: Patched Cobblemon `1.7.3` display-name compatibility in
  `LeadPokemonMenuProvider.getPokemonDisplayName(Pokemon)`.
- Retargeted active switch-position mixin to Cobblemon `1.7.3`'s current synthetic method and
  removed stale `SecondCallerMixin` from the active mixin config.
- Verified `.\gradlew.bat build` succeeds.
- Built mod jar: `build/libs/cobblemonchallenge-fabric-2.3.0.jar`.

## Next

- Optional runtime test on a Minecraft `1.21.1` Fabric server/client with Cobblemon `1.7.3`.
- Watch the remaining Mixin AP warning around the Cobblemon/Kotlin synthetic switch target; it
  compiles but should be validated in game.
