# Configuration

File config nam tai:

```text
config/cobbleboss.json
```

Mod se tu tao file nay khi server start lan dau.

## Cau hinh mac dinh

```json
{
  "enabled": true,
  "globalSpawnChance": 0.005,
  "globalLevelOffset": 10,
  "globalSizeMultiplier": 1.5,
  "globalExpMultiplier": 2.0,
  "minLevel": 10,
  "maxLevel": 100,
  "tiers": {
    "alpha": {
      "displayName": "Alpha",
      "weight": 65.0,
      "levelOffsetBonus": 0,
      "sizeScale": 1.0,
      "expScale": 1.0,
      "ivValue": 31,
      "evPerStat": 60,
      "evs": null,
      "glowColor": "aqua",
      "baseStatScale": 1.1,
      "baseStatBonus": 0,
      "baseStats": null
    },
    "elite": {
      "displayName": "Alpha Elite",
      "weight": 25.0,
      "levelOffsetBonus": 10,
      "sizeScale": 1.2,
      "expScale": 1.5,
      "ivValue": 31,
      "evPerStat": 75,
      "evs": null,
      "glowColor": "gold",
      "baseStatScale": 1.2,
      "baseStatBonus": 5,
      "baseStats": null
    },
    "champion": {
      "displayName": "Alpha Champion",
      "weight": 8.0,
      "levelOffsetBonus": 20,
      "sizeScale": 1.4,
      "expScale": 2.25,
      "ivValue": 31,
      "evPerStat": 85,
      "evs": null,
      "glowColor": "red",
      "baseStatScale": 1.35,
      "baseStatBonus": 10,
      "baseStats": null
    },
    "mythic": {
      "displayName": "Alpha Mythic",
      "weight": 2.0,
      "levelOffsetBonus": 35,
      "sizeScale": 1.65,
      "expScale": 3.0,
      "ivValue": 31,
      "evPerStat": 85,
      "evs": null,
      "glowColor": "light_purple",
      "baseStatScale": 1.55,
      "baseStatBonus": 20,
      "baseStats": null
    }
  },
  "exclusions": {
    "blacklist": ["rattata", "pidgey"],
    "excludeLegendary": true,
    "excludeMythical": true,
    "excludeUltraBeasts": true
  },
  "speciesOverrides": {
    "gyarados": {
      "sizeMultiplier": 1.8,
      "levelOffset": 15,
      "spawnChance": 0.02,
      "expMultiplier": 2.5,
      "tierWeights": {
        "alpha": 55.0,
        "elite": 30.0,
        "champion": 12.0,
        "mythic": 3.0
      }
    }
  }
}
```

## Field goc

| Field | Y nghia |
| --- | --- |
| `enabled` | Bat hoac tat toan bo he thong boss. |
| `globalSpawnChance` | Ti le Pokemon hoang da thanh boss. `0.005` = 0.5%. |
| `globalLevelOffset` | Level cong them dua tren Pokemon level cao nhat cua nguoi choi gan nhat. |
| `globalSizeMultiplier` | Scale co ban cua boss. |
| `globalExpMultiplier` | EXP co ban nhan them khi ha boss. |
| `minLevel` | Level thap nhat cua boss. |
| `maxLevel` | Level cao nhat cua boss. |
| `tiers` | Cau hinh cac cap boss. |
| `exclusions` | Bo loc Pokemon khong duoc thanh boss. |
| `speciesOverrides` | Override rieng theo species. |

## Species override

Moi key trong `speciesOverrides` la ten species viet thuong, vi du:

```json
{
  "charizard": {
    "sizeMultiplier": 1.9,
    "levelOffset": 20,
    "minLevel": 40,
    "maxLevel": 100,
    "spawnChance": 0.01,
    "expMultiplier": 3.0,
    "tierWeights": {
      "alpha": 40.0,
      "elite": 35.0,
      "champion": 20.0,
      "mythic": 5.0
    }
  }
}
```

Field nao khong khai bao thi se dung gia tri global.

## Ti le tier

Tier duoc chon theo weight. Vi du:

```json
{
  "alpha": 65.0,
  "elite": 25.0,
  "champion": 8.0,
  "mythic": 2.0
}
```

Tong la `100`, nen co nghia gan dung:

- Alpha: 65%
- Elite: 25%
- Champion: 8%
- Mythic: 2%

Weight khong bat buoc tong bang 100. Mod chi lay ti le tuong doi.

## EV theo stat

Mac dinh tier dung `evPerStat` de buff moi stat nhu nhau. Neu muon boss co build rieng, dat `evs` trong tier:

```json
{
  "mythic": {
    "displayName": "Alpha Mythic",
    "weight": 2.0,
    "levelOffsetBonus": 35,
    "sizeScale": 1.65,
    "expScale": 3.0,
    "ivValue": 31,
    "evPerStat": 85,
    "evs": {
      "hp": 252,
      "attack": 129,
      "special_attack": 129,
      "defence": 0,
      "special_defence": 0,
      "speed": 0
    },
    "glowColor": "light_purple"
  }
}
```

Key stat hop le:

```text
hp
attack
defence
special_attack
special_defence
speed
```

Neu tong EV vuot `510`, mod se scale xuong de van hop le.

## Base stat buff

Moi tier co the buff base stats rieng trong battle:

```json
{
  "champion": {
    "displayName": "Alpha Champion",
    "weight": 8.0,
    "levelOffsetBonus": 20,
    "sizeScale": 1.4,
    "expScale": 2.25,
    "ivValue": 31,
    "evPerStat": 85,
    "baseStatScale": 1.35,
    "baseStatBonus": 10,
    "baseStats": null,
    "glowColor": "red"
  }
}
```

Cong thuc:

```text
buffedBaseStat = round(originalBaseStat * baseStatScale) + baseStatBonus
```

Neu muon gan base stat tuyet doi cho mot tier, dung `baseStats`:

```json
{
  "mythic": {
    "baseStatScale": 1.55,
    "baseStatBonus": 20,
    "baseStats": {
      "hp": 220,
      "attack": 230,
      "defence": 180,
      "special_attack": 230,
      "special_defence": 180,
      "speed": 160
    }
  }
}
```

`baseStats` chi override nhung stat duoc khai bao. Stat khong khai bao van dung cong thuc scale/bonus. Base stat buff duoc ap dung qua battle-only form rieng, nen khong lam Pokemon thuong cung species manh len.

## Mau glow

`glowColor` dung ten mau Formatting cua Minecraft. Vi du:

```text
aqua
gold
red
light_purple
green
yellow
dark_red
dark_purple
white
```

Mau glow duoc ap bang scoreboard team, nen boss tier khac nhau se co vien glow khac nhau.

Ten hien thi cung chen ten mau:

```text
Alpha Elite Gold Gyarados
Alpha Mythic Light Purple Charizard
```
