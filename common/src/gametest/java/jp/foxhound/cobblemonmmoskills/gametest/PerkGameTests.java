package jp.foxhound.cobblemonmmoskills.gametest;

import jp.foxhound.cobblemonmmoskills.skill.*;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.activate;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.countInInventory;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.countItems;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.equip;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.manager;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.player;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.profile;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.setLevel;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.totalXp;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** Perks and abilities exercised in a real world with a mock player. */
public class PerkGameTests {
    private static final String EMPTY = TestSupport.EMPTY;
    /** NeoForge reports a broken block on the next tick, so block-breaking perks are checked a little later. */
    private static final int CONFIRM_TICKS = 5;

    // ---- Mining / Excavation / Smelting ----

    @GameTest(template = EMPTY)
    public void miningStoneGivesMiningXp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        BlockPos stone = new BlockPos(3, 2, 3);
        helper.setBlock(stone, Blocks.STONE);
        double before = totalXp(player, SkillType.MINING);

        helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(stone)), "block was not broken");
        helper.assertBlockPresent(Blocks.AIR, stone);
        helper.runAfterDelay(CONFIRM_TICKS, () -> {
            helper.assertTrue(totalXp(player, SkillType.MINING) > before, "no Mining XP");
            helper.succeed();
        });
    }

    /** Felling breaks more blocks while a block break is being handled, which used to crash NeoForge servers. */
    @GameTest(template = EMPTY)
    public void treeFellerFellsTheWholeTrunk(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_AXE));
        for (int y = 1; y <= 6; y++) {
            helper.setBlock(new BlockPos(3, y, 3), Blocks.OAK_LOG);
        }
        activate(helper, player, AbilityType.TREE_FELLER);
        double before = totalXp(player, SkillType.WOODCUTTING);

        player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(3, 1, 3)));
        helper.runAfterDelay(5, () -> {
            for (int y = 1; y <= 6; y++) {
                helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, y, 3));
            }
            helper.assertTrue(totalXp(player, SkillType.WOODCUTTING) > before, "no Woodcutting XP");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public void wideBreakerMinesThreeByThree(GameTestHelper helper) {
        // Player looks south (+Z) at a 3x3 stone wall.
        ServerPlayer player = player(helper, 3.5, 2.0, 1.5, 0.0F, 0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        for (int x = 2; x <= 4; x++) {
            for (int y = 2; y <= 4; y++) {
                helper.setBlock(new BlockPos(x, y, 4), Blocks.STONE);
            }
        }
        activate(helper, player, AbilityType.WIDE_BREAKER);

        player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(3, 3, 4)));
        helper.runAfterDelay(CONFIRM_TICKS, () -> {
        for (int x = 2; x <= 4; x++) {
            for (int y = 2; y <= 4; y++) {
                helper.assertBlockPresent(Blocks.AIR, new BlockPos(x, y, 4));
            }
        }
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public void earthmoverDigsThreeByThree(GameTestHelper helper) {
        // Player looks straight down at a 3x3 patch of dirt.
        ServerPlayer player = player(helper, 3.5, 3.0, 3.5, 0.0F, 90.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SHOVEL));
        for (int x = 2; x <= 4; x++) {
            for (int z = 2; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.DIRT);
            }
        }
        activate(helper, player, AbilityType.EARTHMOVER);

        player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(3, 1, 3)));
        helper.runAfterDelay(CONFIRM_TICKS, () -> {
        for (int x = 2; x <= 4; x++) {
            for (int z = 2; z <= 4; z++) {
                helper.assertBlockPresent(Blocks.AIR, new BlockPos(x, 1, z));
            }
        }
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public void fluxMiningDropsSmeltedOre(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        BlockPos ore = new BlockPos(3, 2, 3);
        helper.setBlock(ore, Blocks.IRON_ORE);
        activate(helper, player, AbilityType.FLUX_MINING);
        double smeltingBefore = totalXp(player, SkillType.SMELTING);

        player.gameMode.destroyBlock(helper.absolutePos(ore));
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(countItems(helper, ore, 2.0, Items.IRON_INGOT) >= 1, "no iron ingot dropped");
            helper.assertTrue(countItems(helper, ore, 2.0, Items.RAW_IRON) == 0, "raw iron was not smelted");
            helper.assertTrue(totalXp(player, SkillType.SMELTING) > smeltingBefore, "no Smelting XP");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public void leafBlowerBreaksLeavesInstantly(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
        BlockPos leaves = new BlockPos(3, 2, 3);
        helper.setBlock(leaves, Blocks.OAK_LEAVES);
        equip(helper, player, PassiveType.LEAF_BLOWER);

        manager().onAttackBlock(player, helper.getLevel(), InteractionHand.MAIN_HAND, helper.absolutePos(leaves), net.minecraft.core.Direction.UP);
        helper.assertBlockPresent(Blocks.AIR, leaves);
        helper.succeed();
    }

    // ---- Prestige ----

    @GameTest(template = EMPTY)
    public void prestigeGivesOneTicketAndTheLotteryUnlocksOnePerk(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        helper.assertTrue(manager().prestige(player, SkillType.MINING) == null, "prestige below Lv.100 must fail");
        setLevel(player, SkillType.MINING, 100);
        int lockedBefore = profile(player).lockedPerks(SkillType.MINING).size();

        SkillManager.PrestigeResult result = manager().prestige(player, SkillType.MINING);
        helper.assertTrue(result != null, "prestige failed at Lv.100");
        helper.assertTrue(result.stars() == 1, "expected 1 star, got " + result.stars());
        helper.assertTrue(result.ticketGranted() && profile(player).getTickets(SkillType.MINING) == 1, "expected exactly one ticket");
        helper.assertTrue(profile(player).lockedPerks(SkillType.MINING).size() == lockedBefore, "prestige must not unlock by itself");

        SkillPerk drawn = manager().drawLottery(player, SkillType.MINING);
        helper.assertTrue(drawn != null && !drawn.isBase(), "the lottery unlocked nothing");
        helper.assertTrue(profile(player).isUnlocked(drawn), "the drawn perk is not unlocked");
        helper.assertTrue(profile(player).lockedPerks(SkillType.MINING).size() == lockedBefore - 1, "pool did not shrink");
        helper.assertTrue(profile(player).getTickets(SkillType.MINING) == 0, "the ticket was not used");
        helper.assertTrue(manager().drawLottery(player, SkillType.MINING) == null, "drew without a ticket");
        helper.assertTrue(profile(player).getProgress(SkillType.MINING).level() == 0, "level was not reset");

        double before = totalXp(player, SkillType.MINING);
        manager().awardSkillXp(player, SkillType.MINING, 100.0);
        double gained = totalXp(player, SkillType.MINING) - before;
        helper.assertTrue(Math.abs(gained - 101.0) < 1e-6, "+1% XP per star expected, gained " + gained);
        helper.succeed();
    }

    // ---- Combat ----

    @GameTest(template = EMPTY)
    public void executionerHitsLowHealthTargetsHarder(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        setLevel(player, SkillType.SWORDS, 300);
        equip(helper, player, PassiveType.EXECUTIONER);

        Pig healthy = helper.spawn(EntityType.PIG, new BlockPos(5, 2, 5));
        Pig wounded = helper.spawn(EntityType.PIG, new BlockPos(6, 2, 6));
        wounded.setHealth(3.0F);
        healthy.hurt(player.damageSources().playerAttack(player), 1.0F);
        wounded.hurt(player.damageSources().playerAttack(player), 1.0F);
        float healthyLoss = healthy.getMaxHealth() - healthy.getHealth();
        float woundedLoss = 3.0F - wounded.getHealth();
        helper.assertTrue(woundedLoss > healthyLoss * 1.2F, "Executioner bonus missing: " + healthyLoss + " vs " + woundedLoss);
        helper.succeed();
    }

    /** A ticket belongs to the skill that was prestiged: no other skill can use it, and it only unlocks that skill's perks. */
    @GameTest(template = EMPTY)
    public void aTicketOnlyWorksForItsOwnSkill(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.MINING, 100);
        helper.assertTrue(manager().prestige(player, SkillType.MINING).ticketGranted(), "no ticket");
        for (SkillType skill : SkillType.values()) {
            boolean own = skill == SkillType.MINING;
            helper.assertTrue(profile(player).getTickets(skill) == (own ? 1 : 0), skill + " has the wrong number of tickets");
            if (!own) {
                helper.assertTrue(manager().drawLottery(player, skill) == null, skill + " used a Mining ticket");
            }
        }
        SkillPerk drawn = manager().drawLottery(player, SkillType.MINING);
        helper.assertTrue(drawn != null && drawn.skillType() == SkillType.MINING, "the Mining ticket drew " + drawn);
        helper.succeed();
    }

    /** Exactly the table's XP, once per block. */
    @GameTest(template = EMPTY)
    public void eachMinedBlockGivesItsXpOnce(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        double expected = 0.0;
        int x = 1;
        for (var block : java.util.List.of(Blocks.STONE, Blocks.COAL_ORE, Blocks.IRON_ORE, Blocks.DEEPSLATE_DIAMOND_ORE)) {
            BlockPos pos = new BlockPos(x++, 2, 3);
            helper.setBlock(pos, block);
            helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(pos)), block + " was not broken");
            expected += SkillTables.miningSkillXp(block);
        }
        double total = expected;
        helper.runAfterDelay(CONFIRM_TICKS + 5, () -> {
            helper.assertTrue(totalXp(player, SkillType.MINING) == total, "expected " + total + " XP, got " + totalXp(player, SkillType.MINING));
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public void lotteryDrawsEveryPerkOnceWithoutDuplicates(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        int locked = profile(player).lockedPerks(SkillType.UNARMED).size();
        manager().setTickets(player, SkillType.UNARMED, locked + 2);
        java.util.Set<SkillPerk> seen = new java.util.HashSet<>();
        for (int i = 0; i < locked; i++) {
            SkillPerk drawn = manager().drawLottery(player, SkillType.UNARMED);
            helper.assertTrue(drawn != null && seen.add(drawn), "duplicate or missing draw: " + drawn);
        }
        helper.assertTrue(profile(player).lockedPerks(SkillType.UNARMED).isEmpty(), "perks left locked");
        helper.assertTrue(manager().drawLottery(player, SkillType.UNARMED) == null, "drew from an empty pool");

        // With nothing left to draw, prestige gives no ticket.
        setLevel(player, SkillType.UNARMED, 100);
        helper.assertTrue(!manager().prestige(player, SkillType.UNARMED).ticketGranted(), "ticket given for an empty pool");
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 150)
    public void blackFlashGivesTheFiveMinuteBuff(GameTestHelper helper) {
        helper.getLevel().getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        ServerPlayer player = player(helper, 3.5, 2.0, 3.5, 0.0F, 0.0F);
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            setLevel(player, SkillType.UNARMED, 100);
            activate(helper, player, AbilityType.BLACK_FLASH);
            Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 5));
            zombie.setNoAi(true);
            player.attack(zombie);
            helper.assertTrue(zombie.isDeadOrDying(), "Black Flash did not land");
            for (var effect : java.util.List.of(MobEffects.ABSORPTION, MobEffects.DAMAGE_RESISTANCE, MobEffects.REGENERATION, MobEffects.FIRE_RESISTANCE)) {
                MobEffectInstance instance = player.getEffect(effect);
                helper.assertTrue(instance != null && instance.getDuration() > 5900, "missing 5-minute " + effect.getRegisteredName());
            }
            helper.assertTrue(player.getEffect(MobEffects.REGENERATION).getAmplifier() == 1, "Regeneration must be level II");
            helper.succeed();
        });
    }

    // A freshly joined player ignores damage for 60 ticks; damage tests start after that.
    private static final int SPAWN_PROTECTION_TICKS = 65;

    @GameTest(template = EMPTY, timeoutTicks = 150)
    public void counterStanceHitsBack(GameTestHelper helper) {
        // The test world is Peaceful, where mob damage becomes 0 before any hook runs.
        helper.getLevel().getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        ServerPlayer player = player(helper);
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            activate(helper, player, AbilityType.COUNTER_STANCE);
            Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 3));
            zombie.setNoAi(true);
            helper.assertTrue(player.hurt(player.damageSources().mobAttack(zombie), 2.0F), "the player took no damage at all");
            helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "the attacker was not hit back");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public void whirlwindHitsNearbyHostiles(GameTestHelper helper) {
        ServerPlayer player = player(helper, 3.5, 2.0, 3.5, 0.0F, 0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(5, 2, 3));
        zombie.setNoAi(true);
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(3, 2, 5));

        activate(helper, player, AbilityType.WHIRLWIND);
        helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "hostile mob was not hit");
        helper.assertTrue(pig.getHealth() == pig.getMaxHealth(), "passive mob must not be hit");
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 150)
    public void leapGivesJumpBoostAndStopsFallDamage(GameTestHelper helper) {
        ServerPlayer leaper = player(helper);
        ServerPlayer control = player(helper);
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            activate(helper, leaper, AbilityType.LEAP);
            helper.assertTrue(control.hurt(control.damageSources().fall(), 6.0F), "control player took no fall damage");
            helper.assertTrue(!leaper.hurt(leaper.damageSources().fall(), 6.0F), "fall damage was not cancelled");
            helper.assertTrue(leaper.getHealth() == leaper.getMaxHealth(), "Leap player lost health");
        });
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS + 3, () -> {
            helper.assertTrue(leaper.hasEffect(MobEffects.JUMP), "no Jump Boost while Leap is active");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public void bladeDanceGivesHaste(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        activate(helper, player, AbilityType.BLADE_DANCE);
        helper.runAfterDelay(3, () -> {
            MobEffectInstance haste = player.getEffect(MobEffects.DIG_SPEED);
            helper.assertTrue(haste != null && haste.getAmplifier() == 2, "no Haste III while Blade Dance is active");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public void volleyFiresThreeArrows(GameTestHelper helper) {
        ServerPlayer player = player(helper, 3.5, 2.0, 1.5, 0.0F, 0.0F);
        ItemStack bow = new ItemStack(Items.BOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        player.getInventory().add(new ItemStack(Items.ARROW, 16));
        activate(helper, player, AbilityType.VOLLEY);

        bow.releaseUsing(helper.getLevel(), player, bow.getUseDuration(player) - 20);
        AABB around = new AABB(player.blockPosition()).inflate(6.0);
        int arrows = helper.getLevel().getEntitiesOfClass(AbstractArrow.class, around).size();
        helper.assertTrue(arrows >= 3, "expected 3 arrows, found " + arrows);
        helper.succeed();
    }

    // ---- Crafting stations ----

    @GameTest(template = EMPTY)
    public void fieldRepairRestoresWornGear(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack chestplate = new ItemStack(Items.IRON_CHESTPLATE);
        chestplate.setDamageValue(150);
        player.setItemSlot(EquipmentSlot.CHEST, chestplate);
        activate(helper, player, AbilityType.FIELD_REPAIR);
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).getDamageValue() < 150, "armor was not repaired");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void salvageBreaksGearIntoMaterial(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.REPAIR, 1000);
        equip(helper, player, PassiveType.SALVAGE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));

        helper.assertTrue(manager().perks().trySalvage(player), "salvage refused");
        helper.assertTrue(countInInventory(player, Items.IRON_PICKAXE) == 0, "the pickaxe was not consumed");
        helper.assertTrue(countInInventory(player, Items.IRON_INGOT) >= 1, "no iron ingots returned");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void grindstoneGivesRepairXp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Holder<Enchantment> sharpness = helper.getLevel().registryAccess()
            .registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SHARPNESS);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(sharpness, 3);

        GrindstoneMenu menu = new GrindstoneMenu(1, player.getInventory(),
            ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(new BlockPos(3, 2, 3))));
        player.containerMenu = menu;
        menu.getSlot(GrindstoneMenu.INPUT_SLOT).set(sword);
        ItemStack result = menu.getSlot(GrindstoneMenu.RESULT_SLOT).getItem();
        helper.assertTrue(!result.isEmpty(), "grindstone produced nothing");
        double before = totalXp(player, SkillType.REPAIR);

        menu.getSlot(GrindstoneMenu.RESULT_SLOT).onTake(player, result);
        helper.assertTrue(totalXp(player, SkillType.REPAIR) > before, "grindstone hook did not run (no Repair XP)");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void enchantingGivesXpAndArcaneDiscountRefunds(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.ENCHANTING, 500);
        equip(helper, player, PassiveType.ARCANE_DISCOUNT);
        double before = totalXp(player, SkillType.ENCHANTING);
        for (int i = 0; i < 200 && player.experienceLevel == 0; i++) {
            manager().perks().onEnchanted(player, new ItemStack(Items.BOOK), 30, 2);
        }
        helper.assertTrue(totalXp(player, SkillType.ENCHANTING) > before, "no Enchanting XP");
        helper.assertTrue(player.experienceLevel > 0, "Arcane Discount never refunded a level in 200 tries");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void extendedBrewLengthensPotions(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.ALCHEMY, 300);
        equip(helper, player, PassiveType.EXTENDED_BREW);
        ItemStack potion = PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS);
        int before = firstDuration(potion);

        manager().perks().extendBrew(player, potion);
        int after = firstDuration(potion);
        helper.assertTrue(after > before, "duration " + before + " -> " + after);
        manager().perks().extendBrew(player, potion);
        helper.assertTrue(firstDuration(potion) == after, "a potion must only be extended once");
        helper.succeed();
    }

    private static int firstDuration(ItemStack potion) {
        for (MobEffectInstance effect : potion.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getAllEffects()) {
            return effect.getDuration();
        }
        return 0;
    }

    @GameTest(template = EMPTY)
    public void fishermansDietAddsFood(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.FISHING, 300);
        equip(helper, player, PassiveType.FISHERMANS_DIET);
        player.getFoodData().setFoodLevel(2);

        new ItemStack(Items.COOKED_COD).finishUsingItem(helper.getLevel(), player);
        // Cooked cod alone restores 5.
        helper.assertTrue(player.getFoodData().getFoodLevel() > 7, "food level only " + player.getFoodData().getFoodLevel());
        helper.succeed();
    }

    // ---- Cobblemon items ----

    @GameTest(template = EMPTY)
    public void ballCrafterGivesExtraBalls(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Item pokeBall = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("cobblemon", "poke_ball"));
        helper.assertTrue(pokeBall != Items.AIR, "Cobblemon poke_ball item not found");
        setLevel(player, SkillType.CAPTURE, 1000);
        equip(helper, player, PassiveType.BALL_CRAFTER);
        for (int i = 0; i < 200 && countInInventory(player, pokeBall) == 0; i++) {
            manager().perks().onCrafted(player, new ItemStack(pokeBall));
        }
        helper.assertTrue(countInInventory(player, pokeBall) > 0, "Ball Crafter never gave a ball in 200 crafts");
        helper.succeed();
    }

    // ---- Every ability ----

    /** Each ability, unlocked and selected, activates without errors (NEXT_BATTLE ones only prepare). */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public void everyAbilityActivates(GameTestHelper helper) {
        StringBuilder failures = new StringBuilder();
        for (AbilityType ability : AbilityType.values()) {
            ServerPlayer player = player(helper);
            try {
                equip(helper, player, ability);
                boolean activated = manager().activateSelectedAbility(player, ability.skillType());
                if (!activated) {
                    failures.append(ability).append(": did not activate\n");
                } else if (ability.activationMode() == AbilityActivationMode.TIMED
                    && !manager().getActiveAbilities().isActive(player, ability)) {
                    failures.append(ability).append(": not active after activation\n");
                }
            } catch (Throwable error) {
                failures.append(ability).append(": ").append(error).append('\n');
            }
        }
        helper.assertTrue(failures.isEmpty(), failures.toString());
        // Run a few ticks with everything active so the per-tick effects run too.
        helper.runAfterDelay(25, helper::succeed);
    }

    @GameTest(template = EMPTY)
    public void blocksStillBreakNormallyWithEveryPassiveEquipped(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        for (PassiveType passive : PassiveType.values()) {
            profile(player).unlock(passive);
            profile(player).setPrestige(passive.skillType(), 3);
            manager().selectPassiveAbility(player, passive);
        }
        Block[] blocks = {Blocks.STONE, Blocks.DEEPSLATE_IRON_ORE, Blocks.OAK_LOG, Blocks.DIRT, Blocks.CLAY, Blocks.OAK_LEAVES, Blocks.SHORT_GRASS};
        Item[] tools = {Items.DIAMOND_PICKAXE, Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_SHOVEL, Items.DIAMOND_AXE, Items.AIR};
        for (int i = 0; i < blocks.length; i++) {
            BlockPos pos = new BlockPos(1 + i % 6, 2, 3 + i / 6);
            helper.setBlock(pos.below(), Blocks.GRASS_BLOCK);
            helper.setBlock(pos, blocks[i]);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(tools[i]));
            player.gameMode.destroyBlock(helper.absolutePos(pos));
            helper.assertBlockNotPresent(blocks[i], pos);
        }
        helper.runAfterDelay(5, helper::succeed);
    }
}
