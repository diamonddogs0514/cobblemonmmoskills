# Cobblemon MMO Skills

Cobblemon MMO Skills adds mcMMO-style skill progression to Minecraft with Cobblemon integration. It runs on both Fabric and NeoForge.

## Features

- 18 skills:
  - Gathering: Mining, Woodcutting, Excavation, Herbalism and Fishing.
  - Combat: Swords, Axes, Unarmed and Archery.
  - Utility: Acrobatics, Alchemy, Repair, Smelting and Enchanting.
  - Cobblemon: Training, Capture, Breeding and Riding.
- Active abilities such as Super Breaker, Tree Feller, Green Terra and Black Flash.
- Passive perks that you can equip and swap.
- Cobblemon integration:
  - Capture XP and capture bonuses.
  - Breeding XP and egg perks.
  - Battle training XP and battle abilities.
- A Skill Book (book + iron ingot) that opens the skill tree, where you equip passives and actives, and skill leaderboards.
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
| `/skills` or `/mmoskills` | Open the skill tree (same as right-clicking the Skill Book) |
| `/skills select <ability>` | Choose the active ability for a skill |
| `/skills activate <skill>` | Activate the selected ability |
| `/mmoskills stats` | Show all your skill levels in chat |
| `/mmoskills stats leaderboard` | Open the skill leaderboards |
| `/mining`, `/herbalism`, `/training`, ... | Show one skill's stats |
| `/mmoskills reset self` | Reset your own skills |
| `/mmoskills admin ...` | Admin commands such as `addxp` and `setlevel` (permission level 2) |
| `/mmoskills reload` | Read the config file again (permission level 2, also from the console) |

## Configuration

The server creates `config/cobblemonmmoskills.json` on its first start. Set a skill to `false` to turn it off:

```json
{
  "skills": {
    "mining": true,
    "woodcutting": false
  }
}
```

(The real file lists every skill.) Restart the server or run `/mmoskills reload` to apply it. A disabled skill gives no XP and no effects, and it is hidden from the skill tree, the leaderboards and the commands. Its levels and unlocks are kept, so nothing is lost if you turn it on again. Only the server's file matters; in single player, that is your own.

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

```powershell
.\gradlew.bat --parallel --continue :fabric:runClientcheck :neoforge:runClientcheck
```

This starts a real client on each loader (two windows for about a minute), opens the skill tree with the Skill Book, clicks through every skill screen and fails if a step does not work. Screenshots are saved in `fabric/build/clientcheck/screenshots` (Japanese) and `neoforge/build/clientcheck/screenshots` (English).

```powershell
.\gradlew.bat --parallel --continue :fabric:runIntegrationtest :neoforge:runIntegrationtest
```

This runs the in-game tests again with the real Cobblemon Economy Plus and Cobblemon Battle Plus (with the OHLib inside its jar) installed, plus the tests in `IntegrationGameTests`. It takes the newest jars from the two projects' `build/libs_<loader>` folders, by default next to this one (`economy_plus_dir` and `battle_plus_dir` in `gradle.properties`), so build them there first. Run it on its own: it uses the newer Fabric Loader and Fabric API those mods need. Results are in `<loader>/build/integrationtest/junit.xml`.

## License

This project is licensed under GPL-3.0-only. See `LICENSE.txt` for the full license text.
