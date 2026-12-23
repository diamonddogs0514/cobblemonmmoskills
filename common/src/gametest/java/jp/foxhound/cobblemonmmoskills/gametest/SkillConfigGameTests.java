package jp.foxhound.cobblemonmmoskills.gametest;

import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.EMPTY;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.activate;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.equip;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.manager;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.player;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.profile;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.setLevel;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.totalXp;

import java.io.IOException;
import java.nio.file.Files;
import java.util.EnumSet;
import java.util.Set;
import jp.foxhound.cobblemonmmoskills.config.SkillConfig;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.Action;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.View;
import jp.foxhound.cobblemonmmoskills.skill.AbilityType;
import jp.foxhound.cobblemonmmoskills.skill.Leaderboard;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Skills turned off in the config. The setting is global, so every test turns everything on again before it returns. */
public class SkillConfigGameTests {
    private static final BlockPos SPOT = new BlockPos(3, 1, 3);

    @GameTest(template = EMPTY)
    public void aDisabledSkillGivesNothingButKeepsItsProgress(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.MINING, 200);
        manager().setTickets(player, SkillType.MINING, 1);
        activate(helper, player, AbilityType.SUPER_BREAKER);
        equip(helper, player, PassiveType.MINING_DOUBLE_DROPS);
        double xp = totalXp(player, SkillType.MINING);
        try {
            SkillConfig.setDisabled(Set.of(SkillType.MINING));
            mine(helper, player);
            helper.assertTrue(totalXp(player, SkillType.MINING) == xp, "a disabled skill gave XP");
            helper.assertTrue(!manager().isPassiveEquipped(player, PassiveType.MINING_DOUBLE_DROPS), "its passive still works");
            helper.assertTrue(manager().getSelectedPassives(player, SkillType.MINING).isEmpty(), "its passive is still listed");
            helper.assertTrue(!manager().getActiveAbilities().isActive(player, AbilityType.SUPER_BREAKER), "its running ability still works");
            helper.assertTrue(!manager().activateSelectedAbility(player, SkillType.MINING), "its ability could be activated");
            helper.assertTrue(!manager().selectActiveAbility(player, AbilityType.SUPER_BREAKER), "its ability could be selected");
            helper.assertTrue(manager().prestige(player, SkillType.MINING) == null, "it could be prestiged");
            helper.assertTrue(manager().drawLottery(player, SkillType.MINING) == null, "its ticket could be used");
            manager().awardSkillXp(player, SkillType.FISHING, 10.0);
            helper.assertTrue(totalXp(player, SkillType.FISHING) == 10.0, "another skill stopped too");
        } finally {
            SkillConfig.setDisabled(Set.of());
        }
        helper.assertTrue(profile(player).getProgress(SkillType.MINING).level() == 200 && profile(player).getTickets(SkillType.MINING) == 1,
            "the progress was lost");
        helper.assertTrue(manager().isPassiveEquipped(player, PassiveType.MINING_DOUBLE_DROPS), "the loadout was lost");
        mine(helper, player);
        helper.assertTrue(totalXp(player, SkillType.MINING) > xp, "no XP after turning it on again");
        helper.succeed();
    }

    private static void mine(GameTestHelper helper, ServerPlayer player) {
        helper.setBlock(SPOT, Blocks.DIAMOND_ORE);
        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
        manager().onBlockBroken(helper.getLevel(), player, helper.absolutePos(SPOT), Blocks.DIAMOND_ORE.defaultBlockState(), null);
        helper.setBlock(SPOT, Blocks.AIR);
    }

    @GameTest(template = EMPTY)
    public void disabledSkillsAreHiddenFromTheScreens(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.MINING, 50);
        setLevel(player, SkillType.FISHING, 7);
        profile(player).setPrestige(SkillType.MINING, 2);
        try {
            SkillConfig.setDisabled(Set.of(SkillType.MINING));
            var tree = SkillTreeNetwork.snapshot(player, SkillType.FISHING, View.TREE);
            helper.assertTrue(tree.skills().size() == SkillType.values().length - 1
                && tree.skills().stream().noneMatch(skill -> skill.id().equals("MINING")), "the tree shows it");
            var ranking = SkillTreeNetwork.ranking(player, Leaderboard.tabForSkill(SkillType.MINING));
            helper.assertTrue(ranking.tab() == Leaderboard.OVERALL_TAB && !ranking.skills().contains(SkillType.MINING), "the leaderboard shows it");
            helper.assertTrue(Leaderboard.level(profile(player), null) == 7 && Leaderboard.stars(profile(player), null) == 0,
                "the totals count it");
            // Clicks from a screen that was open while it was turned off, then with nothing left to show.
            for (Set<SkillType> off : java.util.List.of(Set.of(SkillType.MINING), EnumSet.allOf(SkillType.class))) {
                SkillConfig.setDisabled(off);
                for (Action action : Action.values()) {
                    SkillTreeNetwork.handle(player, new SkillTreeNetwork.Click(action.name(), "MINING", "MINING_DOUBLE_DROPS", ""));
                }
            }
            helper.assertTrue(SkillTreeNetwork.open(player), "with every skill off, the player should only get a message");
        } finally {
            SkillConfig.setDisabled(Set.of());
        }
        helper.succeed();
    }

    /** The real file in the server's config folder, read again by the command, also from the console. */
    @GameTest(template = EMPTY)
    public void theReloadCommandAppliesTheFile(GameTestHelper helper) throws IOException {
        ServerPlayer player = player(helper);
        CommandSourceStack console = helper.getLevel().getServer().createCommandSourceStack();
        CommandSourceStack user = player.createCommandSourceStack();
        var root = helper.getLevel().getServer().getCommands().getDispatcher().getRoot();
        String original = Files.readString(SkillConfig.file());
        try {
            Files.writeString(SkillConfig.file(), original.replace("\"mining\": true", "\"mining\": false"));
            run(console, "mmoskills reload");
            helper.assertTrue(!SkillConfig.isEnabled(SkillType.MINING), "the file was not applied");
            helper.assertTrue(!root.getChild("mining").canUse(user) && root.getChild("fishing").canUse(user), "/mining should be hidden");
            helper.assertTrue(!root.getChild("mmoskills").getChild("reload").canUse(user), "every player may reload");
            Files.writeString(SkillConfig.file(), "{ broken");
            run(console, "mmoskills reload");
            helper.assertTrue(!SkillConfig.isEnabled(SkillType.MINING), "a broken file changed the settings");
        } finally {
            Files.writeString(SkillConfig.file(), original);
            run(console, "mmoskills reload");
        }
        helper.assertTrue(SkillConfig.isEnabled(SkillType.MINING) && root.getChild("mining").canUse(user), "it did not come back");
        helper.succeed();
    }

    private static void run(CommandSourceStack source, String command) {
        source.getServer().getCommands().performPrefixedCommand(source, command);
    }
}
