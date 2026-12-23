# Changelog

## 3.0.0

### Added
- **Prestige.** At Lv.100 a skill can be prestiged (`/mmoskills prestige <skill>`, or from the GUI). This resets its level and gives one **lottery ticket** that only works for that skill. Spend it on the lottery screen (from the skill menu, or `/mmoskills lottery <skill>`): a Poke Ball shakes three times and unlocks one random passive or active ability you don't own yet, never a duplicate. Each star gives +1% skill XP, and at ★3 the skill gets a second passive slot. The cap is ★20, and every star has its own badge, colour and title.
- Prestige leaderboard: `/mmoskills stats leaderboard`.
- New skills: **Enchanting** (enchanting tables and anvil book merges) and **Riding** (riding Pokemon).
- Every skill now has a base passive and a base active, plus a pool of abilities that prestige unlocks. There are more than 60 new passives and 16 new actives in all. Examples: Vein Sense, Wide Breaker, Earthmover, Fossil Hunter, Shiny Charm, Shiny Sense, Pokedex Hunter, Hidden Talent, Lucky Egg, Volley, Whirlwind, Counter Stance, Field Repair, Salvage, Flux Mining, Insight, Endless Ride.
- **Skill Book.** Right-click it to open the skill tree. Craft it from a book and an iron ingot, or take it from the Tools & Utilities creative tab.
- **Pokedex-style screens** replace every chest menu (`/skills` opens them too). The skill tree has every skill on the left with its level and a Pokemon type colour; the selected skill's passives and actives are Poke Balls on the right: red (equipped), grey (can equip) or dark (locked, always with a barrier icon). Click a perk to equip or unequip it; with both passive slots full, click a passive and then the one to replace. Click a locked perk to open the lottery.
- Right-click any perk for its **entry**: what it does and how strong it is at every fifth level. The **leaderboard** and the **prestige** confirmation have screens in the same style.
- **Personal settings** (the "Settings" button at the top of the skill tree): each player can turn off the big title shown on a level-up. The chat message and sound stay.
- Perks of the same skill no longer share an icon.
- Black Flash now strikes with lightning, and landing one gives Absorption, Resistance, Regeneration II and Fire Resistance for 5 minutes.
- Riding: Stamina Saver raises the mount's Stamina ride stat, Quick Recovery fully refills the mount's stamina at regular intervals, and Endless Ride keeps stamina full while active.
- **Skills can be turned off.** Set a skill to `false` in `config/cobblemonmmoskills.json` on the server, then restart or run `/mmoskills reload` (also from the console). A disabled skill gives no XP and no effects, and disappears from the screens, commands and leaderboard totals. Players keep their levels and unlocks in case it is turned on again.
- Admin command `/mmoskills admin settickets <player> <skill> <tickets>`.
- Every active ability shows how to activate it (in the GUI and in `/mmoskills stats <skill>`).
- Debug command `/mmoskills admin unlockall <player> <skill|all>` unlocks every passive and active.
- The skill tree has an "Activate" button that activates the selected ability from the menu.
- Sneak + right-click now activates abilities for a fishing rod (Fishing), bow or crossbow (Archery), Poke Ball (Capture), brewing stand (Alchemy), enchanting table (Enchanting) and anvil with an empty hand (Repair). Sneak + right-click with a pickaxe activates Smelting, and with an axe activates Axes (a plain right-click with an axe stays Woodcutting, so both can be used).
- `/mmoskills typespecialist <type>` picks the type for the Type Specialist passive.
- Optional **Cobblemon Economy Plus** integration: Prize Money and Bounty Hunter raise battle and capture rewards.
- Optional **Cobblemon Battle Plus** integration: bonus Training XP for beating Trainer NPCs, and Facility Ace for facility wins.

### Changed
- Abilities no longer unlock by level. Existing 2.x players keep their levels and every ability they had already unlocked.
- Passive and active values now scale on a curve that nearly caps around Lv.300 and keeps growing slowly up to Lv.1000.
- Training XP now depends on the battle type (wild / NPC / PvP), the opponents' level and how many there are, and the level gap. Battle Plus facility battles (rental teams) give no Training XP.
- Capture XP scales with the Pokemon's level, with bonuses for critical captures, shinies and new species.
- Breeding hatch XP scales with the species' egg cycles.
- Herbalism XP now differs by crop.
- XP now matches the current mcMMO defaults where it had drifted: copper ore 1400 to 500 (deepslate 1900 to 750), calcite 400 to 200. Smelting counts smelted ores only, by ore (iron 25, copper 15, gold 35, ...), instead of 75 for every item; Cobblemon evolution stones keep 75.
- New stripping (Woodcutting), composting (Herbalism) and brushing (Excavation) XP sources.

### Fixed
- Fixed a NeoForge server crash (`ConcurrentModificationException`) when an ability breaks extra blocks, such as Tree Feller.
- Fixed Intensive Training not doubling Training XP: it was cleared before the victory XP was calculated.
- Fixed ability cooldowns and active abilities carrying over when a single-player world was closed and another (or the same one) opened, which could last for hours.
- Fixed anvil repairs giving no Repair XP or Repair passives when the result was shift-clicked out.
- Fixed damage from the Thorns enchantment counting as an unarmed hit, which could use up or set off Black Flash.
- Fixed selected abilities staying selected after a skill data reset.
- Fixed stone and basalt made by lava generators giving endless Mining XP.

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
