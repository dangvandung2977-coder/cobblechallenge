# CobbleShopPlus

CobbleShopPlus is a Fabric 1.21.1 Java 21 server-side mod for Cobblemon servers. It adds vanilla chest GUI shops, selling, and crate rewards without requiring normal players to install a client mod.

## Cobblemon Auto Catalog

On startup and reload, the mod scans the loaded Minecraft item registry for `cobblemon:*` items. Any Cobblemon item missing from the shop configs is appended to the best matching category, including balls, berries, apricorns, held items, evolution items, medicine, mints, fossils, type gems/plates, TMs/TRs, and utility items. Existing admin-edited entries are preserved.

The sample config in this repo was generated from `Cobblemon-fabric-1.7.3+1.21.1.jar` and includes 489 Cobblemon items across the category files.

Vanilla chest inventories can only render item stacks, not live Cobblemon Pokemon entity models. Crate previews and animations therefore use item icons, rarity color, reward lore, and a chest-slot reel animation while staying fully server-side.

## Installation

1. Build the jar with `./gradlew build`.
2. Copy `build/libs/cobbleshopplus-1.0.0.jar` to the server `mods` folder.
3. Install Fabric Loader, Fabric API, and Cobblemon on the server.
4. Start the server once to generate `config/cobbleshopplus/`.
5. Edit configs, then run `/shop reload` or `/pokecrate reload`.

## Dependencies

- Minecraft 1.21.1
- Java 21
- Fabric Loader
- Fabric API
- Cobblemon 1.7.3 recommended

CobbleDollars is optional. If it is installed, CobbleShopPlus tries to use the common CobbleDollars scoreboard balance objective. If that hook is unavailable, the mod falls back or disables money flows based on `config.json`.

## Economy

`config/cobbleshopplus/config.json` controls economy behavior:

```json
{
  "economy": {
    "preferredBackend": "COBBLEDOLLARS",
    "fallbackEconomy": {
      "enabled": false,
      "startingBalance": 0
    },
    "currencySymbol": "$",
    "formatWithCommas": true
  }
}
```

If CobbleDollars is missing and fallback is enabled, balances are stored at `config/cobbleshopplus/data/balances.json`. If fallback is disabled, buying, selling, and money crate rewards fail cleanly with a message.

## Commands

Player commands:

- `/shop`
- `/shop <category>`
- `/shop sell`
- `/pokecrate`
- `/pokecrate preview <crateId>`

Admin commands:

- `/shop reload`
- `/shop open <player>`
- `/shop open <player> <category>`
- `/shop price set <itemId> <buyPrice> <sellPrice>`
- `/shop price remove <itemId>`
- `/shop debug`
- `/pokecrate reload`
- `/pokecrate key give <player> <keyId> <amount>`
- `/pokecrate key giveall <keyId> <amount>`
- `/pokecrate key take <player> <keyId> <amount>`
- `/pokecrate key set <player> <keyId> <amount>`
- `/pokecrate roll <player> <crateId>`
- `/pokecrate stats <player>`
- `/pokecrate debug`

Aliases:

- Shop: `/cshop`, `/pokeshop`
- Crates: `/crate`, `/pcrate`

## Permissions

Player permissions:

- `cobbleshop.use`
- `cobbleshop.sell`
- `pokecrate.use`
- `pokecrate.preview`

Admin permissions:

- `cobbleshop.admin`
- `cobbleshop.reload`
- `cobbleshop.open.other`
- `cobbleshop.price.edit`
- `pokecrate.admin`
- `pokecrate.reload`
- `pokecrate.key.give`
- `pokecrate.key.take`
- `pokecrate.key.set`
- `pokecrate.roll`
- `pokecrate.stats`

If no Fabric permissions provider is installed, player commands work for players and admin commands require permission level 2 or higher.

## Config Structure

Generated files:

```text
config/cobbleshopplus/config.json
config/cobbleshopplus/categories/*.json
config/cobbleshopplus/sell-prices.json
config/cobbleshopplus/sell-groups.json
config/cobbleshopplus/crates/*.json
config/cobbleshopplus/pokemon-pools/*.json
config/cobbleshopplus/keys.json
config/cobbleshopplus/data/balances.json
config/cobbleshopplus/data/player-keys.json
config/cobbleshopplus/data/player-crate-stats.json
config/cobbleshopplus/data/transactions.log
```

Existing config files are not overwritten on startup.

Full generated Pokemon pools are included for all implemented Cobblemon 1.7.3 species: gen1-gen9, legendary, mythical, starter, pseudo_legendary, fossil, paradox, ultra_beast, and rare.

## Add A Shop Category

Create `config/cobbleshopplus/categories/your_category.json`:

```json
{
  "id": "balls",
  "displayName": "Poke Balls",
  "icon": "cobblemon:poke_ball",
  "slot": 10,
  "rows": 6,
  "permission": "cobbleshop.category.balls",
  "enabled": true,
  "items": [
    {
      "id": "poke_ball",
      "slot": 10,
      "item": "cobblemon:poke_ball",
      "displayName": "Poke Ball",
      "amount": 1,
      "buyPrice": 200,
      "sellPrice": 50,
      "enabled": true
    }
  ]
}
```

Reload with `/shop reload`.

## Add A Sell Price

Edit `sell-prices.json`:

```json
{
  "exactPrices": {
    "minecraft:diamond": 120,
    "cobblemon:oran_berry": 5
  },
  "groups": {
    "ores": {
      "minecraft:iron_ingot": 12
    }
  }
}
```

Use `/shop price set minecraft:diamond 0 120` for quick admin edits.

## Create A Crate

Create `config/cobbleshopplus/crates/example.json`:

```json
{
  "id": "legend_crate",
  "displayName": "Legend Crate",
  "icon": "minecraft:nether_star",
  "slot": 13,
  "requiredKey": "legend_key",
  "enabled": true,
  "broadcastRareRewards": true,
  "pity": {
    "enabled": true,
    "guaranteedRareAfter": 80,
    "guaranteedShinyAfter": 150
  },
  "rewards": [
    {
      "id": "legendary_random",
      "type": "pokemon",
      "pool": "legendary",
      "chance": 85.0,
      "levelMin": 50,
      "levelMax": 70,
      "shiny": false,
      "rarity": "legendary",
      "broadcast": true
    },
    {
      "id": "money_reward",
      "type": "money",
      "amountMin": 5000,
      "amountMax": 15000,
      "chance": 15.0
    }
  ]
}
```

Reload with `/pokecrate reload`.

## Keys

Key definitions live in `keys.json`. Virtual keys are stored per player in `data/player-keys.json`.

Give keys:

```text
/pokecrate key give PlayerName legend_key 3
/pokecrate key giveall gen1_key 1
```

Physical keys can be enabled by setting a key definition to `"virtual": false`. The mod creates the configured icon item with a custom name and lore marker. Virtual keys are safer and are the default.

## Preview And Roll

Players can preview rewards with:

```text
/pokecrate preview legend_crate
```

Admins can test-roll directly:

```text
/pokecrate roll PlayerName legend_crate
```

## Safety Notes

- GUI items are protected from normal taking and shift-click duplication.
- Purchases check balance and inventory space before withdrawing money.
- Failed item delivery refunds money.
- Sell flows remove items before depositing money and return removed items if deposit fails.
- Sell drop-zone contents are returned on cancel, back, or unexpected close.
- Crates use a per-player rolling lock.
- Crate keys are removed only when a roll starts and are refunded on reward failure.
- Bad JSON files are skipped with warnings instead of crashing the server.
- Cobblemon Pokemon rewards are isolated behind a command-based service so API changes do not break compilation.

## Transaction Logs

Transactions are appended to `config/cobbleshopplus/data/transactions.log`:

```text
[time] BUY player=<name> uuid=<uuid> item=<item> amount=<amount> price=<price>
[time] SELL player=<name> uuid=<uuid> item=<item> amount=<amount> money=<money>
[time] CRATE player=<name> uuid=<uuid> crate=<crate> reward=<reward> rarity=<rarity>
[time] KEY_GIVE admin=<admin> target=<player> crate=<crate> amount=<amount>
```
