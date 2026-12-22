package jp.foxhound.cobblemonmmoskills.skill;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Display data shared by both GUIs and the commands: which perks a skill has, their icons, current values and
 * descriptions. Perks from 2.x keep their own GUI text; this covers the perks added in 3.0.0 and the new skills.
 */
public final class PerkCatalog {
    private PerkCatalog() {
    }

    public static List<PassiveType> passives(SkillType skillType) {
        List<PassiveType> passives = new ArrayList<>();
        for (PassiveType passive : PassiveType.values()) {
            if (passive.skillType() == skillType) {
                passives.add(passive);
            }
        }
        return passives;
    }

    public static List<AbilityType> abilities(SkillType skillType) {
        List<AbilityType> abilities = new ArrayList<>();
        for (AbilityType ability : AbilityType.values()) {
            if (ability.skillType() == skillType) {
                abilities.add(ability);
            }
        }
        return abilities;
    }

    public static PassiveType basePassive(SkillType skillType) {
        for (PassiveType passive : passives(skillType)) {
            if (passive.isBase()) {
                return passive;
            }
        }
        return passives(skillType).getFirst();
    }

    public static Item skillIcon(SkillType skillType) {
        return switch (skillType) {
            case MINING -> Items.DIAMOND_PICKAXE;
            case WOODCUTTING -> Items.DIAMOND_AXE;
            case EXCAVATION -> Items.DIAMOND_SHOVEL;
            case ACROBATICS -> Items.FEATHER;
            case FISHING -> Items.FISHING_ROD;
            case SWORDS -> Items.DIAMOND_SWORD;
            case AXES -> Items.IRON_AXE;
            case UNARMED -> Items.LEATHER;
            case ARCHERY -> Items.BOW;
            case HERBALISM -> Items.WHEAT;
            case ALCHEMY -> Items.POTION;
            case REPAIR -> Items.ANVIL;
            case SMELTING -> Items.FURNACE;
            case TRAINING -> Items.EXPERIENCE_BOTTLE;
            case CAPTURE -> Items.ENDER_PEARL;
            case BREEDING -> Items.EGG;
            case ENCHANTING -> Items.ENCHANTING_TABLE;
            case RIDING -> Items.SADDLE;
        };
    }

    /** The icon shown for a skill: a Cobblemon item where one fits better than a vanilla one. */
    public static ResourceLocation skillIconId(SkillType skillType) {
        String cobblemon = switch (skillType) {
            case TRAINING -> "exp_share";
            case CAPTURE -> "poke_ball";
            case BREEDING -> "destiny_knot";
            default -> null;
        };
        if (cobblemon != null) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("cobblemon", cobblemon);
            if (BuiltInRegistries.ITEM.containsKey(id)) {
                return id;
            }
        }
        return BuiltInRegistries.ITEM.getKey(skillIcon(skillType));
    }

    /** The original ability of a skill: a golden version of its tool. */
    private static Item firstAbilityIcon(SkillType skillType) {
        return switch (skillType) {
            case MINING -> Items.GOLDEN_PICKAXE;
            case WOODCUTTING, AXES -> Items.GOLDEN_AXE;
            case EXCAVATION -> Items.GOLDEN_SHOVEL;
            case SWORDS -> Items.GOLDEN_SWORD;
            case UNARMED -> Items.GOLDEN_CARROT;
            default -> Items.BOOK;
        };
    }

    public static Item icon(SkillPerk perk) {
        if (perk instanceof AbilityType ability) {
            return switch (ability) {
                case GROWTH_PULSE -> Items.BONE_MEAL;
                case GREEN_TERRA -> Items.GOLDEN_HOE;
                case COACHS_FOCUS -> Items.BELL;
                case INTENSIVE_TRAINING -> Items.ENCHANTED_BOOK;
                case BLACK_FLASH -> Items.LIGHTNING_ROD;
                case IRON_GUARD -> Items.SHIELD;
                case VEIN_SENSE -> Items.AMETHYST_SHARD;
                case WIDE_BREAKER -> Items.NETHERITE_PICKAXE;
                case EARTHMOVER -> Items.NETHERITE_SHOVEL;
                case LEAP -> Items.SLIME_BALL;
                case FEEDING_FRENZY -> Items.TROPICAL_FISH;
                case BLADE_DANCE -> Items.NETHERITE_SWORD;
                case WHIRLWIND -> Items.NETHERITE_AXE;
                case COUNTER_STANCE -> Items.TOTEM_OF_UNDYING;
                case VOLLEY -> Items.SPECTRAL_ARROW;
                case RAPID_BREW -> Items.SUGAR;
                case FIELD_REPAIR -> Items.SMITHING_TABLE;
                case FLUX_MINING -> Items.FIRE_CHARGE;
                case FOCUS_THROW -> Items.TARGET;
                case INCUBATE -> Items.SNIFFER_EGG;
                case INSIGHT -> Items.ENDER_EYE;
                case ENDLESS_RIDE -> Items.GOLDEN_CARROT;
                default -> firstAbilityIcon(ability.skillType());
            };
        }
        return switch ((PassiveType) perk) {
            case MINING_DOUBLE_DROPS -> Items.RAW_IRON;
            case HARVEST_LUMBER -> Items.OAK_LOG;
            case ARCHAEOLOGY -> Items.BRUSH;
            case ROLL -> Items.RABBIT_FOOT;
            case TREASURE_HUNTER -> Items.CHEST;
            case BLEED -> Items.REDSTONE;
            case ARMOR_IMPACT -> Items.IRON_INGOT;
            case GREEN_THUMB -> Items.WHEAT_SEEDS;
            case DOUBLE_DROPS -> Items.WHEAT;
            case FARMERS_DIET -> Items.APPLE;
            case ALCHEMISTS_BOUNTY -> Items.GLOWSTONE_DUST;
            case REPAIR_MASTERY -> Items.ANVIL;
            case SECOND_SMELT -> Items.BLAST_FURNACE;
            case MENTOR -> Items.EXPERIENCE_BOTTLE;
            case BATTLE_BOND -> Items.GOLDEN_APPLE;
            case SECOND_WIND -> Items.GLOWSTONE_DUST;
            case STEADY_HAND -> Items.ENDER_EYE;
            case BALL_SALVAGE -> Items.SNOWBALL;
            case CRITICAL_EYE -> Items.SPYGLASS;
            case IRON_ARM -> Items.SLIME_BALL;
            case HEAVY_HANDS -> Items.IRON_INGOT;
            case FLASH_INSIGHT -> Items.BLACK_DYE;
            case DAZE -> Items.TIPPED_ARROW;
            case WARM_NEST -> Items.CAMPFIRE;
            case NURTURING -> Items.CAKE;
            case PERFECT_POTENTIAL -> Items.NETHER_STAR;
            case STONE_COLLECTOR -> Items.AMETHYST_CLUSTER;
            case DEEP_MINER -> Items.DEEPSLATE;
            case FORESTER -> Items.OAK_SAPLING;
            case LEAF_BLOWER -> Items.OAK_LEAVES;
            case APRICORN_KEEPER -> Items.SWEET_BERRIES;
            case LUMBERJACKS_RHYTHM -> Items.NOTE_BLOCK;
            case FOSSIL_HUNTER -> Items.BONE;
            case CLAY_SPECIALIST -> Items.CLAY_BALL;
            case MINT_MASTER -> Items.FERN;
            case FORAGER -> Items.SHORT_GRASS;
            case SHINY_LURE -> Items.GLOW_INK_SAC;
            case LURE_MASTER -> Items.COD;
            case ANGLERS_BAIT -> Items.SPIDER_EYE;
            case FISHERMANS_DIET -> Items.COOKED_SALMON;
            case COUNTER_ATTACK -> Items.CACTUS;
            case EXECUTIONER -> Items.WITHER_SKELETON_SKULL;
            case SWEEPING_MASTERY -> Items.IRON_SWORD;
            case SHIELD_BREAKER -> Items.SHIELD;
            case CRITICAL_EDGE -> Items.FLINT;
            case GREATER_IMPACT -> Items.ANVIL;
            case WOODSMANS_STRENGTH -> Items.SPRUCE_LOG;
            case DISARM -> Items.STICK;
            case ARROW_DEFLECT -> Items.ARROW;
            case COMBO -> Items.BLAZE_ROD;
            case ARROW_RETRIEVAL -> Items.HOPPER;
            case LONG_SHOT -> Items.SPYGLASS;
            case QUICK_DRAW -> Items.CROSSBOW;
            case PIERCING_SHOT -> Items.TRIDENT;
            case DODGE -> Items.PHANTOM_MEMBRANE;
            case GRACEFUL_ROLL -> Items.FEATHER;
            case EXTENDED_BREW -> Items.CLOCK;
            case CATALYST -> Items.BLAZE_POWDER;
            case SPLASH_SPECIALIST -> Items.SPLASH_POTION;
            case SALVAGE -> Items.GRINDSTONE;
            case SUPER_REPAIR -> Items.DIAMOND;
            case COST_CAP -> Items.EMERALD;
            case VANILLA_XP_BOOST -> Items.EXPERIENCE_BOTTLE;
            case RIVAL_SPIRIT -> Items.IRON_SWORD;
            case TYPE_SPECIALIST -> Items.PRISMARINE_CRYSTALS;
            case EV_COACH -> Items.SUGAR;
            case PRIZE_MONEY -> Items.GOLD_INGOT;
            case FACILITY_ACE -> Items.BEACON;
            case SHINY_CHARM -> Items.NETHER_STAR;
            case POKEDEX_HUNTER -> Items.WRITABLE_BOOK;
            case SHINY_SENSE -> Items.BELL;
            case BALL_CRAFTER -> Items.CRAFTING_TABLE;
            case BOUNTY_HUNTER -> Items.EMERALD;
            case HIDDEN_TALENT -> Items.HEART_OF_THE_SEA;
            case LUCKY_EGG -> Items.TURTLE_EGG;
            case ARCANE_DISCOUNT -> Items.EXPERIENCE_BOTTLE;
            case LAPIS_SAVER -> Items.LAPIS_LAZULI;
            case BOOKWORM -> Items.BOOKSHELF;
            case DISENCHANT -> Items.GRINDSTONE;
            case STAMINA_SAVER -> Items.SADDLE;
            case QUICK_RECOVERY -> Items.GOLDEN_APPLE;
            case RIDERS_BOND -> Items.LEAD;
            default -> Items.BOOK;
        };
    }

    /** The current value of a 3.0.0 passive, or null for passives the GUIs describe themselves. */
    public static Component value(PassiveType passive, int level) {
        return switch (passive) {
            case STONE_COLLECTOR -> chance(SkillTables.stoneCollectorChance(level));
            case DEEP_MINER -> bonus(SkillTables.deepMinerXpBonusPercent(level));
            case FORESTER -> chance(SkillTables.foresterChance(level));
            case LEAF_BLOWER -> chance(SkillTables.leafBlowerDropChance(level));
            case APRICORN_KEEPER -> chance(SkillTables.apricornKeeperChance(level));
            case LUMBERJACKS_RHYTHM -> v("haste", SkillTables.lumberjackMaxHaste(level));
            case FOSSIL_HUNTER -> v("fossil", percent(SkillTables.fossilHunterChance(level)), SkillTables.fossilHunterVariety(level, 15));
            case CLAY_SPECIALIST -> chance(SkillTables.claySpecialistChance(level));
            case MINT_MASTER -> chance(SkillTables.mintMasterChance(level));
            case FORAGER -> chance(SkillTables.foragerChance(level));
            case SHINY_LURE -> multiplier(SkillTables.shinyLureMultiplier(level));
            case LURE_MASTER -> bonus(SkillTables.lureMasterSpeed(level) * 100.0);
            case ANGLERS_BAIT -> v("bait", percent(SkillTables.anglersBaitSaveChance(level)), SkillTables.anglersBaitLevels(level));
            case FISHERMANS_DIET -> v("nutrition", SkillTables.fishermansDietBonusNutrition(level));
            case COUNTER_ATTACK -> chance(SkillTables.counterAttackChance(level));
            case EXECUTIONER -> bonus(SkillTables.executionerBonusPercent(level));
            case SWEEPING_MASTERY -> bonus(SkillTables.sweepingMasteryPercent(level));
            case SHIELD_BREAKER -> v("durability", SkillTables.shieldBreakerDurability(level));
            case CRITICAL_EDGE -> bonus(SkillTables.criticalEdgeBonusPercent(level));
            case GREATER_IMPACT -> v("impact", percent(SkillTables.greaterImpactChance(level)), decimal(SkillTables.greaterImpactDamage(level)));
            case WOODSMANS_STRENGTH -> v("damage", decimal(SkillTables.woodsmansStrengthDamage(level)));
            case DISARM -> chance(SkillTables.disarmChance(level));
            case ARROW_DEFLECT -> chance(SkillTables.arrowDeflectChance(level));
            case COMBO -> v("combo", percent(SkillTables.comboBonusPercentPerHit(level)));
            case ARROW_RETRIEVAL -> chance(SkillTables.arrowRetrievalChance(level));
            case LONG_SHOT -> bonus(SkillTables.longShotBonusPercent(level, 40.0));
            case QUICK_DRAW -> multiplier(SkillTables.quickDrawMultiplier(level));
            case PIERCING_SHOT -> chance(SkillTables.piercingShotChance(level));
            case DODGE -> chance(SkillTables.dodgeChance(level));
            case GRACEFUL_ROLL -> multiplier(2.0);
            case EXTENDED_BREW -> bonus(SkillTables.extendedBrewPercent(level));
            case CATALYST -> bonus(SkillTables.catalystSpeed(level) * 100.0);
            case SPLASH_SPECIALIST -> multiplier(SkillTables.splashRadiusMultiplier(level));
            case SALVAGE -> v("salvage", percent(SkillTables.salvageReturnFraction(level) * 100.0));
            case SUPER_REPAIR -> chance(SkillTables.superRepairChance(level));
            case COST_CAP -> chance(SkillTables.costCapChance(level));
            case VANILLA_XP_BOOST -> bonus(SkillTables.vanillaXpBoostPercent(level));
            case RIVAL_SPIRIT -> bonus(SkillTables.rivalSpiritBonusPercent(level));
            case TYPE_SPECIALIST -> bonus(SkillTables.typeSpecialistBonusPercent(level));
            case EV_COACH -> chance(SkillTables.evCoachChance(level));
            case PRIZE_MONEY -> bonus(SkillTables.prizeMoneyBonusPercent(level));
            case FACILITY_ACE -> chance(SkillTables.facilityAceChance(level));
            case SHINY_CHARM -> multiplier(SkillTables.shinyCharmMultiplier(level));
            case POKEDEX_HUNTER -> v("pokedex", percent(SkillTables.pokedexHunterBonusPercent(level)), SkillTables.pokedexHunterBalls(level));
            case SHINY_SENSE -> v("radius", SkillTables.shinySenseRadius(level));
            case BALL_CRAFTER -> chance(SkillTables.ballCrafterChance(level));
            case BOUNTY_HUNTER -> bonus(SkillTables.bountyHunterBonusPercent(level));
            case HIDDEN_TALENT -> chance(SkillTables.hiddenTalentChance(level));
            case LUCKY_EGG -> v("levels", SkillTables.luckyEggLevels(level));
            case ARCANE_DISCOUNT -> chance(SkillTables.arcaneDiscountChance(level));
            case LAPIS_SAVER -> chance(SkillTables.lapisSaverChance(level));
            case BOOKWORM -> chance(SkillTables.bookwormChance(level));
            case DISENCHANT -> chance(SkillTables.disenchantChance(level));
            case STAMINA_SAVER -> v("stamina", decimal(SkillTables.staminaSaverBoost(level)));
            case QUICK_RECOVERY -> v("refill", decimal(SkillTables.quickRecoverySeconds(level)));
            case RIDERS_BOND -> v("bond", String.format("%.0f", SkillTables.ridersBondBlocksPerFriendship(level)));
            default -> null;
        };
    }

    /** What any perk does at a level, or null when the level changes nothing. */
    public static Component levelValue(SkillPerk perk, int level) {
        if (perk instanceof AbilityType ability) {
            if (ability == AbilityType.GROWTH_PULSE) {
                return v("growth", SkillTables.growthPulseRadius(level), SkillTables.growthPulseMaxTargets(level));
            }
            return ability.activationMode() == AbilityActivationMode.TIMED ? v("seconds", ability.durationSeconds(level)) : null;
        }
        PassiveType passive = (PassiveType) perk;
        return switch (passive) {
            case MINING_DOUBLE_DROPS, HARVEST_LUMBER -> chance(SkillTables.curve(level, 50.0));
            case ARCHAEOLOGY -> v("orbs", percent(SkillTables.archaeologyRank(level) * 2.0), SkillTables.archaeologyRank(level));
            case ROLL -> chance(SkillTables.acrobaticsRollChance(level));
            case TREASURE_HUNTER -> chance(SkillTables.fishingTreasureHunterChance(level));
            case BLEED -> v("chance_seconds", percent(SkillTables.swordsBleedChance(level)), SkillTables.swordsBleedSeconds(level));
            case ARMOR_IMPACT -> v("chance_seconds", percent(SkillTables.axesArmorImpactChance(level)), SkillTables.axesArmorImpactSeconds(level));
            case GREEN_THUMB -> v("replant", percent(SkillTables.herbalismGreenThumbChance(level)), percent(SkillTables.herbalismFreeReplantChance(level)));
            case DOUBLE_DROPS -> chance(SkillTables.herbalismDoubleDropsChance(level));
            case FARMERS_DIET -> v("nutrition", SkillTables.herbalismFarmersDietBonusNutrition(level));
            case ALCHEMISTS_BOUNTY -> chance(SkillTables.alchemyPotionBountyChance(level));
            case REPAIR_MASTERY -> v("refund", percent(SkillTables.repairMasteryChance(level)), SkillTables.repairMasteryRefundLevels(level, 3));
            case SECOND_SMELT -> chance(SkillTables.smeltingSecondSmeltChance(level));
            case MENTOR -> bonus(SkillTables.trainingBattleExperienceBonusPercent(level));
            case BATTLE_BOND -> v("friendship", SkillTables.trainingBattleBondFriendshipBonus(level));
            case SECOND_WIND -> chance(SkillTables.trainingSecondWindChance(level));
            case STEADY_HAND -> bonus(SkillTables.captureCatchRateBonusPercent(level));
            case BALL_SALVAGE -> chance(SkillTables.captureBallSalvageChance(level));
            case CRITICAL_EYE -> chance(SkillTables.captureCriticalEyeChance(level));
            case IRON_ARM -> chance(SkillTables.unarmedIronArmChance(level));
            case HEAVY_HANDS -> v("damage", decimal(SkillTables.unarmedBaseDamageBonus(level)));
            case FLASH_INSIGHT -> chance(SkillTables.unarmedBlackFlashChance(level));
            case DAZE -> v("chance_seconds", percent(SkillTables.archeryDazeChance(level)), SkillTables.archeryDazeSeconds(level));
            case WARM_NEST -> v("friendship", SkillTables.breedingWarmNestFriendshipBonus(level));
            case NURTURING -> v("friendship", SkillTables.breedingEggFriendshipBonus(level));
            case PERFECT_POTENTIAL -> chance(SkillTables.breedingPerfectPotentialChance(level));
            default -> value(passive, level);
        };
    }

    /** The description of a 3.0.0 perk (lang key {@code gui.cobblemonmmoskills.perk.<name>.desc}). */
    public static Component description(SkillPerk perk) {
        return Component.translatable(descriptionKey(perk));
    }

    /** The translation key of the perk's description; 2.x perks keep their older keys. */
    public static String descriptionKey(SkillPerk perk) {
        String prefix = "gui.cobblemonmmoskills.";
        if (perk instanceof PassiveType passive) {
            String legacy = switch (passive) {
                case MINING_DOUBLE_DROPS -> "passive.mining.desc";
                case HARVEST_LUMBER -> "passive.woodcutting.desc";
                case ARCHAEOLOGY -> "passive.excavation.desc";
                case ROLL -> "passive.acrobatics.desc";
                case TREASURE_HUNTER -> "passive.fishing.desc";
                case BLEED -> "passive.swords.desc";
                case ARMOR_IMPACT -> "passive.axes.desc";
                case GREEN_THUMB -> "passive.herbalism.green_thumb.desc";
                case DOUBLE_DROPS -> "passive.herbalism.double_drops.desc";
                case FARMERS_DIET -> "passive.herbalism.farmers_diet.desc";
                case ALCHEMISTS_BOUNTY -> "passive.alchemy.desc";
                case REPAIR_MASTERY -> "passive.repair.desc";
                case SECOND_SMELT -> "passive.smelting.desc";
                case MENTOR -> "passive.training.desc";
                case BATTLE_BOND -> "passive.training.battle_bond.desc";
                case SECOND_WIND -> "passive.training.second_wind.desc";
                case STEADY_HAND -> "passive.capture.desc";
                case BALL_SALVAGE -> "passive.capture.ball_salvage.desc";
                case CRITICAL_EYE -> "passive.capture.critical_eye.desc";
                case IRON_ARM -> "passive.unarmed.iron_arm.desc";
                case HEAVY_HANDS -> "passive.unarmed.heavy_hands.desc";
                case FLASH_INSIGHT -> "passive.unarmed.flash_insight.desc";
                case DAZE -> "passive.archery.desc";
                case WARM_NEST, NURTURING -> "passive.breeding.desc";
                case PERFECT_POTENTIAL -> "passive.breeding.perfect_potential.desc";
                default -> null;
            };
            if (legacy != null) {
                return prefix + legacy;
            }
        } else if (perk instanceof AbilityType ability && !hasCatalogDescription(ability)) {
            return switch (ability) {
                case GROWTH_PULSE, GREEN_TERRA, COACHS_FOCUS, INTENSIVE_TRAINING, BLACK_FLASH, IRON_GUARD ->
                    prefix + "active.ability." + ability.name().toLowerCase() + ".desc";
                default -> prefix + "active.overview." + ability.skillType().name().toLowerCase();
            };
        }
        return prefix + "perk." + perk.name().toLowerCase() + ".desc";
    }

    /** Whether the GUIs should use the catalog's text for this perk. */
    public static boolean isNew(SkillPerk perk) {
        return perk instanceof PassiveType passive ? value(passive, 0) != null : hasCatalogDescription((AbilityType) perk);
    }

    public static boolean hasCatalogDescription(AbilityType ability) {
        return switch (ability) {
            case SUPER_BREAKER, TREE_FELLER, GIGA_DRILL_BREAKER, SERRATED_STRIKES, SKULL_SPLITTER, BERSERK,
                 BLACK_FLASH, IRON_GUARD, GROWTH_PULSE, GREEN_TERRA, COACHS_FOCUS, INTENSIVE_TRAINING -> false;
            default -> true;
        };
    }

    private static Component chance(double percent) {
        return v("chance", percent(percent));
    }

    private static Component bonus(double percent) {
        return v("bonus", percent(percent));
    }

    private static Component multiplier(double value) {
        return v("multiplier", String.format("%.2f", value));
    }

    private static Component v(String kind, Object... args) {
        return Component.translatable("gui.cobblemonmmoskills.perk.value." + kind, args);
    }

    private static String percent(double value) {
        return String.format("%.1f%%", value);
    }

    private static String decimal(double value) {
        return String.format("%.1f", value);
    }
}
