# Troubleshooting

## Server crash: DefaultLanguageAdapter cannot access private constructor

Loi mau:

```text
DefaultLanguageAdapter cannot access a member of class com.example.cobbleboss.CobbleBossMod with modifiers "private"
```

Nguyen nhan:

- Mod dung Kotlin `object` lam entrypoint.
- Fabric dang co gang load bang Java default adapter.

Fix hien tai:

```json
{
  "adapter": "kotlin",
  "value": "com.example.cobbleboss.CobbleBossMod"
}
```

Dam bao server co `fabric-language-kotlin` trong thu muc `mods/`.

## Server bao thieu fabric-language-kotlin

Them Fabric Language Kotlin vao server. Mod bat buoc can dependency nay vi code viet bang Kotlin.

## Config khong thay field moi

Neu file `config/cobbleboss.json` da ton tai tu ban cu, restart server mot lan. Mod se ghi lai config va bo sung default con thieu.

Neu van bi loi, co the:

1. Stop server.
2. Backup `config/cobbleboss.json`.
3. Xoa file config cu.
4. Start server de tao config moi.
5. Copy lai cac gia tri tuy chinh tu backup.

## Boss qua manh

Giam cac field sau:

```json
{
  "globalLevelOffset": 5,
  "globalExpMultiplier": 1.5,
  "tiers": {
    "elite": {
      "levelOffsetBonus": 5,
      "sizeScale": 1.1,
      "expScale": 1.25,
      "ivValue": 31,
      "evPerStat": 60
    }
  }
}
```

Can luu y: tong EV hop le la `510`. Neu dung `evs` hoac `evPerStat` lam tong vuot `510`, code hien tai se scale xuong de khong vuot gioi han hop le.

## Glow khong dung mau

Mau glow dung scoreboard team. Hay kiem tra:

- `glowColor` co phai ten mau Minecraft hop le khong.
- Boss co tag `cobbleboss_alpha` khong.
- Mod khac co dang dua entity vao scoreboard team khac khong.

Mau hop le vi du:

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

## Boss spawn qua nhieu

Giam `globalSpawnChance`.

```json
{
  "globalSpawnChance": 0.001
}
```

`0.001` tuong duong 0.1%.

## Boss spawn qua it

Tang `globalSpawnChance`.

```json
{
  "globalSpawnChance": 0.01
}
```

`0.01` tuong duong 1%.

Dung command nay de test ngay:

```text
/alphaboss spawn gyarados mythic
```

## Rare Candy khong roi

Rare Candy chi co ti le 50%. Ngoai ra server can co item id:

```text
cobblemon:rare_candy
```

Neu Cobblemon doi item id trong phien ban moi, can cap nhat code loot.

## Boss van bi bat

Kiem tra server co dung jar moi khong. Boss capture bi chan qua cac event:

- `THROWN_POKEBALL_HIT`
- `POKEMON_CATCH_RATE`
- `POKE_BALL_CAPTURE_CALCULATED`

Neu mot mod khac thay doi capture flow qua cach rieng, co the can them compatibility handler.
