# Rank Bot Team Config Guide

Huong dan nay dung de admin tu tao team bot ranked bang JSON. Muc tieu la moi team co:

- Team build rieng.
- Lead/opener rieng.
- Gameplan rieng.
- `aiPlan` rieng de sau nay custom BattleAI co the phan ung theo tung turn.

Hien tai `aiPlan` da duoc load vao `BotTeam` va dang anh huong den strategy planner truoc tran, dac biet la opener/lead. Move va switch trong tran van do Cobblemon `StrongBattleAI` xu ly cho den khi custom BattleAI duoc gan vao battle actor.

## 1. Thu muc team

Root:

```text
config/cobblemonchallenge/rank-bots/teams/
```

Cau truc:

```text
teams/
  singles/
    bronze/
    silver/
    gold/
    platinum/
    diamond/
    master/
    legend/
  doubles/
    bronze/
    silver/
    gold/
    platinum/
    diamond/
    master/
    legend/
```

Moi team la 1 file JSON rieng.

Vi du:

```text
teams/singles/gold/gold-balance-001.json
teams/singles/gold/gold-hyper-offense-002.json
teams/doubles/gold/gold-vgc-tailwind-balance-001.json
teams/doubles/gold/gold-vgc-trickroom-002.json
```

## 2. Format dung voi folder

`singles/` chi dung:

```text
STANDARD_6V6
STANDARD_5V5
STANDARD_4V4
STANDARD_3V3
STANDARD_2V2
STANDARD_1V1
```

`doubles/` chi dung:

```text
STANDARD_DOUBLES_6V6
STANDARD_DOUBLES_5V5
STANDARD_DOUBLES_4v4
STANDARD_DOUBLES_3v3
STANDARD_DOUBLES_2v2
STANDARD_DOUBLES_1v1
```

Sai folder hoac sai format thi file bi skip va log warning, server khong crash.

## 3. Lenh admin

Sau khi sua file JSON:

```text
/cobblerank team reload
/cobblerank team validate
```

Kiem tra team:

```text
/cobblerank team list GOLD
/cobblerank team info gold-vgc-tailwind-balance-001
/cobblerank team picktest GOLD STANDARD_DOUBLES_6V6 NORMAL
```

Namespace chuan moi la `/cobblerank`. Cac lenh cu `/combatrank` va `/rankbot` van duoc giu nhu alias de khong pha server cu. `/matchmake` van giu rieng cho queue/menu.

## 4. Cau truc team khuyen dung

```json
{
  "id": "gold-vgc-tailwind-balance-001",
  "rank": "GOLD",
  "format": "STANDARD_DOUBLES_6V6",
  "competitive": true,
  "estimatedStrength": 72,
  "difficultyWeight": 90,
  "minDifficultyMode": "NORMAL",
  "strategyTags": ["doubles", "vgc", "tailwind", "balance", "speed_control", "spread", "protect"],
  "preferredLeadTags": ["tailwind", "speed_control", "fakeout", "lead"],
  "winPlan": {
    "primary": "Set Tailwind early, pressure both slots with spread damage, then clean late game.",
    "earlyGame": ["tailwind", "fakeout", "lead_pressure", "protect"],
    "midGame": ["spread_damage", "pivot", "force_switch"],
    "lateGame": ["priority_cleanup", "fast_cleanup"]
  },
  "aiPlan": {
    "archetype": "TAILWIND_BALANCE",
    "battleStyle": "TEMPO",
    "openerTags": ["tailwind", "fakeout", "spread_attacker"],
    "earlyTurnPriorities": ["SET_TAILWIND", "FAKE_OUT_SUPPORT", "AVOID_EARLY_KO"],
    "midGamePriorities": ["SPREAD_DAMAGE", "FOCUS_LOW_HP_TARGET", "PIVOT_BAD_MATCHUP"],
    "lateGamePriorities": ["PRESERVE_WIN_CONDITION", "PRIORITY_CLEANUP"],
    "preserveRoles": ["tailwind_lead", "late_game", "win_condition"],
    "moveRules": {
      "moveWeights": {
        "tailwind": 180,
        "fakeout": 150,
        "protect": 70,
        "spread_damage": 120,
        "ko_move": 180,
        "super_effective": 100,
        "pivot": 80
      },
      "earlySetupMoves": ["tailwind"],
      "spreadMoves": ["earthquake", "rockslide", "dazzlinggleam", "heatwave"],
      "priorityMoves": ["fakeout", "extremespeed", "iceshard"]
    },
    "targetRules": {
      "preferKoTarget": true,
      "preferLowHpTarget": true,
      "focusFireInDoubles": true,
      "avoidImmuneTargets": true
    },
    "switchRules": {
      "allowStrategicSwitching": true,
      "switchOutBelowHpPercent": 25,
      "preserveBelowHpPercent": 35,
      "switchOutTags": ["bad_matchup", "threatened"]
    },
    "protectRules": {
      "useProtectInDoubles": true,
      "protectBelowHpPercent": 35,
      "protectKeySetupPartner": true,
      "punishExpectedDoubleTarget": true
    }
  },
  "pokemon": []
}
```

## 5. Team fields

`id`
: Ten duy nhat cua team. Nen co rank + style + so thu tu.

`rank`
: `BRONZE`, `SILVER`, `GOLD`, `PLATINUM`, `DIAMOND`, `MASTER`, `LEGEND`.

`format`
: Format tran. Phai khop folder `singles` hoac `doubles`.

`competitive`
: `true` neu team duoc dung cho ranked bot nghiem tuc.

`estimatedStrength`
: Do manh 0-100. Dung de loc team theo rank.

`difficultyWeight`
: Team weight cao se de duoc pick hon trong candidate pool.

`minDifficultyMode`
: `EASY`, `NORMAL`, `HARD`, `ALWAYS_HARD`.

`strategyTags`
: Tag tong quan de service/planner hieu style team.

`preferredLeadTags`
: Tag de chon lead/opener. Field nay dang co tac dung ngay.

`winPlan`
: Mo ta gameplan theo phase. Planner co doc tag trong `earlyGame`, `midGame`, `lateGame`.

`aiPlan`
: Thiet ke nao rieng cua team. Field nay da duoc load va dang duoc planner doc cho opener. Cac rule move/switch la schema chuan cho custom BattleAI turn-by-turn.

## 6. Pokemon fields

Moi Pokemon nen co:

```json
{
  "species": "talonflame",
  "level": 50,
  "ability": "galewings",
  "nature": "jolly",
  "item": "sharpbeak",
  "role": "tailwind_lead",
  "tags": ["fire", "flying", "tailwind", "speed_control", "lead", "priority"],
  "moves": ["tailwind", "bravebird", "flareblitz", "protect"],
  "evs": { "hp": 4, "atk": 252, "def": 0, "spa": 0, "spd": 0, "spe": 252 },
  "ivs": { "hp": 31, "atk": 31, "def": 31, "spa": 31, "spd": 31, "spe": 31 }
}
```

Quan trong:

- `species` khong duoc rong.
- `moves` khong duoc rong.
- Tong EV <= 510.
- Moi EV tu 0 den 252.
- Moi IV tu 0 den 31.
- `role` va `tags` nen viet ro vi planner doc hai field nay.

## 7. `aiPlan` design

### `archetype`

Dung de noi team thuoc kieu nao. Nen dung mot trong cac gia tri:

```text
SINGLES_BALANCE
SINGLES_HYPER_OFFENSE
SINGLES_BULKY_OFFENSE
SINGLES_STALL
TAILWIND_BALANCE
TAILWIND_OFFENSE
TRICK_ROOM
RAIN_OFFENSE
SUN_OFFENSE
GOODSTUFF
```

### `battleStyle`

Tinh cach danh:

```text
TEMPO
AGGRESSIVE
BULKY
CONTROL
SETUP
ANTI_META
```

### `openerTags`

Tag uu tien khi xep lead/opener. Field nay dang co tac dung ngay.

Vi du Tailwind:

```json
"openerTags": ["tailwind", "fakeout", "spread_attacker"]
```

Vi du Trick Room:

```json
"openerTags": ["trickroom", "fakeout", "redirection", "slow_attacker"]
```

### Phase priorities

`earlyTurnPriorities`, `midGamePriorities`, `lateGamePriorities` la danh sach y do danh theo giai do tran.

Nen dung cac token:

```text
SET_TAILWIND
SET_TRICK_ROOM
FAKE_OUT_SUPPORT
REDIRECT_SETUP
SPREAD_DAMAGE
FOCUS_LOW_HP_TARGET
PIVOT_BAD_MATCHUP
PROTECT_LOW_HP
PRESERVE_WIN_CONDITION
PRIORITY_CLEANUP
AVOID_EARLY_KO
```

### `preserveRoles`

Vai tro can giu song neu co the:

```json
"preserveRoles": ["win_condition", "late_game", "trickroom_setter"]
```

### `moveRules.moveWeights`

Dung de custom BattleAI cham diem move sau nay. Nen de weight cang cao neu move cang quan trong voi gameplan.

```json
"moveWeights": {
  "tailwind": 180,
  "fakeout": 150,
  "protect": 70,
  "spread_damage": 120,
  "ko_move": 180,
  "super_effective": 100
}
```

### `moveRules.earlySetupMoves`

Move nen uu tien dau tran:

```json
"earlySetupMoves": ["tailwind"]
```

Trick Room:

```json
"earlySetupMoves": ["trickroom"]
```

### `moveRules.spreadMoves`

Move danh nhieu target trong doubles:

```json
"spreadMoves": ["earthquake", "rockslide", "heatwave", "dazzlinggleam"]
```

### `moveRules.priorityMoves`

Move uu tien hoac cleanup:

```json
"priorityMoves": ["fakeout", "extremespeed", "iceshard", "suckerpunch"]
```

### `targetRules`

```json
"targetRules": {
  "preferKoTarget": true,
  "preferLowHpTarget": true,
  "focusFireInDoubles": true,
  "avoidImmuneTargets": true
}
```

Y nghia:

- `preferKoTarget`: uu tien target co the bi ha.
- `preferLowHpTarget`: uu tien target mau thap.
- `focusFireInDoubles`: 2 Pokemon cung tap trung 1 slot neu can.
- `avoidImmuneTargets`: tranh move vo nghia vao target mien nhiem.

### `switchRules`

```json
"switchRules": {
  "allowStrategicSwitching": true,
  "switchOutBelowHpPercent": 25,
  "preserveBelowHpPercent": 35,
  "switchOutTags": ["bad_matchup", "threatened"]
}
```

Y nghia:

- Cho phep custom AI switch khi matchup xau.
- Switch neu HP qua thap.
- Giu Pokemon quan trong neu no gan chet.

### `protectRules`

```json
"protectRules": {
  "useProtectInDoubles": true,
  "protectBelowHpPercent": 35,
  "protectKeySetupPartner": true,
  "punishExpectedDoubleTarget": true
}
```

Y nghia:

- Doubles nen biet Protect.
- Protect khi HP thap.
- Protect de cau turn Tailwind/Trick Room.
- Protect neu co kha nang bi double-target.

## 8. Tag nen dung

Singles:

```text
lead
pivot
hazard
pressure
wall_break
setup
win_condition
priority
cleanup
bulky
status
stall
revenge_killer
```

Doubles/VGC:

```text
doubles
vgc
tailwind
trickroom
trick_room
speed_control
fakeout
redirection
follow_me
rage_powder
spread
support
bulky
slow
attacker
protect
priority
cleanup
win_condition
```

Move names nen viet lien:

```text
tailwind
trickroom
fakeout
followme
ragepowder
protect
wideguard
quickguard
voltswitch
uturn
partingshot
rockslide
earthquake
dazzlinggleam
heatwave
```

## 9. Cach planner hien tai dung strategy

Hien tai bot co "chien thuat truoc tran":

- Chon team theo rank/format/strength/weight.
- Phan biet singles va doubles.
- Reorder party truoc battle.
- Singles uu tien lead, pivot, hazard.
- Doubles Tailwind uu tien Tailwind setter + attacker/spread partner.
- Doubles Trick Room uu tien Trick Room setter + slow/bulky partner.
- `aiPlan.openerTags`, `aiPlan.archetype`, priorities va move rule tags da duoc doc de nhan dien archetype.

Hien tai bot chua co "custom nao tung turn":

- Chua bat buoc turn 1 dung Tailwind.
- Chua bat buoc Fake Out dung target.
- Chua tu tinh damage/switch theo board state rieng.
- Chua override `StrongBattleAI.choose(...)`.

Schema `aiPlan` duoc thiet ke de buoc custom BattleAI sau nay co the dung truc tiep.

## 10. Mau VGC Tailwind Balance hoan chinh

Dat file:

```text
config/cobblemonchallenge/rank-bots/teams/doubles/gold/gold-vgc-tailwind-balance-001.json
```

```json
{
  "id": "gold-vgc-tailwind-balance-001",
  "rank": "GOLD",
  "format": "STANDARD_DOUBLES_6V6",
  "competitive": true,
  "estimatedStrength": 72,
  "difficultyWeight": 90,
  "minDifficultyMode": "NORMAL",
  "strategyTags": ["doubles", "vgc", "tailwind", "balance", "speed_control", "spread", "protect"],
  "preferredLeadTags": ["tailwind", "speed_control", "fakeout", "lead"],
  "winPlan": {
    "primary": "Set Tailwind early, pressure both slots with spread damage, then clean with priority or fast attackers.",
    "earlyGame": ["tailwind", "fakeout", "lead_pressure", "protect"],
    "midGame": ["spread_damage", "pivot", "force_switch"],
    "lateGame": ["priority_cleanup", "fast_cleanup"]
  },
  "aiPlan": {
    "archetype": "TAILWIND_BALANCE",
    "battleStyle": "TEMPO",
    "openerTags": ["tailwind", "fakeout", "spread_attacker"],
    "earlyTurnPriorities": ["SET_TAILWIND", "FAKE_OUT_SUPPORT", "AVOID_EARLY_KO"],
    "midGamePriorities": ["SPREAD_DAMAGE", "FOCUS_LOW_HP_TARGET", "PIVOT_BAD_MATCHUP"],
    "lateGamePriorities": ["PRESERVE_WIN_CONDITION", "PRIORITY_CLEANUP"],
    "preserveRoles": ["tailwind_lead", "late_game", "win_condition"],
    "moveRules": {
      "moveWeights": {
        "tailwind": 180,
        "fakeout": 150,
        "protect": 70,
        "spread_damage": 120,
        "ko_move": 180,
        "super_effective": 100,
        "pivot": 80
      },
      "earlySetupMoves": ["tailwind"],
      "spreadMoves": ["earthquake", "rockslide", "dazzlinggleam"],
      "priorityMoves": ["fakeout", "extremespeed"]
    },
    "targetRules": {
      "preferKoTarget": true,
      "preferLowHpTarget": true,
      "focusFireInDoubles": true,
      "avoidImmuneTargets": true
    },
    "switchRules": {
      "allowStrategicSwitching": true,
      "switchOutBelowHpPercent": 25,
      "preserveBelowHpPercent": 35,
      "switchOutTags": ["bad_matchup", "threatened"]
    },
    "protectRules": {
      "useProtectInDoubles": true,
      "protectBelowHpPercent": 35,
      "protectKeySetupPartner": true,
      "punishExpectedDoubleTarget": true
    }
  },
  "pokemon": [
    {
      "species": "talonflame",
      "level": 50,
      "ability": "galewings",
      "nature": "jolly",
      "item": "sharpbeak",
      "role": "tailwind_lead",
      "tags": ["fire", "flying", "tailwind", "speed_control", "lead", "priority"],
      "moves": ["tailwind", "bravebird", "flareblitz", "protect"],
      "evs": { "hp": 4, "atk": 252, "def": 0, "spa": 0, "spd": 0, "spe": 252 },
      "ivs": { "hp": 31, "atk": 31, "def": 31, "spa": 31, "spd": 31, "spe": 31 }
    },
    {
      "species": "garchomp",
      "level": 50,
      "ability": "roughskin",
      "nature": "jolly",
      "item": "lifeorb",
      "role": "spread_attacker",
      "tags": ["ground", "dragon", "spread", "attacker", "tailwind_partner"],
      "moves": ["earthquake", "dragonclaw", "rockslide", "protect"],
      "evs": { "hp": 0, "atk": 252, "def": 0, "spa": 0, "spd": 4, "spe": 252 },
      "ivs": { "hp": 31, "atk": 31, "def": 31, "spa": 31, "spd": 31, "spe": 31 }
    },
    {
      "species": "rotomwash",
      "level": 50,
      "ability": "levitate",
      "nature": "modest",
      "item": "sitrusberry",
      "role": "bulky_pivot",
      "tags": ["water", "electric", "pivot", "bulky", "ground_immune"],
      "moves": ["hydropump", "thunderbolt", "voltswitch", "protect"],
      "evs": { "hp": 252, "atk": 0, "def": 76, "spa": 116, "spd": 4, "spe": 60 },
      "ivs": { "hp": 31, "atk": 0, "def": 31, "spa": 31, "spd": 31, "spe": 31 }
    },
    {
      "species": "togekiss",
      "level": 50,
      "ability": "serenegrace",
      "nature": "bold",
      "item": "leftovers",
      "role": "redirection_support",
      "tags": ["fairy", "flying", "support", "follow_me", "bulky", "ground_immune"],
      "moves": ["airslash", "dazzlinggleam", "followme", "protect"],
      "evs": { "hp": 252, "atk": 0, "def": 156, "spa": 4, "spd": 92, "spe": 4 },
      "ivs": { "hp": 31, "atk": 0, "def": 31, "spa": 31, "spd": 31, "spe": 31 }
    },
    {
      "species": "lucario",
      "level": 50,
      "ability": "innerfocus",
      "nature": "jolly",
      "item": "focussash",
      "role": "fakeout_pressure",
      "tags": ["steel", "fighting", "fakeout", "priority", "lead", "attacker"],
      "moves": ["fakeout", "closecombat", "meteormash", "protect"],
      "evs": { "hp": 0, "atk": 252, "def": 0, "spa": 0, "spd": 4, "spe": 252 },
      "ivs": { "hp": 31, "atk": 31, "def": 31, "spa": 31, "spd": 31, "spe": 31 }
    },
    {
      "species": "milotic",
      "level": 50,
      "ability": "competitive",
      "nature": "calm",
      "item": "leftovers",
      "role": "special_tank_cleanup",
      "tags": ["water", "bulky", "anti_intimidate", "late_game", "cleanup"],
      "moves": ["scald", "icebeam", "recover", "protect"],
      "evs": { "hp": 252, "atk": 0, "def": 68, "spa": 76, "spd": 108, "spe": 4 },
      "ivs": { "hp": 31, "atk": 0, "def": 31, "spa": 31, "spd": 31, "spe": 31 }
    }
  ]
}
```

## 11. Mau Trick Room nhanh

Core y tuong:

```json
"strategyTags": ["doubles", "vgc", "trickroom", "bulky", "control"],
"preferredLeadTags": ["trickroom", "fakeout", "redirection", "slow_attacker"],
"aiPlan": {
  "archetype": "TRICK_ROOM",
  "battleStyle": "CONTROL",
  "openerTags": ["trickroom", "redirection", "fakeout", "slow_attacker"],
  "earlyTurnPriorities": ["SET_TRICK_ROOM", "REDIRECT_SETUP", "FAKE_OUT_SUPPORT"],
  "midGamePriorities": ["SPREAD_DAMAGE", "FOCUS_LOW_HP_TARGET"],
  "lateGamePriorities": ["PRESERVE_WIN_CONDITION"],
  "preserveRoles": ["trickroom_setter", "slow_attacker", "win_condition"],
  "moveRules": {
    "moveWeights": {
      "trickroom": 190,
      "fakeout": 140,
      "followme": 130,
      "protect": 80,
      "spread_damage": 120
    },
    "earlySetupMoves": ["trickroom"],
    "spreadMoves": ["rockslide", "earthquake", "heatwave"],
    "priorityMoves": ["fakeout"]
  }
}
```

Pokemon nen co:

- Setter: `role`: `trickroom_setter`, tag `trickroom`, move `trickroom`.
- Support: tag `fakeout` hoac `redirection`.
- Attacker: tag `slow`, `bulky`, `spread`, EV speed thap.

## 12. Loi thuong gap

- Sai JSON: thua dau phay cuoi object/list.
- Sai rank: dung `LEGEND`, khong phai `LEGENDARY`.
- Sai folder: doubles team dat trong `singles/`.
- Sai format: vi du `STANDARD_DOUBLES_6V6` phai dung chinh xac.
- Pokemon thieu `species`.
- Pokemon thieu `moves`.
- EV tong vuot 510.
- Mot stat EV vuot 252.
- IV nam ngoai 0 den 31.
- `estimatedStrength` nam ngoai 0 den 100.
- `difficultyWeight` <= 0.
- Move/tag viet khong dong nhat, vi du luc thi `trick_room`, luc thi `trickroom`. Planner co normalize co ban, nhung admin nen thong nhat.
