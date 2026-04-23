# cobblemon-pack

This repository groups multiple independent Cobblemon/Fabric projects in one Git repo. The projects are kept separate and are not merged into one application.

## Projects

| Folder | Project | Stack | Run / Build |
| --- | --- | --- | --- |
| `cobblealerts-catchrate-bridge/` | CobbleAlerts patch project for nearby-spawn notification behavior | Java 21, Gradle, Fabric/Cobblemon | `cd cobblealerts-catchrate-bridge` then `gradle build` |
| `cobbleboss/` | Cobblemon Alpha Boss mod | Kotlin JVM 2.3.10, Gradle Kotlin DSL, Fabric Loom | `cd cobbleboss` then `.\gradlew.bat build` |
| `cobblemon-rank/` | Cobblemon Rank / Challenge mod | Java 21, Gradle, Fabric Loom, Architectury | `cd cobblemon-rank` then `.\gradlew.bat build` |
| `masterball-limit-addon/` | Master Ball usage limit addon | Java 21, Gradle, Fabric Loom | `cd masterball-limit-addon` then `gradle build` |

## Notes

- Each project keeps its own Gradle files, source tree, assets, and docs.
- This Git repo is source-only. Generated caches, build outputs, and binary JAR artifacts are ignored.
- `cobblealerts-catchrate-bridge/` depends on local JAR files that are not committed in this repo. To build it, restore these files locally:
  - `cobblealerts-catchrate-bridge/cobblealerts-1.0.0.jar`
  - `cobblealerts-catchrate-bridge/libs/Cobblemon-fabric-1.7.3+1.21.1.jar`
- `masterball-limit-addon/` and `cobblealerts-catchrate-bridge/` do not currently include a Gradle wrapper, so they need a local Gradle installation.

## Repository Layout

```text
my-repo/
  cobblealerts-catchrate-bridge/
  cobbleboss/
  cobblemon-rank/
  masterball-limit-addon/
  README.md
  .gitignore
```
