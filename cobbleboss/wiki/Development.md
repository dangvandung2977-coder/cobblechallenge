# Development

Trang nay danh cho nguoi sua code hoac build mod.

## Cau truc project

```text
src/main/kotlin/com/example/cobbleboss/
  CobbleBossMod.kt
  command/
    AlphaCommand.kt
  config/
    BossConfig.kt
  handler/
    AlphaSpawnHandler.kt
    AlphaCaptureHandler.kt
    AlphaExperienceHandler.kt
    AlphaLootHandler.kt
src/main/resources/
  fabric.mod.json
```

## Build

Tren Windows:

```powershell
.\gradlew.bat build
```

Output:

```text
build/libs/cobbleboss-1.0.0.jar
```

## File quan trong

| File | Vai tro |
| --- | --- |
| `CobbleBossMod.kt` | Entrypoint, load config va register handlers. |
| `BossConfig.kt` | Data class config, tier default va load/save JSON. |
| `AlphaSpawnHandler.kt` | Spawn boss, tinh level, set tier, set IV/EV, visual. |
| `AlphaCaptureHandler.kt` | Chan bat boss bang Poke Ball. |
| `AlphaExperienceHandler.kt` | Nhan EXP thuong khi ha boss. |
| `AlphaLootHandler.kt` | Drop loot khi boss faint hoac chet. |
| `AlphaCommand.kt` | Command `/alphaboss`. |

## Event Cobblemon dang dung

| Event | Muc dich |
| --- | --- |
| `POKEMON_ENTITY_SPAWN` | Chuyen Pokemon spawn tu nhien thanh boss. |
| `THROWN_POKEBALL_HIT` | Chan capture khi Poke Ball hit boss. |
| `POKEMON_CATCH_RATE` | Ep catch rate ve 0. |
| `POKE_BALL_CAPTURE_CALCULATED` | Ep ket qua capture fail. |
| `POKEMON_FAINTED` | Drop loot va danh dau EXP khi boss faint trong battle. |
| `EXPERIENCE_GAINED_EVENT_PRE` | Nhan EXP truoc khi ap dung vao Pokemon. |
| `BATTLE_VICTORY` | Don cache boss EXP sau battle. |
| `BATTLE_FLED` | Don cache boss EXP khi battle bi flee. |

## Quy tac stat

Cobblemon tinh stat bang cong thuc chuan dua tren:

- Base stat cua species/form.
- Level.
- IV.
- EV.
- Nature.

Vi vay mod set theo tier:

```text
IV = tier.ivValue
EV = tier.evPerStat moi stat hoac tier.evs theo tung stat
```

Neu dung `evPerStat = 85`, tong EV:

```text
85 * 6 = 510
```

Day la gioi han hop le cua Cobblemon/Pokemon, nen khong can hack cong thuc damage. Neu tong EV config vuot `510`, code scale lai trong `AlphaSpawnHandler.calculateEvs()`.

## Glow color

Glow outline duoc doi mau bang scoreboard team trong:

```text
AlphaSpawnHandler.applyGlowTeam()
```

`glowColor` duoc parse bang `Formatting.byName()`.

## Them tier moi trong code

Tier mac dinh nam trong:

```text
BossConfig.kt -> defaultBossTiers()
```

Moi tier co cac field:

```kotlin
BossTier(
    displayName = "Alpha Apex",
    weight = 1.0,
    levelOffsetBonus = 50,
    sizeScale = 2.0f,
    expScale = 4.0,
    ivValue = 31,
    evPerStat = 85,
    glowColor = "dark_purple"
)
```

## Them loot moi

Loot hien tai nam trong:

```text
AlphaLootHandler.kt -> dropLoot()
```

Co the them item bang registry id:

```kotlin
Registries.ITEM.get(Identifier.of("minecraft", "diamond"))
```

Sau khi sua, build lai bang:

```powershell
.\gradlew.bat build
```
