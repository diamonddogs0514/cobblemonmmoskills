# Cobblemon MMO Skills

Cobblemon MMO Skills adds mcMMO-style skill progression to Minecraft with Cobblemon integration. It runs on both Fabric and NeoForge.

## Features

- 16 skills:
  - Gathering: Mining, Woodcutting, Excavation, Herbalism and Fishing.
  - Combat: Swords, Axes, Unarmed and Archery.
  - Utility: Acrobatics, Alchemy, Repair and Smelting.
  - Cobblemon: Training, Capture and Breeding.
- Active abilities such as Super Breaker, Tree Feller, Green Terra and Black Flash.
- Passive perks, unlocked by skill level, that you can turn on and off.
- Cobblemon integration:
  - Capture XP and capture bonuses.
  - Breeding XP and egg perks.
  - Battle training XP and battle abilities.
- An in-game skill GUI and skill leaderboards.
- Player skill data that is saved with the world.
- English and Japanese translations.

## Requirements

The mod must be installed on both the server and the client.

| | Fabric | NeoForge |
|---|---|---|
| Minecraft | 1.21.1 | 1.21.1 |
| Loader | Fabric Loader 0.17.2+ | NeoForge 21.1+ |
| Cobblemon | 1.8.1 – 1.8.x | 1.8.1 – 1.8.x |
| Other | Fabric API, Fabric Language Kotlin | Kotlin for Forge |

The mods in the "Other" row are already required by Cobblemon.

## Commands

| Command | Description |
|---|---|
| `/skills` or `/mmoskills` | Open the skill GUI |
| `/skills select <ability>` | Choose the active ability for a skill |
| `/skills activate <skill>` | Activate the selected ability |
| `/mmoskills stats` | Show all your skill levels in chat |
| `/mmoskills stats leaderboard` | Open the skill leaderboards |
| `/mining`, `/herbalism`, `/training`, ... | Show one skill's stats |
| `/mmoskills reset self` | Reset your own skills |
| `/mmoskills admin ...` | Admin commands such as `addxp` and `setlevel` (permission level 2) |

## Building

The project uses Architectury Loom and needs JDK 21 or newer to build. Build tasks always compile to Java 21, and dev run tasks always launch on Java 21.

```powershell
.\gradlew.bat build
```

The jars are written to:

- `fabric/build/libs/cobblemonmmoskills-fabric-<version>.jar`
- `neoforge/build/libs/cobblemonmmoskills-neoforge-<version>.jar`

`.\gradlew.bat collectReleaseJars` copies both jars into `release/`.

To test in a development client, run `:fabric:runClient` or `:neoforge:runClient`. These clients use Cobblemon `cobblemon_runtime_version` from `gradle.properties`.

### Automated tests

```powershell
.\gradlew.bat --parallel --continue :common:test :fabric:runGametest :neoforge:runGametest
```

This runs the unit tests and the in-game tests on both loaders, on real test servers without a client. The in-game tests are shared by both loaders and live in `common/src/gametest`; add new test classes to the list in `AllGameTests`. Results are in `fabric/build/gametest/junit.xml` and `neoforge/build/gametest/junit.xml`. To run only some of them, add `-PgametestFilter=<part of a test name>`.

## License

This project is licensed under GPL-3.0-only. See `LICENSE.txt` for the full license text.
