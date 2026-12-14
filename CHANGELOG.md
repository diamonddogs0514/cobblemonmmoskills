# Changelog

## 2.0.1

### Fixed
- Fixed Smelting XP and Second Smelt not being awarded when shift-clicking results out of a furnace, blast furnace or smoker (#1).
- Fixed player-planted crops (wheat, carrots, nether wart, ...) giving no Herbalism XP, Double Drops or Green Thumb replant when harvested by breaking.
- Fixed player-placed block markers being bypassed by moving the block with a piston.
- Fixed Tree Feller ignoring land-claim / protection mods; felled logs now go through the normal player block-break path and its events.
- Fixed Tree Feller continuing to fell logs after the axe broke.
- Fixed Farmer's Diet not applying when eating the last item of a stack.
- Fixed the player-placed marker cleanup force-loading unloaded chunks every 10 seconds.

### Changed
- Gameplay chat and action-bar messages (XP progress, ability activation, cooldowns, Black Flash, Roll, etc.) are now translatable, with Japanese translations.
- Tree Feller tool durability now comes from vanilla block breaking, so Unbreaking applies.

## 2.0.0

### Changed
- Updated Fabric and NeoForge compatibility to Cobblemon 1.8.1 for Minecraft 1.21.1.



## 1.2.3

### Fixed
- Fixed a Brewing Stand shift-click crash caused by Cobblemon's NeoForge brewing menu mixin calling `Operation.call` with the wrong argument count.
- Fixed Alchemy XP duplication by marking brewed result stacks and consuming each marker only once when the potion is taken.
- Hardened Alchemy result validation so XP is only awarded for items taken from the original Brewing Stand dimension, position, and potion slot.
- Fixed an Alchemy marker cleanup path that could remove a marker during hopper extraction checks before the item was actually moved.
- Fixed Tree Feller traversal spending its search limit on failed block breaks, which could cause excessive scanning around protected or unbreakable logs.
- Fixed Archery same-tick XP deduplication so different shooters or projectiles hitting the same target in the same tick are handled independently.
- Fixed combat XP filtering and Archery mixin handling so combat rewards stay limited to intended hostile targets.
- Fixed Training battle ability cleanup for fled or externally ended Cobblemon battles.
- Fixed Breeding hatch passive handling by applying Warm Nest, Nurturing, XP, and Perfect Potential once per hatched Pokemon after the hatch event creates the actual Pokemon.
- Fixed several player-placed block tracking gaps, including standard `BlockItem` placement and stale marker cleanup.

### Changed
- Changed NeoForge block break rewards to wait for confirmed block removal before awarding XP.
- Normalized chance table usage so displayed percentages and random-roll probabilities use the same scale.

## 1.2.2

### Fixed
- Fixed Archery XP not being awarded when players hit entities with arrows.
- Fixed Archery XP not being awarded when an arrow hit kills the target.
- Hardened Archery XP detection by also handling successful `LivingEntity.hurt` returns, reducing missed XP cases on loader or entity-specific damage flows.
- Removed the top-level `/repair` skill shortcut to avoid conflicts with server repair commands and permission plugins.

### Changed
- `build` now copies the Fabric and NeoForge release jars into the root `release/` directory.

## 1.2.1

### Fixed
- Bundled SGui in the Fabric jar so the skill GUI no longer crashes on startup when SGui is not installed separately.

## 1.2.0

### Added
- Added GUI support for selecting, equipping, and unequipping active and passive abilities.
- Added the `/skills` command for opening the skill GUI, activating the selected active ability, and selecting active abilities.
- Added `/mmoskills activate <skill>` and `/mmoskills select <ability>`.
- Added the admin command `/mmoskills admin setlevel <target> all <level>`.
- Added active ability activation modes: timed, instant, and next-battle effects.
- Added `Black Flash` and `Iron Guard` active abilities for Unarmed.
- Added `Growth Pulse` active ability for Herbalism.
- Added `Coach's Focus` and `Intensive Training` active abilities for Training.
- Added `Double Drops` and `Farmer's Diet` passive abilities for Herbalism.
- Added `Battle Bond` and `Second Wind` passive abilities for Training.
- Added `Ball Salvage` and `Critical Eye` passive abilities for Capture.
- Added `Warm Nest`, `Nurturing`, and `Perfect Potential` passive abilities for Breeding.
- Added `Heavy Hands` and `Flash Insight` passive abilities for Unarmed.
- Added Cobblemon berries, apricorns, mints, and several plant blocks as Herbalism harvest and XP targets.
- Added the `cobblemonmmoskills:plant_foods` item tag for `Farmer's Diet` food detection.

### Changed
- Changed `Green Terra` to unlock at level 300 and scale its duration with Herbalism level.
- Changed Training XP progression to focus on Cobblemon battle victories instead of Pokemon experience gains and level-ups.
- Adjusted Capture and Breeding skill XP to use fixed-value rewards.
- Adjusted several Training, Capture, Breeding, and Herbalism passive effects to scale gradually from their unlock levels.
- Updated GUI detail screens, roadmaps, and localization entries for the new active and passive selection system.
- Updated Fabric and NeoForge initialization to register the new Cobblemon integration events.

### Improved
- Active and passive ability selections are now saved in player skill data.
- Added command suggestions for skill and ability arguments.
- Herbalism XP and bonus harvest checks now support right-click crop harvesting.
- `Growth Pulse` can now mature nearby supported crops to their final growth stage.
- `Green Terra` now strengthens Herbalism bonus drops and free replant behavior while active.
- `Iron Guard` now reduces incoming damage while active and empty-handed.
- `Black Flash` and `Flash Insight` now support special bare-handed attack damage.

### Fixed
- Fixed an issue where XP could be gained from manually placed blocks.
- Cobblemon capture, training, breeding, and harvest integrations now only apply the player's equipped passive ability.
- Existing active ability activation logic now uses the player's selected ability where applicable.
