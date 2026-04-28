# Spec: CobbleShopPlus

## Objective
Build a Fabric 1.21.1 Java 21 server-side Cobblemon shop and crate mod using vanilla chest-style inventory screens. Players can buy, sell, preview crates, spend crate keys, and receive item, money, Pokemon, command, key, or bundle rewards. Admins can reload configs, edit prices, manage keys, test rolls, open menus for players, and inspect debug summaries.

## Tech Stack
Fabric Loom, Fabric API, Minecraft 1.21.1, Java 21, Gson config files. Cobblemon and CobbleDollars are optional runtime integrations isolated behind services so the mod remains compile-safe when external APIs change.

## Commands
Build: `./gradlew build`
Run server dev: `./gradlew runServer`
Reload in game: `/shop reload` and `/pokecrate reload`

## Project Structure
`src/main/java/com/yourname/cobbleshopplus` contains core mod code grouped by package: config/core utilities, economy, GUI, shop, sell, crates, rewards, Cobblemon integration, commands, events, and validation. `src/main/resources/fabric.mod.json` contains Fabric metadata. Generated runtime data lives under `config/cobbleshopplus`.

## Code Style
Use small services with explicit failure results. Keep optional integrations behind interfaces.

```java
if (!economy.withdraw(player, price)) {
    return PurchaseResult.fail("You do not have enough money.");
}
if (!InventoryUtil.give(player, stack)) {
    economy.deposit(player, price);
    return PurchaseResult.fail("Your inventory is full.");
}
```

## Testing Strategy
Compile with `./gradlew build`. Runtime verification is done on a Fabric server with Cobblemon installed by opening `/shop`, buying configured items, selling items, giving virtual crate keys, previewing crates, and rolling rewards.

## Boundaries
- Always: keep GUI server-side, validate config on reload, avoid client UI, refund money/keys on reward or delivery failure.
- Ask first: adding hard dependencies on Cobblemon or CobbleDollars APIs, changing package identity, adding a database.
- Never: overwrite existing config files on startup, delete player items on failed sell flows, require normal players to install a client mod.

## Success Criteria
- `./gradlew build` creates a jar in `build/libs`.
- Default config files are generated under `config/cobbleshopplus` on first server start.
- `/shop`, `/shop sell`, `/pokecrate`, previews, key admin commands, reloads, and debug commands register with requested aliases.
- Buy, sell, crate roll, key, fallback economy, and transaction log flows are atomic enough to avoid common duplication or deletion failures.

## Open Questions
CobbleDollars 1.21.1 public API is not stable in public docs, so the bridge uses the common scoreboard objective approach and falls back cleanly if the objective is unavailable.
