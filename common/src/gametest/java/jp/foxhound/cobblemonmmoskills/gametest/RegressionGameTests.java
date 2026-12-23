package jp.foxhound.cobblemonmmoskills.gametest;

import jp.foxhound.cobblemonmmoskills.skill.*;
import jp.foxhound.cobblemonmmoskills.state.SkillPersistentState;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.countInInventory;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.equip;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.manager;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.player;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.setLevel;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.totalXp;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** One test per bug found while reviewing 3.0.0, so none of them comes back. */
public class RegressionGameTests {
    private static final String EMPTY = TestSupport.EMPTY;
    private static final BlockPos SPOT = new BlockPos(3, 2, 3);

    /** Vanilla hands onTake an empty stack on shift-click, so the result has to be found another way. */
    @GameTest(template = EMPTY)
    public void shiftClickingAnAnvilRepairGivesXpAndCostCap(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.REPAIR, 1000);
        equip(helper, player, PassiveType.COST_CAP);
        player.giveExperienceLevels(30);
        helper.setBlock(SPOT, Blocks.ANVIL);
        AnvilMenu menu = new AnvilMenu(1, player.getInventory(),
            ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(SPOT)));
        player.containerMenu = menu;
        ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
        worn.setDamageValue(200);
        menu.getSlot(0).set(worn);
        menu.getSlot(1).set(new ItemStack(Items.IRON_INGOT, 1));
        menu.createResult();
        helper.assertTrue(menu.getSlot(2).hasItem(), "the anvil made nothing");
        // Below the maximum level, where XP is not counted.
        setLevel(player, SkillType.REPAIR, 999);
        double before = totalXp(player, SkillType.REPAIR);

        menu.clicked(2, 0, ClickType.QUICK_MOVE, player);
        ItemStack repaired = find(player, Items.IRON_PICKAXE);
        helper.assertTrue(!repaired.isEmpty(), "the pickaxe did not arrive");
        helper.assertTrue(totalXp(player, SkillType.REPAIR) > before, "no Repair XP");
        helper.assertTrue(repaired.getOrDefault(DataComponents.REPAIR_COST, 0) == 0, "Cost Cap missed the item the player got");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void shiftClickingAPotionExtendsIt(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.ALCHEMY, 300);
        equip(helper, player, PassiveType.EXTENDED_BREW);
        helper.setBlock(SPOT, Blocks.BREWING_STAND);
        BrewingStandBlockEntity stand = helper.getBlockEntity(SPOT);
        ItemStack potion = PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS);
        int normal = duration(potion);
        manager().markAlchemyBrewResult(helper.getLevel(), helper.absolutePos(SPOT), 0, potion);
        stand.setItem(0, potion);
        BrewingStandMenu menu = new BrewingStandMenu(1, player.getInventory(), stand, new SimpleContainerData(2));
        player.containerMenu = menu;

        menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
        ItemStack taken = find(player, Items.POTION);
        helper.assertTrue(!taken.isEmpty(), "the potion did not arrive");
        helper.assertTrue(duration(taken) > normal, "the potion was not extended: " + duration(taken));
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void shiftClickingCraftedBallsCanGiveExtraBalls(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.CAPTURE, 1000);
        equip(helper, player, PassiveType.BALL_CRAFTER);
        Item ball = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("cobblemon", "poke_ball"));
        CraftingMenu menu = new CraftingMenu(1, player.getInventory(),
            ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(SPOT)));
        player.containerMenu = menu;
        int crafted = 0;
        for (int i = 0; i < 200 && countInInventory(player, ball) == crafted; i++) {
            player.getInventory().clearContent();
            menu.getSlot(0).set(new ItemStack(ball, 4));
            menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
            crafted = 4;
        }
        helper.assertTrue(countInInventory(player, ball) > crafted, "never gave an extra ball in 200 shift-clicked crafts");
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 60)
    public void shieldBreakerWearsTheShield(GameTestHelper helper) {
        TestSupport.floor(helper);
        ServerPlayer attacker = player(helper, 3.5, 1.0, 2.5, 0.0F, 0.0F);
        ServerPlayer defender = player(helper, 3.5, 1.0, 4.5, 180.0F, 0.0F);
        setLevel(attacker, SkillType.AXES, 1000);
        equip(helper, attacker, PassiveType.SHIELD_BREAKER);
        attacker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
        defender.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        defender.startUsingItem(InteractionHand.OFF_HAND);
        // Long enough to outlast the invulnerability right after joining.
        for (int i = 0; i < 70; i++) {
            defender.tick();
            defender.doTick();
        }
        helper.assertTrue(defender.isBlocking(), "the defender is not blocking");

        // The test server starts with player versus player off.
        helper.getLevel().getServer().setPvpAllowed(true);
        defender.hurt(attacker.damageSources().playerAttack(attacker), 5.0F);
        int expected = SkillTables.shieldBreakerDurability(1000);
        int damage = defender.getOffhandItem().getDamageValue();
        helper.assertTrue(defender.getHealth() == defender.getMaxHealth(), "the hit was not blocked");
        helper.assertTrue(damage >= expected, "shield damage " + damage + ", Shield Breaker alone should deal " + expected);
        helper.succeed();
    }

    /** One ingot upgrades a whole diamond piece, so returning ingots per plate would multiply netherite. */
    @GameTest(template = EMPTY)
    public void salvagingNetheriteDoesNotMultiplyIngots(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.REPAIR, 1000);
        equip(helper, player, PassiveType.SALVAGE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_CHESTPLATE));
        manager().perks().trySalvage(player);
        int ingots = countInInventory(player, Items.NETHERITE_INGOT);
        helper.assertTrue(ingots <= 1, "one ingot became " + ingots);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void salvageKeepsGearThatWouldReturnNothing(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        equip(helper, player, PassiveType.SALVAGE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        manager().perks().trySalvage(player);
        helper.assertTrue(countInInventory(player, Items.DIAMOND_PICKAXE) + countInInventory(player, Items.DIAMOND) > 0,
            "the pickaxe was destroyed for nothing");
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 60)
    public void foragerIgnoresFlowersThePlayerPlanted(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.HERBALISM, 999);
        equip(helper, player, PassiveType.FORAGER);
        BlockPos pos = helper.absolutePos(SPOT);
        helper.setBlock(SPOT.below(), Blocks.GRASS_BLOCK);
        double before = totalXp(player, SkillType.HERBALISM);
        for (int i = 0; i < 300; i++) {
            helper.setBlock(SPOT, Blocks.POPPY);
            manager().onBlockPlaced(helper.getLevel(), player, pos, Blocks.POPPY.defaultBlockState());
            manager().onBlockBroken(helper.getLevel(), player, pos, Blocks.POPPY.defaultBlockState(), null);
        }
        helper.assertTrue(totalXp(player, SkillType.HERBALISM) == before, "planting and picking the same flower gave XP");
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 60)
    public void breakingSuspiciousSandIsNotBrushing(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        helper.setBlock(SPOT.below(), Blocks.STONE);
        helper.setBlock(SPOT, Blocks.SUSPICIOUS_SAND);
        BlockPos pos = helper.absolutePos(SPOT);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BRUSH));
        double before = totalXp(player, SkillType.EXCAVATION);
        manager().onUseBlock(player, helper.getLevel(), InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        player.gameMode.destroyBlock(pos);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(totalXp(player, SkillType.EXCAVATION) == before, "breaking the sand by hand gave brushing XP");
            helper.succeed();
        });
    }

    /** Thorns damage names the wearer as its source, but it is not a punch. */
    @GameTest(template = EMPTY)
    public void thornsDoesNotSetOffBlackFlash(GameTestHelper helper) {
        TestSupport.floor(helper);
        ServerPlayer player = player(helper);
        TestSupport.activate(helper, player, AbilityType.BLACK_FLASH);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 1, 4));
        zombie.hurt(player.damageSources().thorns(player), 1.0F);
        helper.assertTrue(zombie.isAlive(), "Thorns killed the zombie with a Black Flash");
        helper.assertTrue(manager().getActiveAbilities().isActive(player, AbilityType.BLACK_FLASH), "Thorns used up Black Flash");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void resettingSkillDataUnequipsAbilities(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        AbilityType base = null;
        for (AbilityType ability : AbilityType.values()) {
            if (ability.isBase()) {
                base = ability;
                break;
            }
        }
        equip(helper, player, base);
        SkillPersistentState.get(player.server).reset(player.getUUID());
        helper.assertTrue(manager().getSelectedAbility(player, base.skillType()) == null, base + " is still selected after a reset");
        helper.succeed();
    }

    private static ItemStack find(ServerPlayer player, Item item) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(item)) {
                return player.getInventory().getItem(slot);
            }
        }
        return ItemStack.EMPTY;
    }

    private static int duration(ItemStack potion) {
        for (MobEffectInstance effect : potion.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getAllEffects()) {
            return effect.getDuration();
        }
        return 0;
    }

    /** Stone from lava and water could be mined for XP forever. */
    @GameTest(template = EMPTY)
    public void stoneMadeByLavaGivesNoXp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        helper.setBlock(SPOT.below(), Blocks.STONE);
        helper.setBlock(SPOT, Blocks.WATER);
        helper.setBlock(SPOT.above(), Blocks.LAVA); // flows down: stone
        BlockPos basalt = new BlockPos(6, 2, 6);
        helper.setBlock(basalt.below(), Blocks.SOUL_SOIL);
        helper.setBlock(basalt.east(), Blocks.BLUE_ICE);
        helper.setBlock(basalt, Blocks.LAVA);
        helper.assertBlockPresent(Blocks.BASALT, basalt);
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertBlockPresent(Blocks.STONE, SPOT))
            .thenExecute(() -> {
                helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(SPOT)), "the stone was not broken");
                helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(basalt)), "the basalt was not broken");
            })
            .thenExecuteAfter(10, () -> helper.assertTrue(totalXp(player, SkillType.MINING) == 0.0,
                "generated blocks gave " + totalXp(player, SkillType.MINING) + " XP"))
            .thenSucceed();
    }
}
