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

Vao tran voi AI ngay lap tuc de test:

```text
/cobblerank bot test PLATINUM STANDARD_6V6
/cobblerank bot test PLATINUM STANDARD_DOUBLES_4v4
```

Namespace chuan moi la `/cobblerank`. Cac lenh cu `/combatrank` va `/rankbot` van duoc giu nhu alias de khong pha server cu. `/matchmake` van giu rieng cho queue/menu.
Bot fallback tu dong co the chay cho ca queue `Ranked` va `Unranked` neu khong tim thay nguoi that sau thoi gian fallback. `Ranked` co ELO giam theo config, con `Unranked` khong cong/tru ELO.

## 4. Config team pool

File config:

```text
config/cobblemonchallenge/rank-bots/config.json
```

Gimmick flags:

```json
{
  "rankBots": {
    "teams": {
      "enableTera": false,
      "enableMega": false,
      "enableZMove": false
    }
  }
}
```

Y nghia:

- `enableTera`: planner moi uu tien metadata Tera khi field nay bat.
- `enableMega`: planner moi uu tien metadata Mega Evolution khi field nay bat.
- `enableZMove`: planner moi uu tien metadata Z-Move khi field nay bat.
- Neu server/modpack khong co addon ho tro mechanic do, cu de `false`.
- Neu field JSON van ton tai khi config dang `false`, loader van luu metadata va validate co ban, nhung battle startup se bo qua.

## 5. Cau truc team khuyen dung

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

## 6. Team fields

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

## 7. Pokemon fields

Moi Pokemon nen co:

```json
{
  "species": "talonflame",
  "level": 50,
  "ability": "galewings",
  "nature": "jolly",
  "item": "cobblemon:sharp_beak",
  "role": "tailwind_lead",
  "tags": ["fire", "flying", "tailwind", "speed_control", "lead", "priority"],
  "moves": ["tailwind", "bravebird", "flareblitz", "protect"],
  "teraType": "flying",
  "canTerastallize": true,
  "zMove": "supersonicskystrike",
  "zCrystal": "flyiniumz",
  "canUseZMove": true,
  "megaStone": "",
  "canMegaEvolve": false,
  "gimmickPriority": 75,
  "evs": { "hp": 4, "atk": 252, "def": 0, "spa": 0, "spd": 0, "spe": 252 },
  "ivs": { "hp": 31, "atk": 31, "def": 31, "spa": 31, "spd": 31, "spe": 31 }
}
```

Quan trong:

- `species` khong duoc rong.
- Pokemon co form nen viet ro `species` + `form`, vi du `"species": "rotom", "form": "wash"`. Loader se ep ca form va visual aspects cua form do, nen Rotom-Wash se co `wash-appliance` khi nem ra battle. Neu datapack/custom model can aspect rieng, them field `aspects`, vi du `"aspects": ["wash-appliance"]`.
- Loader van tu normalize mot so alias cu cua Rotom nhu `rotomwash`, `rotomheat`, `rotomfrost`, `rotomfan`, `rotommow`, nhung team moi nen dung `species` + `form` cho de debug.
- `moves` khong duoc rong.
- Tong EV <= 510.
- Moi EV tu 0 den 252.
- Moi IV tu 0 den 31.
- `role` va `tags` nen viet ro vi planner doc hai field nay.
- `item` nen dung item id that trong registry, tot nhat co namespace va dau gach duoi, vi du `cobblemon:life_orb`, `cobblemon:rocky_helmet`, `cobblemon:sitrus_berry`, `cobblemon:focus_sash`, `minecraft:shield`. Loader co ho tro normalize nhieu id viet lien cu nhu `lifeorb`, `rockyhelmet`, `sitrusberry`, `focussash`, nhung id canonical de debug hon. Neu item khong ton tai, battle startup se bo qua held item do thay vi fail ca bot party.

### Optional gimmick fields

Cac field nay khong bat buoc. Team khong co Tera/Z-Move/Mega van hop le.

`teraType`
: Loai Tera mong muon, vi du `fire`, `water`, `ground`, `fairy`, `stellar`.

`canTerastallize`
: `true` neu Pokemon nay la ung vien Tera cua team. Neu `true` thi nen co `teraType`.

`zMove`
: Ten Z-Move metadata, vi du `supersonicskystrike`, `tectonicrage`.

`zCrystal`
: Crystal metadata, vi du `flyiniumz`, `groundiumz`.

`canUseZMove`
: `true` neu Pokemon nay la ung vien dung Z-Move. Neu `true` thi nen co `zMove` hoac `zCrystal`.

`megaStone`
: Mega stone metadata, vi du `lucarionite`, `garchompite`.

`canMegaEvolve`
: `true` neu Pokemon nay la ung vien Mega Evolution. Neu `true` thi nen co `megaStone`.

`gimmickPriority`
: So 0-1000. Planner dung so nay de uu tien Pokemon co gimmick lam win condition khi mechanic tuong ung duoc bat trong config.

Luu y quan trong:

- Neu `enableTera`, `enableMega`, hoac `enableZMove` dang `false`, cac field nay van duoc load va validate co ban nhung khong anh huong battle startup.
- Neu Cobblemon/server addon khong ho tro mechanic do, he thong chi luu metadata va bo qua khi spawn battle.
- Neu addon yeu cau item that de Mega/Z-Move, admin van nen set `item` dung voi addon, vi `megaStone` va `zCrystal` trong he thong nay la metadata cho bot/team planner.

## 8. `aiPlan` design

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

## 9. Tag nen dung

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

## 10. Cach planner hien tai dung strategy

Hien tai bot co "chien thuat truoc tran":

- Chon team theo rank/format/strength/weight.
- Phan biet singles va doubles.
- Reorder party truoc battle.
- Singles uu tien lead, pivot, hazard.
- Doubles Tailwind uu tien Tailwind setter + attacker/spread partner.
- Doubles Trick Room uu tien Trick Room setter + slow/bulky partner.
- `aiPlan.openerTags`, `aiPlan.archetype`, priorities va move rule tags da duoc doc de nhan dien archetype.
- Neu `enableTera`, `enableMega`, hoac `enableZMove` duoc bat, planner cong diem cho Pokemon co metadata gimmick va `gimmickPriority` cao, dac biet neu role/tag la `win_condition`, `setup`, `sweeper`, `cleanup`, hoac `late_game`.

Hien tai bot chua co "custom nao tung turn":

- Chua bat buoc turn 1 dung Tailwind.
- Chua bat buoc Fake Out dung target.
- Chua tu tinh damage/switch theo board state rieng.
- Chua override `StrongBattleAI.choose(...)`.
- Chua kich hoat Tera/Mega/Z-Move truc tiep neu addon yeu cau API rieng.

Schema `aiPlan` duoc thiet ke de buoc custom BattleAI sau nay co the dung truc tiep.

## 11. Mau VGC Tailwind Balance hoan chinh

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
      "item": "cobblemon:sharp_beak",
      "role": "tailwind_lead",
      "tags": ["fire", "flying", "tailwind", "speed_control", "lead", "priority"],
      "moves": ["tailwind", "bravebird", "flareblitz", "protect"],
      "teraType": "flying",
      "canTerastallize": true,
      "zMove": "supersonicskystrike",
      "zCrystal": "flyiniumz",
      "canUseZMove": true,
      "gimmickPriority": 70,
      "evs": { "hp": 4, "atk": 252, "def": 0, "spa": 0, "spd": 0, "spe": 252 },
      "ivs": { "hp": 31, "atk": 31, "def": 31, "spa": 31, "spd": 31, "spe": 31 }
    },
    {
      "species": "garchomp",
      "level": 50,
      "ability": "roughskin",
      "nature": "jolly",
      "item": "cobblemon:life_orb",
      "role": "spread_attacker",
      "tags": ["ground", "dragon", "spread", "attacker", "tailwind_partner"],
      "moves": ["earthquake", "dragonclaw", "rockslide", "protect"],
      "teraType": "ground",
      "canTerastallize": true,
      "gimmickPriority": 85,
      "evs": { "hp": 0, "atk": 252, "def": 0, "spa": 0, "spd": 4, "spe": 252 },
      "ivs": { "hp": 31, "atk": 31, "def": 31, "spa": 31, "spd": 31, "spe": 31 }
    },
    {
      "species": "rotom",
      "form": "wash",
      "aspects": ["wash-appliance"],
      "level": 50,
      "ability": "levitate",
      "nature": "modest",
      "item": "cobblemon:sitrus_berry",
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
      "item": "cobblemon:leftovers",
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
      "item": "cobblemon:focus_sash",
      "role": "fakeout_pressure",
      "tags": ["steel", "fighting", "fakeout", "priority", "lead", "attacker"],
      "moves": ["fakeout", "closecombat", "meteormash", "protect"],
      "megaStone": "lucarionite",
      "canMegaEvolve": true,
      "gimmickPriority": 90,
      "evs": { "hp": 0, "atk": 252, "def": 0, "spa": 0, "spd": 4, "spe": 252 },
      "ivs": { "hp": 31, "atk": 31, "def": 31, "spa": 31, "spd": 31, "spe": 31 }
    },
    {
      "species": "milotic",
      "level": 50,
      "ability": "competitive",
      "nature": "calm",
      "item": "cobblemon:leftovers",
      "role": "special_tank_cleanup",
      "tags": ["water", "bulky", "anti_intimidate", "late_game", "cleanup"],
      "moves": ["scald", "icebeam", "recover", "protect"],
      "evs": { "hp": 252, "atk": 0, "def": 68, "spa": 76, "spd": 108, "spe": 4 },
      "ivs": { "hp": 31, "atk": 0, "def": 31, "spa": 31, "spd": 31, "spe": 31 }
    }
  ]
}
```

## 12. Mau Trick Room nhanh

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

## 13. Loi thuong gap

- Sai JSON: thua dau phay cuoi object/list.
- Sai rank: dung `LEGEND`, khong phai `LEGENDARY`.
- Sai folder: doubles team dat trong `singles/`.
- Sai format: vi du `STANDARD_DOUBLES_6V6` phai dung chinh xac.
- Pokemon thieu `species`.
- Pokemon thieu `moves`.
- `item` sai id registry. Nen dung `cobblemon:life_orb` thay vi doan ten tu do; cac id viet lien pho bien van duoc normalize nhung khong nen dua vao khi tao team moi.
- Form viet gop vao species khong chuan. Nen dung `"species": "rotom", "form": "wash"` thay vi `rotomwash`. Neu model van ra base form, them dung aspect cua Cobblemon vao `aspects`, vi du Rotom-Wash la `["wash-appliance"]`, Rotom-Heat la `["heat-appliance"]`, Rotom-Frost la `["frost-appliance"]`, Rotom-Fan la `["fan-appliance"]`, Rotom-Mow la `["mow-appliance"]`.
- EV tong vuot 510.
- Mot stat EV vuot 252.
- IV nam ngoai 0 den 31.
- `estimatedStrength` nam ngoai 0 den 100.
- `difficultyWeight` <= 0.
- `teraType` sai type, vi du `wind` khong hop le.
- `canMegaEvolve` la `true` nhung thieu `megaStone`.
- `canUseZMove` la `true` nhung thieu ca `zMove` va `zCrystal`.
- `gimmickPriority` nam ngoai 0 den 1000.
- Move/tag viet khong dong nhat, vi du luc thi `trick_room`, luc thi `trickroom`. Planner co normalize co ban, nhung admin nen thong nhat.
