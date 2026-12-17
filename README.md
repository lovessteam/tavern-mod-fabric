# Tavern Mod 3.0

A Fabric mod starter for a multiplayer Minecraft tavern: drinks, food, a tavern economy and (planned) brewing, orders, staff and visitors.

## Current prototype

- Registers six tavern items: tavern coin, wooden mug, ale, cider, mead and stew.
- Adds server commands:
  - `/tavern balance` — show your wallet.
  - `/tavern pay <player> <amount>` — transfer coins to an online player.
  - `/tavern give <player> <amount>` — operator-only coin grant.
- Economy operations are performed on the logical server.

## Important prototype limitation

Wallet balances are currently held in memory and reset when the server stops. Do not use this prototype as a persistent economy on a live server yet. World-save persistence, transaction logging, GUI, brewing barrel, recipes, staff, NPCs and reputation are not implemented yet.

## Build

Requires JDK 25 and a Gradle version supported by the configured Fabric Loom release.

```sh
./gradlew build
```

The Gradle wrapper scripts and wrapper JAR are not included yet; use an installed compatible Gradle or add the wrapper.

## Project

- Minecraft Java: 26.3
- Fabric Loader: 0.20.1
- Java: 25
- Mod ID: `tavern`
