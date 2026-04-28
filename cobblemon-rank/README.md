# Cobblemon Challenge

## Manual Bot Teams

Ranked bot teams are loaded from JSON files in:

```text
config/cobblemonchallenge/rank-bots/teams/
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

The mod creates the folder structure automatically. On first load it also creates one-team-per-file examples such as `singles/bronze/bronze-balanced-001.json`, `singles/gold/gold-balanced-001.json`, `doubles/bronze/bronze-tailwind-001.json`, and `doubles/gold/gold-trickroom-002.json` when they are missing. Existing admin files are not overwritten unless `overwriteExampleTeams` is enabled in `config/cobblemonchallenge/rank-bots/config.json`.

Admins can add, edit, or remove team JSON files while the server is running, then use:

```text
/cobblerank team reload
/cobblerank team validate
/cobblerank team list LEGEND
/cobblerank team info legend-brutal-001
/cobblerank team picktest LEGEND STANDARD_6V6 ALWAYS_HARD
/cobblerank bot test PLATINUM STANDARD_6V6
```

`/cobblerank` is the main command namespace for rank, rewards, admin rank tools, and bot team tools. Legacy `/combatrank` and `/rankbot` commands remain as aliases, while `/matchmake` stays separate for queue/menu actions.

`/cobblerank bot test <rank> <format>` starts a ranked bot trainer immediately for admins, bypassing matchmaking wait time. Normal matchmaking still prioritizes PvP first; if no opponent is found, bot fallback can run for both Ranked and Unranked queues. Ranked bot battles use reduced ELO rules, while Unranked bot battles never change ELO.

Each team file uses one team object. Put singles formats like `STANDARD_6V6` under `singles/<rank>/`, and doubles formats like `STANDARD_DOUBLES_6V6` under `doubles/<rank>/`. Files placed in the wrong group are skipped with a warning. Important fields:

```json
{
  "id": "legend-brutal-001",
  "rank": "LEGEND",
  "format": "STANDARD_6V6",
  "competitive": true,
  "estimatedStrength": 95,
  "difficultyWeight": 100,
  "minDifficultyMode": "ALWAYS_HARD",
  "strategyTags": ["balance", "pivot", "setup", "priority"],
  "preferredLeadTags": ["pivot", "lead"],
  "winPlan": {
    "primary": "Use pivoting and pressure to create a late-game sweep.",
    "earlyGame": ["lead_pressure", "pivot"],
    "midGame": ["wall_break", "force_switch"],
    "lateGame": ["setup_sweeper", "priority_cleanup"]
  },
  "pokemon": [
    {
      "species": "garchomp",
      "level": 50,
      "ability": "roughskin",
      "nature": "jolly",
      "item": "cobblemon:rocky_helmet",
      "role": "physical_sweeper",
      "tags": ["ground", "dragon", "setup", "win_condition"],
      "moves": ["earthquake", "dragonclaw", "swordsdance", "protect"],
      "teraType": "ground",
      "canTerastallize": true,
      "megaStone": "garchompite",
      "canMegaEvolve": true,
      "zMove": "tectonicrage",
      "zCrystal": "groundiumz",
      "canUseZMove": true,
      "gimmickPriority": 90,
      "evs": { "hp": 0, "atk": 252, "def": 0, "spa": 0, "spd": 4, "spe": 252 },
      "ivs": { "hp": 31, "atk": 31, "def": 31, "spa": 31, "spd": 31, "spe": 31 }
    }
  ]
}
```

`estimatedStrength` is a 0-100 admin estimate used as a minimum quality filter for each rank. Defaults are BRONZE 40, SILVER 50, GOLD 65, PLATINUM 72, DIAMOND 80, MASTER 88, LEGEND 92. `difficultyWeight` controls preference after filtering: higher weight teams are more likely to be selected from the top candidate pool.

Use real Minecraft/Cobblemon item ids for `item`, preferably with namespace and underscores, such as `cobblemon:life_orb`, `cobblemon:rocky_helmet`, `cobblemon:sitrus_berry`, or `minecraft:shield`. The loader accepts many compact legacy ids like `lifeorb`, `rockyhelmet`, `sitrusberry`, and `focussash`, but canonical ids are easier to debug. Pokemon forms should be written with a base `species` plus `form`, for example `"species": "rotom", "form": "wash"`. The loader also forces that form's Cobblemon visual aspects, so Rotom-Wash gets `wash-appliance` before it is sent into battle. You can add explicit `aspects` for edge cases or custom datapacks:

```json
{
  "species": "rotom",
  "form": "wash",
  "aspects": ["wash-appliance"],
  "ability": "levitate",
  "moves": ["hydropump", "voltswitch", "willowisp", "protect"]
}
```

Common Rotom compact aliases such as `rotomwash`, `rotomheat`, `rotomfrost`, `rotomfan`, and `rotommow` are still normalized, but new config should prefer `species` + `form`.

Optional gimmick metadata can be configured per Pokemon with `teraType`, `canTerastallize`, `zMove`, `zCrystal`, `canUseZMove`, `megaStone`, `canMegaEvolve`, and `gimmickPriority`. Toggle planner support in `config/cobblemonchallenge/rank-bots/config.json` with `enableTera`, `enableMega`, and `enableZMove`. If the server/modpack does not support a mechanic, leave the flag off; the loader keeps the metadata but battle startup ignores it.

Before a bot battle starts, the team is reordered by a lightweight strategy planner. Singles teams prefer Pokemon tagged as `lead`, `pivot`, hazard users, or early pressure roles. Doubles teams prefer proper opener pairs: Tailwind teams lead with a Tailwind or speed-control user plus an attacker, while Trick Room teams lead with a Trick Room setter plus a slow or bulky partner. This uses `strategyTags`, `preferredLeadTags`, Pokemon `role`, Pokemon `tags`, moves, EV spread, and enabled gimmick metadata. Move and switch choices after the battle starts are still handled by Cobblemon's NPC battle AI.

Validation skips bad files without crashing the server. Rules include: non-empty team id, valid rank, valid format, matching singles/doubles folder, at least one Pokemon, full team size unless partial teams are enabled, non-empty species and moves, EV total <= 510, each EV between 0 and 252, each IV between 0 and 31, estimatedStrength from 0 to 100, positive difficultyWeight, known `teraType` values, non-empty required gimmick ids when a gimmick is marked usable, and `gimmickPriority` from 0 to 1000. If Cobblemon registry validation is not available, the loader uses basic field validation and logs a warning.

Common mistakes:

- EV total over 510.
- Empty `moves`.
- Wrong rank name, such as `LEGENDARY` instead of `LEGEND`.
- Invalid JSON commas.
- Missing `species`.
- Invalid `item` id. Prefer canonical ids like `cobblemon:focus_sash`; invalid items are ignored at battle startup.
- Wrong format name; use values like `STANDARD_6V6` or `STANDARD_DOUBLES_2v2`.
- Putting a doubles format in `singles/`, or a singles format in `doubles/`.
