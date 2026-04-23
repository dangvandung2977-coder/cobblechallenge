# Gameplay Mechanics

Trang nay mo ta co che chinh cua Cobblemon Alpha Boss.

## Dieu kien spawn

Khi Cobblemon spawn mot Pokemon entity, mod se kiem tra:

1. Config `enabled` co bat khong.
2. Pokemon co nam trong blacklist khong.
3. Pokemon co bi chan boi legendary, mythical hoac ultra beast filter khong.
4. Spawn chance cua species override hoac global co pass khong.

Neu hop le, Pokemon duoc chuyen thanh boss.

## Blacklist va bo loc

Mac dinh blacklist:

```json
["rattata", "pidgey"]
```

Mac dinh mod khong cho cac nhom nay thanh boss:

- Legendary
- Mythical
- Ultra Beast

Co the tat bo loc trong config neu muon cac Pokemon do co the thanh boss.

## Tag du lieu

Boss duoc danh dau bang scoreboard tag:

```text
cobbleboss_alpha
```

Tier duoc luu bang tag:

```text
cobbleboss_tier_alpha
cobbleboss_tier_elite
cobbleboss_tier_champion
cobbleboss_tier_mythic
```

Tag giup mod nhan lai boss khi entity reload va dam bao loot/EXP/capture handler hoat dong dung.

## Stat scaling

Boss duoc tang suc manh bang nhieu lop:

- Level cao hon party nguoi choi.
- IV max tat ca stat.
- EV phan bo vao tat ca stat hoac theo spread rieng trong config.
- Tier cao cong them level.
- Base stats duoc buff trong battle bang `baseStatScale`, `baseStatBonus` hoac `baseStats`.

Base stat buff duoc thuc hien bang battle-only form rieng cho boss. Khi battle sap start, mod tao/dang ky form rieng vao Showdown voi base stats da buff, gan form nay cho boss trong battle, roi restore sau khi battle ket thuc. Cach nay giu Pokemon thuong cung species khong bi buff theo.

Mod khong sua truc tiep cong thuc damage cua Cobblemon. Stat battle van di qua cong thuc chuan cua Cobblemon/Showdown, nen buff se on dinh va tuong thich hon.

## Glow mau rieng

Boss co `isGlowing = true`. Mau outline cua glow duoc dieu khien bang scoreboard team:

```text
alpha -> aqua
elite -> gold
champion -> red
mythic -> light_purple
```

Co the doi mau bang `tiers.<tier>.glowColor` trong config.

Ten hien thi cung chen ten mau glow:

```text
<displayName> <GlowColorName> <Species>
```

## Khong the bat boss

Boss bi chan capture o nhieu lop:

1. Khi Poke Ball hit boss, event bi cancel.
2. Catch rate cua boss bi ep ve `0`.
3. Ket qua capture cuoi cung bi ep fail neu co mod khac bypass buoc truoc.

Nguoi choi se nhan thong bao boss day Poke Ball ra.

## Loot

Khi boss faint trong battle hoac chet ngoai world, mod drop:

| Item | Ti le |
| --- | ---: |
| Nether Star | 100% |
| Rare Candy | 50% |

Sau khi drop, tag Alpha bi go de tranh drop lap lai.

## EXP bonus

Khi Pokemon cua nguoi choi nhan EXP tu battle ma doi thu da face la boss, EXP se duoc nhan theo multiplier:

```text
finalExpMultiplier = speciesOrGlobalExpMultiplier * tierExpScale
```

Vi du mac dinh:

- Boss Alpha thuong: `2.0x`.
- Boss Alpha Elite: `3.0x`.
- Boss Alpha Champion: `4.5x`.
- Boss Alpha Mythic: `6.0x`.
- Gyarados co override `2.5x`, nen Mythic Gyarados la `7.5x`.

## Spawn gan nguoi choi

Command spawn boss dat Pokemon tai vi tri gan nguoi choi:

```text
player position + (2, 0, 2)
```

Spawn tu nhien thi dung vi tri Cobblemon da spawn Pokemon.
