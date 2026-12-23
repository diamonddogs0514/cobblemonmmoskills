package jp.foxhound.cobblemonmmoskills.skill;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

public final class SkillTables {
    public static final Map<Block, Integer> MINING_XP = Map.ofEntries(
        Map.entry(Blocks.SCULK, 4),
        Map.entry(Blocks.SCULK_VEIN, 3),
        Map.entry(Blocks.SCULK_SENSOR, 6),
        Map.entry(Blocks.SCULK_CATALYST, 10),
        Map.entry(Blocks.SCULK_SHRIEKER, 12),
        Map.entry(Blocks.REINFORCED_DEEPSLATE, 500),
        Map.entry(Blocks.TUFF, 10),
        Map.entry(Blocks.COPPER_ORE, 500),
        Map.entry(Blocks.DEEPSLATE_COPPER_ORE, 750),
        Map.entry(Blocks.DEEPSLATE, 30),
        Map.entry(Blocks.COBBLED_DEEPSLATE, 15),
        Map.entry(Blocks.CALCITE, 200),
        Map.entry(Blocks.SMOOTH_BASALT, 300),
        Map.entry(Blocks.AMETHYST_BLOCK, 500),
        Map.entry(Blocks.BUDDING_AMETHYST, 400),
        Map.entry(Blocks.SMALL_AMETHYST_BUD, 10),
        Map.entry(Blocks.MEDIUM_AMETHYST_BUD, 20),
        Map.entry(Blocks.LARGE_AMETHYST_BUD, 30),
        Map.entry(Blocks.AMETHYST_CLUSTER, 60),
        Map.entry(Blocks.BONE_BLOCK, 500),
        Map.entry(Blocks.CRYING_OBSIDIAN, 3000),
        Map.entry(Blocks.CHAIN, 100),
        Map.entry(Blocks.BLACKSTONE, 55),
        Map.entry(Blocks.WARPED_NYLIUM, 5),
        Map.entry(Blocks.CRIMSON_NYLIUM, 5),
        Map.entry(Blocks.ANCIENT_DEBRIS, 7777),
        Map.entry(Blocks.MAGMA_BLOCK, 30),
        Map.entry(Blocks.BASALT, 40),
        Map.entry(Blocks.TUBE_CORAL_BLOCK, 75),
        Map.entry(Blocks.BRAIN_CORAL_BLOCK, 80),
        Map.entry(Blocks.BUBBLE_CORAL_BLOCK, 70),
        Map.entry(Blocks.FIRE_CORAL_BLOCK, 90),
        Map.entry(Blocks.HORN_CORAL_BLOCK, 125),
        Map.entry(Blocks.COAL_ORE, 400),
        Map.entry(Blocks.DEEPSLATE_COAL_ORE, 700),
        Map.entry(Blocks.DIAMOND_ORE, 2400),
        Map.entry(Blocks.DEEPSLATE_DIAMOND_ORE, 3600),
        Map.entry(Blocks.EMERALD_ORE, 1000),
        Map.entry(Blocks.DEEPSLATE_EMERALD_ORE, 1700),
        Map.entry(Blocks.END_STONE_BRICKS, 50),
        Map.entry(Blocks.CHISELED_NETHER_BRICKS, 50),
        Map.entry(Blocks.CRACKED_NETHER_BRICKS, 50),
        Map.entry(Blocks.NETHER_BRICKS, 50),
        Map.entry(Blocks.RED_NETHER_BRICKS, 50),
        Map.entry(Blocks.END_STONE, 15),
        Map.entry(Blocks.GLOWSTONE, 15),
        Map.entry(Blocks.GOLD_ORE, 1300),
        Map.entry(Blocks.DEEPSLATE_GOLD_ORE, 1900),
        Map.entry(Blocks.NETHER_GOLD_ORE, 1300),
        Map.entry(Blocks.GILDED_BLACKSTONE, 200),
        Map.entry(Blocks.TERRACOTTA, 30),
        Map.entry(Blocks.IRON_ORE, 900),
        Map.entry(Blocks.DEEPSLATE_IRON_ORE, 1300),
        Map.entry(Blocks.LAPIS_ORE, 800),
        Map.entry(Blocks.DEEPSLATE_LAPIS_ORE, 1400),
        Map.entry(Blocks.MOSSY_COBBLESTONE, 30),
        Map.entry(Blocks.NETHERRACK, 15),
        Map.entry(Blocks.OBSIDIAN, 150),
        Map.entry(Blocks.PACKED_ICE, 15),
        Map.entry(Blocks.BLUE_ICE, 15),
        Map.entry(Blocks.NETHER_QUARTZ_ORE, 300),
        Map.entry(Blocks.REDSTONE_ORE, 600),
        Map.entry(Blocks.DEEPSLATE_REDSTONE_ORE, 900),
        Map.entry(Blocks.SANDSTONE, 30),
        Map.entry(Blocks.BLACK_TERRACOTTA, 50),
        Map.entry(Blocks.BLUE_TERRACOTTA, 50),
        Map.entry(Blocks.BROWN_TERRACOTTA, 50),
        Map.entry(Blocks.CYAN_TERRACOTTA, 50),
        Map.entry(Blocks.GRAY_TERRACOTTA, 50),
        Map.entry(Blocks.GREEN_TERRACOTTA, 50),
        Map.entry(Blocks.LIGHT_BLUE_TERRACOTTA, 50),
        Map.entry(Blocks.LIGHT_GRAY_TERRACOTTA, 50),
        Map.entry(Blocks.LIME_TERRACOTTA, 50),
        Map.entry(Blocks.MAGENTA_TERRACOTTA, 50),
        Map.entry(Blocks.ORANGE_TERRACOTTA, 50),
        Map.entry(Blocks.PINK_TERRACOTTA, 50),
        Map.entry(Blocks.PURPLE_TERRACOTTA, 50),
        Map.entry(Blocks.RED_TERRACOTTA, 50),
        Map.entry(Blocks.WHITE_TERRACOTTA, 50),
        Map.entry(Blocks.YELLOW_TERRACOTTA, 50),
        Map.entry(Blocks.STONE, 15),
        Map.entry(Blocks.GRANITE, 15),
        Map.entry(Blocks.ANDESITE, 15),
        Map.entry(Blocks.DIORITE, 15),
        Map.entry(Blocks.STONE_BRICKS, 50),
        Map.entry(Blocks.CRACKED_STONE_BRICKS, 50),
        Map.entry(Blocks.MOSSY_STONE_BRICKS, 50),
        Map.entry(Blocks.CHISELED_STONE_BRICKS, 50),
        Map.entry(Blocks.RED_SANDSTONE, 100),
        Map.entry(Blocks.PRISMARINE, 70),
        Map.entry(Blocks.PRISMARINE_BRICKS, 70),
        Map.entry(Blocks.DARK_PRISMARINE, 70),
        Map.entry(Blocks.SEA_LANTERN, 70),
        Map.entry(Blocks.PURPUR_BLOCK, 200),
        Map.entry(Blocks.PURPUR_PILLAR, 250),
        Map.entry(Blocks.PURPUR_SLAB, 150),
        Map.entry(Blocks.PURPUR_STAIRS, 250),
        Map.entry(Blocks.PACKED_MUD, 30),
        Map.entry(Blocks.MUD_BRICKS, 40),
        Map.entry(Blocks.DRIPSTONE_BLOCK, 35)
    );

    public static final Map<Block, Integer> WOODCUTTING_XP = Map.ofEntries(
        Map.entry(Blocks.CRIMSON_HYPHAE, 50),
        Map.entry(Blocks.STRIPPED_CRIMSON_HYPHAE, 50),
        Map.entry(Blocks.WARPED_HYPHAE, 50),
        Map.entry(Blocks.STRIPPED_WARPED_HYPHAE, 50),
        Map.entry(Blocks.NETHER_WART_BLOCK, 1),
        Map.entry(Blocks.WARPED_WART_BLOCK, 1),
        Map.entry(Blocks.SHROOMLIGHT, 100),
        Map.entry(Blocks.CRIMSON_STEM, 35),
        Map.entry(Blocks.WARPED_STEM, 35),
        Map.entry(Blocks.OAK_LOG, 70),
        Map.entry(Blocks.CHERRY_LOG, 105),
        Map.entry(Blocks.SPRUCE_LOG, 80),
        Map.entry(Blocks.BIRCH_LOG, 90),
        Map.entry(Blocks.JUNGLE_LOG, 100),
        Map.entry(Blocks.ACACIA_LOG, 90),
        Map.entry(Blocks.DARK_OAK_LOG, 90),
        Map.entry(Blocks.STRIPPED_OAK_LOG, 70),
        Map.entry(Blocks.STRIPPED_CHERRY_LOG, 105),
        Map.entry(Blocks.STRIPPED_SPRUCE_LOG, 80),
        Map.entry(Blocks.STRIPPED_BIRCH_LOG, 90),
        Map.entry(Blocks.STRIPPED_JUNGLE_LOG, 100),
        Map.entry(Blocks.STRIPPED_ACACIA_LOG, 90),
        Map.entry(Blocks.STRIPPED_DARK_OAK_LOG, 90),
        Map.entry(Blocks.STRIPPED_OAK_WOOD, 70),
        Map.entry(Blocks.STRIPPED_CHERRY_WOOD, 70),
        Map.entry(Blocks.STRIPPED_SPRUCE_WOOD, 80),
        Map.entry(Blocks.STRIPPED_BIRCH_WOOD, 90),
        Map.entry(Blocks.STRIPPED_JUNGLE_WOOD, 100),
        Map.entry(Blocks.STRIPPED_ACACIA_WOOD, 90),
        Map.entry(Blocks.STRIPPED_DARK_OAK_WOOD, 90),
        Map.entry(Blocks.STRIPPED_MANGROVE_LOG, 110),
        Map.entry(Blocks.STRIPPED_CRIMSON_STEM, 50),
        Map.entry(Blocks.STRIPPED_WARPED_STEM, 50),
        Map.entry(Blocks.OAK_WOOD, 70),
        Map.entry(Blocks.CHERRY_WOOD, 105),
        Map.entry(Blocks.SPRUCE_WOOD, 70),
        Map.entry(Blocks.BIRCH_WOOD, 70),
        Map.entry(Blocks.JUNGLE_WOOD, 70),
        Map.entry(Blocks.ACACIA_WOOD, 70),
        Map.entry(Blocks.DARK_OAK_WOOD, 70),
        Map.entry(Blocks.MANGROVE_WOOD, 80),
        Map.entry(Blocks.MANGROVE_LOG, 95),
        Map.entry(Blocks.MANGROVE_ROOTS, 10),
        Map.entry(Blocks.RED_MUSHROOM_BLOCK, 70),
        Map.entry(Blocks.BROWN_MUSHROOM_BLOCK, 70),
        Map.entry(Blocks.MUSHROOM_STEM, 80)
    );

    public static final Map<Block, Integer> EXCAVATION_XP = Map.ofEntries(
        Map.entry(Blocks.CLAY, 40),
        Map.entry(Blocks.DIRT, 40),
        Map.entry(Blocks.ROOTED_DIRT, 60),
        Map.entry(Blocks.COARSE_DIRT, 40),
        Map.entry(Blocks.PODZOL, 40),
        Map.entry(Blocks.GRASS_BLOCK, 40),
        Map.entry(Blocks.GRAVEL, 40),
        Map.entry(Blocks.MYCELIUM, 40),
        Map.entry(Blocks.SAND, 40),
        Map.entry(Blocks.RED_SAND, 40),
        Map.entry(Blocks.SNOW, 20),
        Map.entry(Blocks.SNOW_BLOCK, 40),
        Map.entry(Blocks.SOUL_SAND, 40),
        Map.entry(Blocks.SOUL_SOIL, 40),
        Map.entry(Blocks.MUD, 80),
        Map.entry(Blocks.MUDDY_MANGROVE_ROOTS, 90)
    );

    private static final Map<String, Integer> COBBLEMON_MINING_XP = Map.ofEntries(
        Map.entry("cobblemon:dawn_stone_ore", 1800),
        Map.entry("cobblemon:dusk_stone_ore", 1800),
        Map.entry("cobblemon:fire_stone_ore", 1800),
        Map.entry("cobblemon:ice_stone_ore", 1800),
        Map.entry("cobblemon:leaf_stone_ore", 1800),
        Map.entry("cobblemon:moon_stone_ore", 1800),
        Map.entry("cobblemon:shiny_stone_ore", 1800),
        Map.entry("cobblemon:sun_stone_ore", 1800),
        Map.entry("cobblemon:thunder_stone_ore", 1800),
        Map.entry("cobblemon:water_stone_ore", 1800),
        Map.entry("cobblemon:deepslate_dawn_stone_ore", 2600),
        Map.entry("cobblemon:deepslate_dusk_stone_ore", 2600),
        Map.entry("cobblemon:deepslate_fire_stone_ore", 2600),
        Map.entry("cobblemon:deepslate_ice_stone_ore", 2600),
        Map.entry("cobblemon:deepslate_leaf_stone_ore", 2600),
        Map.entry("cobblemon:deepslate_moon_stone_ore", 2600),
        Map.entry("cobblemon:deepslate_shiny_stone_ore", 2600),
        Map.entry("cobblemon:deepslate_sun_stone_ore", 2600),
        Map.entry("cobblemon:deepslate_thunder_stone_ore", 2600),
        Map.entry("cobblemon:deepslate_water_stone_ore", 2600),
        Map.entry("cobblemon:dripstone_moon_stone_ore", 2200),
        Map.entry("cobblemon:nether_fire_stone_ore", 2200),
        Map.entry("cobblemon:terracotta_sun_stone_ore", 2200),
        Map.entry("cobblemon:dawn_stone_block", 1000),
        Map.entry("cobblemon:dusk_stone_block", 1000),
        Map.entry("cobblemon:fire_stone_block", 1000),
        Map.entry("cobblemon:ice_stone_block", 1000),
        Map.entry("cobblemon:leaf_stone_block", 1000),
        Map.entry("cobblemon:moon_stone_block", 1000),
        Map.entry("cobblemon:shiny_stone_block", 1000),
        Map.entry("cobblemon:sun_stone_block", 1000),
        Map.entry("cobblemon:thunder_stone_block", 1000),
        Map.entry("cobblemon:water_stone_block", 1000),
        Map.entry("cobblemon:tumblestone_block", 80),
        Map.entry("cobblemon:black_tumblestone_block", 80),
        Map.entry("cobblemon:sky_tumblestone_block", 80),
        Map.entry("cobblemon:tumblestone_cluster", 150),
        Map.entry("cobblemon:black_tumblestone_cluster", 150),
        Map.entry("cobblemon:sky_tumblestone_cluster", 150),
        Map.entry("cobblemon:small_budding_tumblestone", 90),
        Map.entry("cobblemon:medium_budding_tumblestone", 120),
        Map.entry("cobblemon:large_budding_tumblestone", 150),
        Map.entry("cobblemon:small_budding_black_tumblestone", 90),
        Map.entry("cobblemon:medium_budding_black_tumblestone", 120),
        Map.entry("cobblemon:large_budding_black_tumblestone", 150),
        Map.entry("cobblemon:small_budding_sky_tumblestone", 90),
        Map.entry("cobblemon:medium_budding_sky_tumblestone", 120),
        Map.entry("cobblemon:large_budding_sky_tumblestone", 150)
    );

    private static final Map<String, Integer> COBBLEMON_WOODCUTTING_XP = Map.ofEntries(
        Map.entry("cobblemon:apricorn_log", 80),
        Map.entry("cobblemon:apricorn_wood", 80),
        Map.entry("cobblemon:stripped_apricorn_log", 80),
        Map.entry("cobblemon:stripped_apricorn_wood", 80),
        Map.entry("cobblemon:apricorn_planks", 30),
        Map.entry("cobblemon:apricorn_leaves", 10),
        Map.entry("cobblemon:saccharine_log", 110),
        Map.entry("cobblemon:saccharine_log_slathered", 120),
        Map.entry("cobblemon:saccharine_wood", 110),
        Map.entry("cobblemon:stripped_saccharine_log", 110),
        Map.entry("cobblemon:stripped_saccharine_wood", 110),
        Map.entry("cobblemon:saccharine_planks", 35),
        Map.entry("cobblemon:saccharine_leaves", 12)
    );

    /** XP per smelted item, by what comes out of the furnace. */
    private static final Map<Item, Integer> SMELTING_XP = Map.ofEntries(
        Map.entry(Items.COAL, 10),
        Map.entry(Items.COPPER_INGOT, 15),
        Map.entry(Items.REDSTONE, 15),
        Map.entry(Items.IRON_INGOT, 25),
        Map.entry(Items.QUARTZ, 25),
        Map.entry(Items.GOLD_INGOT, 35),
        Map.entry(Items.LAPIS_LAZULI, 40),
        Map.entry(Items.DIAMOND, 75),
        Map.entry(Items.EMERALD, 100),
        Map.entry(Items.NETHERITE_SCRAP, 200),
        Map.entry(Items.DEEPSLATE, 5)
    );

    public static final Map<Block, Integer> HERBALISM_XP = Map.ofEntries(
        Map.entry(Blocks.WHEAT, 50),
        Map.entry(Blocks.CARROTS, 50),
        Map.entry(Blocks.POTATOES, 50),
        Map.entry(Blocks.BEETROOTS, 50),
        Map.entry(Blocks.NETHER_WART, 50),
        Map.entry(Blocks.COCOA, 30),
        Map.entry(Blocks.SWEET_BERRY_BUSH, 50),
        Map.entry(Blocks.MELON, 20),
        Map.entry(Blocks.PUMPKIN, 20),
        Map.entry(Blocks.SUGAR_CANE, 30),
        Map.entry(Blocks.CACTUS, 30),
        Map.entry(Blocks.BAMBOO, 10),
        Map.entry(Blocks.KELP, 3)
    );

    public static final List<FishingTreasure> FISHING_TREASURES = List.of(
        fishingTreasure(Items.COD, 1, 60.0),
        fishingTreasure(Items.SALMON, 1, 25.0),
        fishingTreasure(Items.PUFFERFISH, 1, 8.0),
        fishingTreasure(Items.NAME_TAG, 1, 3.0),
        fishingTreasure(Items.ENCHANTED_BOOK, 1, 2.0),
        fishingTreasure(Items.NAUTILUS_SHELL, 1, 2.0)
    );

    public static final List<ExcavationTreasure> EXCAVATION_TREASURES = List.of(
        treasure(Items.HEART_OF_THE_SEA, 1, 9999, 0.01, 90, Blocks.MUD),
        treasure(Items.POTATO, 1, 50, 3.0, 10, Blocks.DIRT, Blocks.MUD),
        treasure(Items.SPYGLASS, 1, 500, 0.1, 7, Blocks.MUD, Blocks.DIRT),
        treasure(Items.STICK, 2, 50, 2.0, 1, Blocks.MUD, Blocks.MUDDY_MANGROVE_ROOTS),
        treasure(Items.FEATHER, 3, 100, 1.0, 5, Blocks.MUD),
        treasure(Items.TRIDENT, 1, 100, 0.02, 40, Blocks.MUD, Blocks.CLAY, Blocks.MUDDY_MANGROVE_ROOTS),
        treasure(Items.CAKE, 1, 3000, 0.05, 75, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.GRASS_BLOCK, Blocks.SAND, Blocks.RED_SAND, Blocks.GRAVEL, Blocks.CLAY, Blocks.MYCELIUM, Blocks.SOUL_SAND, Blocks.SOUL_SOIL),
        treasure(Items.GUNPOWDER, 1, 30, 10.0, 10, Blocks.GRAVEL),
        treasure(Items.BONE, 1, 30, 10.0, 20, Blocks.GRAVEL, Blocks.MUD),
        treasure(Items.APPLE, 1, 100, 0.1, 25, Blocks.GRASS_BLOCK, Blocks.MYCELIUM),
        treasure(Items.SLIME_BALL, 1, 100, 5.0, 15, Blocks.CLAY),
        treasure(Items.BUCKET, 1, 100, 0.1, 50, Blocks.CLAY),
        treasure(Items.NETHERRACK, 1, 30, 0.5, 85, Blocks.GRAVEL),
        treasure(Items.RED_MUSHROOM, 1, 80, 0.5, 50, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.GRASS_BLOCK, Blocks.MYCELIUM, Blocks.MUD),
        treasure(Items.BROWN_MUSHROOM, 1, 80, 0.5, 50, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.GRASS_BLOCK, Blocks.MYCELIUM, Blocks.MUD),
        treasure(Items.EGG, 1, 100, 1.0, 25, Blocks.GRASS_BLOCK),
        treasure(Items.SOUL_SAND, 1, 80, 0.5, 65, Blocks.SAND, Blocks.RED_SAND),
        treasure(Items.CLOCK, 1, 100, 0.1, 50, Blocks.CLAY),
        treasure(Items.COBWEB, 1, 150, 5.0, 75, Blocks.CLAY),
        treasure(Items.STRING, 1, 200, 5.0, 25, Blocks.CLAY),
        treasure(Items.GLOWSTONE_DUST, 1, 80, 5.0, 5, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.GRASS_BLOCK, Blocks.SAND, Blocks.RED_SAND, Blocks.MYCELIUM),
        treasure(Items.MUSIC_DISC_13, 1, 3000, 0.05, 25, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.GRASS_BLOCK, Blocks.SAND, Blocks.RED_SAND, Blocks.GRAVEL, Blocks.CLAY, Blocks.MYCELIUM, Blocks.SOUL_SAND, Blocks.SOUL_SOIL),
        treasure(Items.MUSIC_DISC_CAT, 1, 3000, 0.05, 25, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.GRASS_BLOCK, Blocks.SAND, Blocks.RED_SAND, Blocks.GRAVEL, Blocks.CLAY, Blocks.MYCELIUM, Blocks.SOUL_SAND, Blocks.SOUL_SOIL),
        treasure(Items.DIAMOND, 1, 1000, 0.13, 35, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.GRASS_BLOCK, Blocks.SAND, Blocks.RED_SAND, Blocks.GRAVEL, Blocks.CLAY, Blocks.MYCELIUM, Blocks.SOUL_SAND, Blocks.SOUL_SOIL, Blocks.MUD),
        treasure(Items.COCOA_BEANS, 1, 100, 1.33, 35, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.GRASS_BLOCK, Blocks.MYCELIUM, Blocks.MUD),
        treasure(Items.QUARTZ, 1, 100, 0.5, 85, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.GRASS_BLOCK, Blocks.SAND, Blocks.RED_SAND, Blocks.GRAVEL, Blocks.MYCELIUM, Blocks.SOUL_SAND, Blocks.SOUL_SOIL),
        treasure(Items.NAME_TAG, 1, 3000, 0.05, 25, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.GRASS_BLOCK, Blocks.SAND, Blocks.RED_SAND, Blocks.GRAVEL, Blocks.CLAY, Blocks.MYCELIUM, Blocks.SOUL_SAND, Blocks.SOUL_SOIL)
    );

    private SkillTables() {
    }

    public static int miningSkillXp(Block block) {
        return MINING_XP.getOrDefault(block, COBBLEMON_MINING_XP.getOrDefault(blockId(block), 0));
    }

    public static boolean isOreBlock(Block block) {
        String id = blockId(block);
        return id.endsWith("_ore") || id.contains("_ore_");
    }

    public static int woodcuttingSkillXp(Block block) {
        return WOODCUTTING_XP.getOrDefault(block, COBBLEMON_WOODCUTTING_XP.getOrDefault(blockId(block), 0));
    }

    public static int excavationSkillXp(Block block) {
        return EXCAVATION_XP.getOrDefault(block, 0);
    }

    private static String blockId(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    private static ExcavationTreasure treasure(Item item, int amount, int skillXp, double chancePercent, int unlockLevel, Block... blocks) {
        List<Block> sources = new ArrayList<>(blocks.length);
        for (Block block : blocks) {
            sources.add(block);
        }
        return new ExcavationTreasure(item, amount, skillXp, chancePercent, unlockLevel, sources);
    }

    private static FishingTreasure fishingTreasure(Item item, int amount, double chanceWeight) {
        return new FishingTreasure(item, amount, chanceWeight);
    }

    public static boolean isLeafBlowerTarget(BlockState state) {
        Block block = state.getBlock();
        return block == Blocks.NETHER_WART_BLOCK
            || block == Blocks.WARPED_WART_BLOCK
            || block == Blocks.SHROOMLIGHT
            || block == Blocks.RED_MUSHROOM_BLOCK
            || block == Blocks.BROWN_MUSHROOM_BLOCK
            || state.is(BlockTags.LEAVES);
    }

    public static int archaeologyRank(int level) {
        if (level >= 100) return 8;
        if (level >= 85) return 7;
        if (level >= 75) return 6;
        if (level >= 65) return 5;
        if (level >= 50) return 4;
        if (level >= 35) return 3;
        if (level >= 25) return 2;
        if (level >= 1) return 1;
        return 0;
    }

    /**
     * The shared growth curve for chances and multipliers: rises quickly and reaches {@code maximum} at Lv.300,
     * then keeps creeping up to 120% of it at Lv.1000. Durations do not use this; they keep growing.
     */
    public static double curve(int level, double maximum) {
        if (level <= 0) {
            return 0.0;
        }
        int capped = Math.min(SkillProgress.MAX_LEVEL, level);
        if (capped <= CURVE_PEAK_LEVEL) {
            return maximum * Math.pow((double) capped / CURVE_PEAK_LEVEL, CURVE_EXPONENT);
        }
        double overflow = (double) (capped - CURVE_PEAK_LEVEL) / (SkillProgress.MAX_LEVEL - CURVE_PEAK_LEVEL);
        return maximum * (1.0 + CURVE_OVERFLOW_BONUS * overflow);
    }

    private static final int CURVE_PEAK_LEVEL = 300;
    private static final double CURVE_EXPONENT = 0.6;
    private static final double CURVE_OVERFLOW_BONUS = 0.2;

    /** Whole-number version of {@link #curve}: {@code minimum} at Lv.0, {@code maximum} at Lv.300. */
    public static int curveInt(int level, int minimum, int maximum) {
        return minimum + (int) Math.floor(curve(level, maximum - minimum) + 1.0E-9);
    }

    public static double acrobaticsRollChance(int level) {
        return curve(level, 25.0);
    }

    public static double acrobaticsSkillXp(float damageTaken) {
        return Math.max(40.0, damageTaken * 120.0);
    }

    public static double fishingTreasureHunterChance(int level) {
        return curve(level, 20.0);
    }

    public static double fishingSkillXp(int fishCaughtDelta) {
        return fishCaughtDelta * 250.0;
    }

    public static double swordsBleedChance(int level) {
        return curve(level, 30.0);
    }

    public static int swordsBleedSeconds(int level) {
        return Math.min(6, 2 + (level / 25));
    }

    public static double swordsSkillXp(float damageDealt, boolean kill) {
        double base = Math.max(20.0, damageDealt * 20.0);
        return kill ? base + 100.0 : base;
    }

    public static double herbalismGreenThumbChance(int level) {
        return curve(level, 50.0);
    }

    public static double herbalismFreeReplantChance(int level) {
        return curve(level, 50.0);
    }

    public static double herbalismDoubleDropsChance(int level) {
        return curve(level, 25.0);
    }

    public static int herbalismFarmersDietBonusNutrition(int level) {
        return Math.min(5, curveInt(level, 1, 4));
    }

    public static int growthPulseRadius(int level) {
        return Math.min(6, curveInt(level, 2, 6));
    }

    public static int growthPulseMaxTargets(int level) {
        return 8 + Math.max(0, level) / 5;
    }

    public static double axesArmorImpactChance(int level) {
        return curve(level, 35.0);
    }

    public static int axesArmorImpactSeconds(int level) {
        return Math.min(6, 2 + (level / 25));
    }

    public static double axesSkillXp(float damageDealt, boolean kill) {
        double base = Math.max(20.0, damageDealt * 22.0);
        return kill ? base + 120.0 : base;
    }

    public static double unarmedIronArmChance(int level) {
        return curve(level, 30.0);
    }

    public static double unarmedBaseDamageBonus(int level) {
        return curve(level, 4.0);
    }

    public static double unarmedBlackFlashChance(int level) {
        return curve(level, 5.0);
    }

    public static double unarmedSkillXp(float damageDealt, boolean kill) {
        double base = Math.max(20.0, damageDealt * 20.0);
        return kill ? base + 100.0 : base;
    }

    public static double archeryDazeChance(int level) {
        return curve(level, 25.0);
    }

    public static int archeryDazeSeconds(int level) {
        return Math.min(5, 2 + (level / 30));
    }

    public static double archerySkillXp(float damageDealt, double distance) {
        return Math.max(25.0, damageDealt * 18.0 + Math.min(150.0, distance * 5.0));
    }

    public static double herbalismSkillXp(Block block) {
        return HERBALISM_XP.getOrDefault(block, cobblemonHerbalismSkillXp(block));
    }

    public static double alchemyPotionBountyChance(int level) {
        return curve(level, 25.0);
    }

    public static double alchemySkillXp(ItemStack brewedStack) {
        if (brewedStack.is(Items.LINGERING_POTION)) {
            return 300.0;
        }
        if (brewedStack.is(Items.SPLASH_POTION)) {
            return 250.0;
        }
        return 200.0;
    }

    public static double repairMasteryChance(int level) {
        return curve(level, 25.0);
    }

    public static int repairMasteryRefundLevels(int level, int repairCost) {
        int cap = Math.max(1, 1 + (level / 50));
        return Math.min(repairCost, cap);
    }

    public static double repairSkillXp(ItemStack result, int repairCost) {
        if (!result.isDamageableItem()) {
            return 0.0;
        }
        return Math.max(200.0, repairCost * 125.0);
    }

    public static double smeltingSecondSmeltChance(int level) {
        return curve(level, 30.0);
    }

    /** As in mcMMO, only smelted ores count: food, stone, glass and the like give nothing. */
    public static double smeltingSkillXp(ItemStack outputStack) {
        String id = BuiltInRegistries.ITEM.getKey(outputStack.getItem()).toString();
        int each = id.startsWith("cobblemon:") && id.endsWith("_stone") ? 75 : SMELTING_XP.getOrDefault(outputStack.getItem(), 0);
        return outputStack.getCount() * (double) each;
    }

    public static double trainingBattleExperienceBonusPercent(int level) {
        return curve(level, 15.0);
    }

    public static int trainingBattleExperienceBonusAmount(int level, int baseExperience) {
        return (int) Math.floor(baseExperience * (trainingBattleExperienceBonusPercent(level) / 100.0));
    }

    public static double trainingSkillXpFromBattleExperience(int gainedExperience) {
        return 0.0;
    }

    public static double trainingSkillXpFromLevelGain(int oldLevel, int newLevel) {
        return 0.0;
    }

    public static double trainingSkillXpFromVictory() {
        return 300.0;
    }

    public static int trainingBattleBondFriendshipBonus(int level) {
        return Math.min(12, curveInt(level, 1, 10));
    }

    public static double trainingSecondWindChance(int level) {
        return curve(level, 20.0);
    }

    public static double captureCatchRateBonusPercent(int level) {
        return curve(level, 10.0);
    }

    public static float captureCatchRateBonusMultiplier(int level) {
        return (float) (1.0 + (captureCatchRateBonusPercent(level) / 100.0));
    }

    public static double captureSkillXp(int pokemonLevel, boolean criticalCapture) {
        return captureSkillXp(pokemonLevel, criticalCapture, false, false);
    }

    public static double captureBallSalvageChance(int level) {
        return curve(level, 15.0);
    }

    public static double captureCriticalEyeChance(int level) {
        return curve(level, 5.0);
    }

    public static int breedingEggFriendshipBonus(int level) {
        return Math.min(36, curveInt(level, 1, 30));
    }

    public static int breedingWarmNestFriendshipBonus(int level) {
        return Math.min(12, curveInt(level, 1, 10));
    }

    public static double breedingSkillXpFromEggCollected() {
        return 250.0;
    }

    public static double breedingSkillXpFromEggHatched(int eggCycles) {
        return 150.0 + Math.max(0, eggCycles) * 10.0;
    }

    public static double breedingPerfectPotentialChance(int level) {
        return 0.5 + curve(level, 3.5);
    }

    // ---- 3.0.0: Training ----

    public enum BattleKind { WILD, NPC, PVP }

    /**
     * Training XP for a win: a base by battle kind, plus the opponents' levels and count, scaled by how strong the
     * opponents were next to the player's own team (0.5x to 1.5x).
     */
    public static double trainingVictoryXp(BattleKind kind, double opponentAverageLevel, int opponentCount, double playerAverageLevel) {
        double base = switch (kind) {
            case WILD -> 150.0;
            case NPC -> 300.0;
            case PVP -> 400.0;
        };
        double raw = base + 4.0 * Math.max(1.0, opponentAverageLevel) * Math.min(6, Math.max(1, opponentCount));
        double ratio = playerAverageLevel <= 0.0 ? 1.0 : opponentAverageLevel / playerAverageLevel;
        return raw * Math.max(0.5, Math.min(1.5, ratio));
    }

    public static double trainingTrainerNpcBonusXp() {
        return 250.0;
    }

    public static double rivalSpiritBonusPercent(int level) {
        return curve(level, 50.0);
    }

    public static double typeSpecialistBonusPercent(int level) {
        return curve(level, 50.0);
    }

    public static double evCoachChance(int level) {
        return curve(level, 50.0);
    }

    public static double prizeMoneyBonusPercent(int level) {
        return curve(level, 20.0);
    }

    public static double facilityAceChance(int level) {
        return curve(level, 25.0);
    }

    // ---- 3.0.0: Capture ----

    public static double captureSkillXp(int pokemonLevel, boolean criticalCapture, boolean shiny, boolean newSpecies) {
        double xp = 150.0 + 5.0 * Math.max(1, pokemonLevel);
        if (criticalCapture) {
            xp *= 1.5;
        }
        if (shiny) {
            xp *= 2.0;
        }
        if (newSpecies) {
            xp *= 2.0;
        }
        return xp;
    }

    public static double bountyHunterBonusPercent(int level) {
        return curve(level, 25.0);
    }

    /** Divides the shiny rate ("1 in N"), so 2.0 doubles the odds. */
    public static double shinyCharmMultiplier(int level) {
        return 1.0 + curve(level, 2.0);
    }

    public static double pokedexHunterBonusPercent(int level) {
        return curve(level, 100.0);
    }

    public static int pokedexHunterBalls(int level) {
        return curveInt(level, 1, 3);
    }

    public static int shinySenseRadius(int level) {
        return 32 + (int) curve(level, 32.0);
    }

    public static double ballCrafterChance(int level) {
        return curve(level, 50.0);
    }

    public static double focusThrowMultiplier(int level) {
        return 1.5 + curve(level, 1.0);
    }

    // ---- 3.0.0: Breeding ----

    public static double hiddenTalentChance(int level) {
        return curve(level, 10.0);
    }

    public static int luckyEggLevels(int level) {
        return curveInt(level, 1, 5);
    }

    public static int incubateIvBonus(int level) {
        return curveInt(level, 2, 8);
    }

    // ---- 3.0.0: gathering ----

    public static double stoneCollectorChance(int level) {
        return curve(level, 15.0);
    }

    public static double deepMinerXpBonusPercent(int level) {
        return curve(level, 50.0);
    }

    public static int veinSenseRadius(int level) {
        return curveInt(level, 6, 12);
    }

    public static double foresterChance(int level) {
        return curve(level, 60.0);
    }

    public static double leafBlowerDropChance(int level) {
        return curve(level, 20.0);
    }

    public static double apricornKeeperChance(int level) {
        return curve(level, 10.0);
    }

    public static int lumberjackMaxHaste(int level) {
        return curveInt(level, 1, 3);
    }

    public static double fossilHunterChance(int level) {
        return curve(level, 1.0);
    }

    /** How many fossil kinds Fossil Hunter can find: 4 at first, every kind by Lv.300. */
    public static int fossilHunterVariety(int level, int kinds) {
        return Math.min(kinds, curveInt(level, 4, kinds));
    }

    public static double claySpecialistChance(int level) {
        return curve(level, 50.0);
    }

    public static double mintMasterChance(int level) {
        return curve(level, 50.0);
    }

    public static double foragerChance(int level) {
        return curve(level, 8.0);
    }

    // ---- 3.0.0: Fishing ----

    /** Extra wait-time ticks removed per tick, as a fraction (1.0 = twice as fast). */
    public static double lureMasterSpeed(int level) {
        return curve(level, 1.0);
    }

    public static double shinyLureMultiplier(int level) {
        return 1.0 + curve(level, 2.0);
    }

    public static double anglersBaitSaveChance(int level) {
        return curve(level, 50.0);
    }

    public static int anglersBaitLevels(int level) {
        return curveInt(level, 1, 5);
    }

    public static int fishermansDietBonusNutrition(int level) {
        return Math.min(5, curveInt(level, 1, 4));
    }

    public static double pokeRodSkillXp(int pokemonLevel) {
        return 150.0 + 3.0 * Math.max(1, pokemonLevel);
    }

    // ---- 3.0.0: combat ----

    public static double counterAttackChance(int level) {
        return curve(level, 25.0);
    }

    public static double executionerBonusPercent(int level) {
        return curve(level, 30.0);
    }

    public static double sweepingMasteryPercent(int level) {
        return curve(level, 50.0);
    }

    public static int shieldBreakerDurability(int level) {
        return curveInt(level, 1, 10);
    }

    public static double criticalEdgeBonusPercent(int level) {
        return curve(level, 50.0);
    }

    public static double greaterImpactChance(int level) {
        return curve(level, 20.0);
    }

    public static double greaterImpactDamage(int level) {
        return 1.0 + curve(level, 3.0);
    }

    public static double woodsmansStrengthDamage(int woodcuttingLevel) {
        return curve(woodcuttingLevel, 3.0);
    }

    public static double whirlwindDamageMultiplier(int level) {
        return 0.5 + curve(level, 0.5);
    }

    public static double disarmChance(int level) {
        return curve(level, 10.0);
    }

    public static double arrowDeflectChance(int level) {
        return curve(level, 30.0);
    }

    public static double comboBonusPercentPerHit(int level) {
        return curve(level, 5.0);
    }

    public static double counterStanceDamage(int level) {
        return 2.0 + curve(level, 6.0);
    }

    public static double arrowRetrievalChance(int level) {
        return curve(level, 50.0);
    }

    public static double longShotBonusPercent(int level, double distance) {
        return curve(level, 50.0) * Math.min(1.0, Math.max(0.0, distance) / 40.0);
    }

    public static double quickDrawMultiplier(int level) {
        return 1.0 + curve(level, 0.5);
    }

    public static double piercingShotChance(int level) {
        return curve(level, 30.0);
    }

    public static double dodgeChance(int level) {
        return curve(level, 20.0);
    }

    public static double elytraSkillXp(double blocks) {
        return blocks * 0.5;
    }

    // ---- 3.0.0: crafting ----

    public static double extendedBrewPercent(int level) {
        return curve(level, 50.0);
    }

    public static double catalystSpeed(int level) {
        return curve(level, 0.5);
    }

    public static double splashRadiusMultiplier(int level) {
        return 1.0 + curve(level, 0.5);
    }

    public static double salvageReturnFraction(int level) {
        return 0.25 + curve(level, 0.5);
    }

    public static double superRepairChance(int level) {
        return curve(level, 30.0);
    }

    public static double costCapChance(int level) {
        return Math.min(100.0, curve(level, 100.0));
    }

    public static double fieldRepairPercent(int level) {
        return 10.0 + curve(level, 20.0);
    }

    public static double vanillaXpBoostPercent(int level) {
        return curve(level, 100.0);
    }

    // ---- 3.0.0: Enchanting ----

    public static double enchantingSkillXp(int requiredLevel, int levelsSpent) {
        return 40.0 * Math.max(1, requiredLevel) + 100.0 * Math.max(1, levelsSpent);
    }

    public static double enchantingAnvilSkillXp(int repairCost) {
        return 50.0 * Math.max(1, repairCost);
    }

    public static double arcaneDiscountChance(int level) {
        return curve(level, 50.0);
    }

    public static double lapisSaverChance(int level) {
        return curve(level, 50.0);
    }

    public static double bookwormChance(int level) {
        return curve(level, 20.0);
    }

    public static double disenchantChance(int level) {
        return curve(level, 50.0);
    }

    // ---- 3.0.0: Riding ----

    public static double ridingSkillXp(double blocks) {
        return blocks * 3.0;
    }

    /** Points added to the mount's STAMINA ride stat (capped by the species' own range). */
    public static double staminaSaverBoost(int level) {
        return 5.0 + curve(level, 25.0);
    }

    /** Seconds between full stamina refills while riding. */
    public static double quickRecoverySeconds(int level) {
        return 90.0 - curve(level, 60.0);
    }

    /** Blocks to ride for +1 friendship. */
    public static double ridersBondBlocksPerFriendship(int level) {
        return 200.0 - curve(level, 150.0);
    }

    public static boolean isHerbalismHarvestTarget(BlockState state) {
        Block block = state.getBlock();
        if (!HERBALISM_XP.containsKey(block) && cobblemonHerbalismSkillXp(block) <= 0) {
            return false;
        }

        if (block instanceof CropBlock cropBlock) {
            return cropBlock.isMaxAge(state);
        }

        if (block instanceof NetherWartBlock) {
            return state.getValue(NetherWartBlock.AGE) >= 3;
        }

        if (block instanceof CocoaBlock) {
            return state.getValue(CocoaBlock.AGE) >= 2;
        }

        if (block instanceof SweetBerryBushBlock) {
            return state.getValue(SweetBerryBushBlock.AGE) >= 3;
        }

        return block == Blocks.MELON
            || block == Blocks.PUMPKIN
            || block == Blocks.SUGAR_CANE
            || block == Blocks.CACTUS
            || block == Blocks.BAMBOO
            || block == Blocks.KELP
            || isCobblemonHerbalismHarvestTarget(state);
    }

    public static boolean isNativeCobblemonHarvestTarget(BlockState state) {
        String id = blockId(state.getBlock());
        return id.startsWith("cobblemon:") && (id.endsWith("_berry") || id.endsWith("_apricorn"));
    }

    public static BlockState growthPulseMaturedState(BlockState state) {
        IntegerProperty age = ageProperty(state);
        if (age == null) {
            return null;
        }
        int maximum = age.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(state.getValue(age));
        if (state.getValue(age) >= maximum) {
            return null;
        }
        return state.setValue(age, maximum);
    }

    public static boolean wasRightClickHarvested(BlockState before, BlockState after) {
        if (before.getBlock() != after.getBlock()) {
            return false;
        }

        IntegerProperty beforeAge = ageProperty(before);
        IntegerProperty afterAge = ageProperty(after);
        if (beforeAge == null || afterAge == null || !beforeAge.equals(afterAge)) {
            return false;
        }

        return after.getValue(afterAge) < before.getValue(beforeAge)
            || !isHerbalismHarvestTarget(after);
    }

    public static BlockState replantedState(BlockState harvestedState) {
        Block block = harvestedState.getBlock();

        if (block instanceof CropBlock cropBlock) {
            return cropBlock.getStateForAge(0);
        }

        if (block instanceof NetherWartBlock) {
            return block.defaultBlockState().setValue(NetherWartBlock.AGE, 0);
        }

        if (block instanceof CocoaBlock) {
            return block.defaultBlockState()
                .setValue(CocoaBlock.AGE, 0)
                .setValue(CocoaBlock.FACING, harvestedState.getValue(CocoaBlock.FACING));
        }

        if (block instanceof SweetBerryBushBlock) {
            return block.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 1);
        }

        return cobblemonReplantedState(harvestedState);
    }

    public static BlockState greenThumbReplantedState(BlockState harvestedState, int level, RandomSource random) {
        BlockState replanted = replantedState(harvestedState);
        if (replanted == null) {
            return null;
        }

        int bonusAge = greenThumbBonusAge(level, random);
        if (bonusAge <= 0) {
            return replanted;
        }

        Block block = replanted.getBlock();
        if (block instanceof CropBlock cropBlock) {
            return cropBlock.getStateForAge(Math.min(cropBlock.getMaxAge(), bonusAge));
        }

        if (block instanceof NetherWartBlock) {
            return replanted.setValue(NetherWartBlock.AGE, Math.min(3, bonusAge));
        }

        if (block instanceof CocoaBlock) {
            return replanted.setValue(CocoaBlock.AGE, Math.min(2, bonusAge));
        }

        if (block instanceof SweetBerryBushBlock) {
            return replanted.setValue(SweetBerryBushBlock.AGE, Math.max(1, Math.min(3, bonusAge)));
        }

        BlockState cobblemonState = cobblemonGreenThumbReplantedState(replanted, bonusAge);
        if (cobblemonState != null) {
            return cobblemonState;
        }

        return replanted;
    }

    private static int greenThumbBonusAge(int level, RandomSource random) {
        int targetAge = Math.min(4, level / 200);
        if (targetAge <= 0) {
            return 0;
        }

        double chance = Math.min(100.0, level * (13.3 / 200.0));
        return random.nextDouble() * 100.0 < chance ? targetAge : 0;
    }

    private static int steppedLevel(int level) {
        return Math.max(0, level / 5 * 5);
    }


    private static int cobblemonHerbalismSkillXp(Block block) {
        String id = blockId(block);
        if (!id.startsWith("cobblemon:")) {
            return 0;
        }

        if (id.endsWith("_berry")) {
            return 35;
        }

        if (id.endsWith("_apricorn")) {
            return 30;
        }

        if (id.endsWith("_mint")) {
            return 45;
        }

        return switch (id) {
            case "cobblemon:medicinal_leek", "cobblemon:bugwort" -> 35;
            case "cobblemon:galarica_nut_bush" -> 40;
            case "cobblemon:hearty_grains" -> 50;
            case "cobblemon:revival_herb" -> 60;
            case "cobblemon:big_root", "cobblemon:energy_root", "cobblemon:pep_up_flower" -> 25;
            default -> 0;
        };
    }

    private static boolean isCobblemonHerbalismHarvestTarget(BlockState state) {
        String id = blockId(state.getBlock());
        if (!id.startsWith("cobblemon:")) {
            return false;
        }

        if (id.endsWith("_berry")) {
            return ageAtLeast(state, 5);
        }

        if (id.endsWith("_apricorn")) {
            return ageAtLeast(state, 3);
        }

        if (id.endsWith("_mint")) {
            return ageAtLeast(state, 7);
        }

        return switch (id) {
            case "cobblemon:medicinal_leek", "cobblemon:bugwort", "cobblemon:galarica_nut_bush" -> ageAtLeast(state, 3);
            case "cobblemon:hearty_grains" -> ageAtLeast(state, 6);
            case "cobblemon:revival_herb" -> ageAtLeast(state, 8);
            case "cobblemon:big_root", "cobblemon:energy_root", "cobblemon:pep_up_flower" -> true;
            default -> false;
        };
    }

    private static BlockState cobblemonReplantedState(BlockState harvestedState) {
        String id = blockId(harvestedState.getBlock());
        if (!isCobblemonAutoReplantTarget(id)) {
            return null;
        }

        IntegerProperty age = ageProperty(harvestedState);
        if (age == null) {
            return null;
        }

        return harvestedState.getBlock().defaultBlockState().setValue(age, 0);
    }

    private static BlockState cobblemonGreenThumbReplantedState(BlockState replanted, int bonusAge) {
        String id = blockId(replanted.getBlock());
        if (!isCobblemonAutoReplantTarget(id)) {
            return null;
        }

        IntegerProperty age = ageProperty(replanted);
        if (age == null) {
            return null;
        }

        int maxAge = age.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
        return replanted.setValue(age, Math.min(maxAge, bonusAge));
    }

    private static boolean isCobblemonAutoReplantTarget(String id) {
        if (id.endsWith("_berry") || id.endsWith("_mint")) {
            return true;
        }

        return switch (id) {
            case "cobblemon:medicinal_leek", "cobblemon:bugwort", "cobblemon:galarica_nut_bush", "cobblemon:revival_herb" -> true;
            default -> false;
        };
    }

    private static boolean ageAtLeast(BlockState state, int requiredAge) {
        IntegerProperty age = ageProperty(state);
        if (age == null) {
            return false;
        }

        return state.getValue(age) >= requiredAge;
    }

    private static IntegerProperty ageProperty(BlockState state) {
        for (var property : state.getProperties()) {
            if (property instanceof IntegerProperty integerProperty && "age".equals(integerProperty.getName())) {
                return integerProperty;
            }
        }

        return null;
    }

    public record ExcavationTreasure(Item item, int amount, int skillXp, double chancePercent, int unlockLevel, List<Block> sourceBlocks) {
        public boolean canDropFrom(Block block, int level) {
            return level >= unlockLevel && sourceBlocks.contains(block);
        }
    }

    public record FishingTreasure(Item item, int amount, double chanceWeight) {
    }
}
