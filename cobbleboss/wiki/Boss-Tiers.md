# Boss Tiers

Boss tier quyet dinh ten hien thi, mau glow, level bonus, size bonus, EXP bonus, IV, EV va base stat buff cua boss.

## Tier mac dinh

| Tier id | Ten hien thi | Weight | Level bonus | Size scale | EXP scale | IV | EV moi stat | Base stat | Bonus | Glow |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| `alpha` | Alpha | 65 | +0 | 1.0x | 1.0x | 31 | 60 | 1.10x | +0 | aqua |
| `elite` | Alpha Elite | 25 | +10 | 1.2x | 1.5x | 31 | 75 | 1.20x | +5 | gold |
| `champion` | Alpha Champion | 8 | +20 | 1.4x | 2.25x | 31 | 85 | 1.35x | +10 | red |
| `mythic` | Alpha Mythic | 2 | +35 | 1.65x | 3.0x | 31 | 85 | 1.55x | +20 | light_purple |

## Cach tinh level

Boss lay level cao nhat trong party cua nguoi choi gan nhat trong ban kinh 64 block, sau do tinh:

```text
bossLevel = highestPartyLevel + speciesOrGlobalLevelOffset + tierLevelOffsetBonus
```

Ket qua duoc kep trong khoang:

```text
minLevel <= bossLevel <= maxLevel
```

Vi du mac dinh:

- Nguoi choi co Pokemon cao nhat level 45.
- `globalLevelOffset = 10`.
- Boss tier `elite` co `levelOffsetBonus = 10`.

Boss level se la:

```text
45 + 10 + 10 = 65
```

## Buff chi so

Moi boss duoc set:

- IV tat ca stat = `ivValue`.
- EV tat ca stat = `evPerStat`, hoac dung `evs` de chia EV rieng theo stat.
- Base stats trong battle duoc buff theo `baseStatScale` va `baseStatBonus`.

Mac dinh:

```text
IV: 31 moi stat
EV: Alpha 60, Elite 75, Champion/Mythic 85 moi stat
Base stat: Alpha 1.10x, Elite 1.20x + 5, Champion 1.35x + 10, Mythic 1.55x + 20
```

Cobblemon/Pokemon gioi han tong EV la `510`, nen `85 * 6 = 510` la muc buff full hop le cho tat ca stat. Neu config EV vuot tong `510`, mod se tu scale xuong.

Base stat buff duoc ap dung bang battle-only form rieng cho boss ngay truoc khi battle start. Form nay duoc dang ky vao Showdown voi base stats da buff, nen chi boss do manh hon, Pokemon thuong cung species khong bi buff theo.

Cong thuc base stat mac dinh:

```text
buffedBaseStat = round(originalBaseStat * baseStatScale) + baseStatBonus
```

Neu dat `baseStats` trong tier thi stat duoc khai bao se dung gia tri tuyet doi do.

## Size va ten boss

Scale cuoi cung:

```text
finalScale = speciesOrGlobalSizeMultiplier * tierSizeScale
```

Ten hien thi:

```text
<displayName> <GlowColorName> <Species>
```

Vi du:

```text
Alpha Elite Gold Gyarados
Alpha Mythic Light Purple Charizard
```

## Glow theo tier

Boss glowing outline co mau rieng theo tier:

```text
Alpha: aqua
Elite: gold
Champion: red
Mythic: light_purple
```

Mau nay duoc ap bang scoreboard team cua Minecraft.

## EXP thuong

EXP multiplier cuoi cung:

```text
finalExpMultiplier = speciesOrGlobalExpMultiplier * tierExpScale
```

Vi du voi Gyarados mac dinh:

```text
species expMultiplier = 2.5
mythic expScale = 3.0
final EXP = 7.5x
```

## Them tier moi

Co the them tier rieng trong config:

```json
{
  "apex": {
    "displayName": "Alpha Apex",
    "weight": 1.0,
    "levelOffsetBonus": 50,
    "sizeScale": 2.0,
    "expScale": 4.0,
    "ivValue": 31,
    "evPerStat": 85,
    "baseStatScale": 1.75,
    "baseStatBonus": 30,
    "glowColor": "dark_purple"
  }
}
```

Sau khi them tier, co the spawn thu cong:

```text
/alphaboss spawn gyarados apex
```
