package jp.foxhound.cobblemonmmoskills.gametest;

import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.EMPTY;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.manager;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.player;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.profile;

import io.netty.buffer.Unpooled;
import java.util.List;
import jp.foxhound.cobblemonmmoskills.item.SkillBookItem;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.Action;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.ShowTree;
import jp.foxhound.cobblemonmmoskills.skill.Leaderboard;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.PerkCatalog;
import jp.foxhound.cobblemonmmoskills.skill.PlayerSkillProfile;
import jp.foxhound.cobblemonmmoskills.skill.SkillPerk;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;

/** The skill book and the server side of the skill screens. The screens themselves are covered by the client check. */
public class SkillTreeGameTests {
    private static void click(ServerPlayer player, Action action, SkillType skill, String perk, String other) {
        SkillTreeNetwork.handle(player, new SkillTreeNetwork.Click(action.name(), skill.name(), perk, other));
    }

    @GameTest(template = EMPTY)
    public void skillBookIsCraftedAndKeptWhenUsed(GameTestHelper helper) {
        var input = CraftingInput.of(2, 1, List.of(new ItemStack(Items.BOOK), new ItemStack(Items.IRON_INGOT)));
        var level = helper.getLevel();
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        ItemStack book = recipe.map(found -> found.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(book.is(BuiltInRegistries.ITEM.get(SkillBookItem.ID)) && !book.isEmpty(), "book + iron ingot made " + book);

        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, book);
        var result = player.gameMode.useItem(player, level, book, InteractionHand.MAIN_HAND);
        helper.assertTrue(result.consumesAction(), "using the book gave " + result);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "the book was used up");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void theTreeSurvivesTheNetwork(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        for (SkillType skill : SkillType.values()) {
            ShowTree tree = SkillTreeNetwork.snapshot(player, skill, SkillTreeNetwork.View.TREE);
            helper.assertTrue(tree.skills().size() == SkillType.values().length, "skills are missing");
            int perks = PerkCatalog.passives(skill).size() + PerkCatalog.abilities(skill).size();
            helper.assertTrue(tree.perks().size() == perks, skill + " shows " + tree.perks().size() + " of " + perks + " perks");
            RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
            ShowTree.CODEC.encode(buf, tree);
            helper.assertTrue(ShowTree.CODEC.decode(buf).equals(tree), skill + " changed on the way");
            helper.assertTrue(buf.readableBytes() == 0, skill + " left bytes unread");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void clicksEquipSwapAndRejectBadRequests(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        SkillType skill = SkillType.MINING;
        List<PassiveType> passives = PerkCatalog.passives(skill);
        PassiveType base = PerkCatalog.basePassive(skill);
        List<PassiveType> others = passives.stream().filter(passive -> passive != base).toList();
        PassiveType second = others.get(0);
        PassiveType third = others.get(1);
        manager().clearPassiveAbility(player, skill);

        click(player, Action.TOGGLE, skill, second.name(), "");
        helper.assertTrue(!manager().isPassiveEquipped(player, second), "a locked passive was equipped");
        profile(player).setPrestige(skill, PlayerSkillProfile.SECOND_PASSIVE_SLOT_PRESTIGE);
        profile(player).unlock(second);
        click(player, Action.TOGGLE, skill, base.name(), "");
        click(player, Action.TOGGLE, skill, second.name(), "");
        helper.assertTrue(equipped(player, base, second), "both slots should be filled");

        click(player, Action.SWAP, skill, third.name(), base.name());
        helper.assertTrue(equipped(player, base, second), "a locked passive was swapped in");
        profile(player).unlock(third);
        click(player, Action.SWAP, skill, third.name(), base.name());
        helper.assertTrue(equipped(player, second, third), "the swap did not replace the picked passive");
        click(player, Action.TOGGLE, skill, third.name(), "");
        helper.assertTrue(!manager().isPassiveEquipped(player, third), "clicking an equipped passive should unequip it");

        // Nonsense from a modified client must do nothing.
        SkillTreeNetwork.handle(player, new SkillTreeNetwork.Click("BOGUS", skill.name(), "", ""));
        SkillTreeNetwork.handle(player, new SkillTreeNetwork.Click(Action.TOGGLE.name(), "BOGUS", "", ""));
        click(player, Action.TOGGLE, SkillType.FISHING, base.name(), "");
        click(player, Action.SWAP, skill, "BOGUS", second.name());
        helper.assertTrue(manager().getSelectedPassives(player, skill).equals(List.of(second)), "a bad request changed the loadout");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void drawingUsesOneTicketAndIsAnnouncedOnce(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        SkillType skill = SkillType.MINING;
        int locked = profile(player).lockedPerks(skill).size();
        click(player, Action.DRAW, skill, "", "");
        helper.assertTrue(profile(player).lockedPerks(skill).size() == locked, "a perk was drawn without a ticket");

        manager().setTickets(player, skill, 2);
        click(player, Action.DRAW, skill, "", "");
        helper.assertTrue(profile(player).getTickets(skill) == 1, "the draw should use one ticket");
        helper.assertTrue(profile(player).lockedPerks(skill).size() == locked - 1, "the draw should unlock one perk");
        click(player, Action.DRAW_SEEN, skill, "", "");
        click(player, Action.DRAW_SEEN, skill, "", "");
        helper.assertTrue(profile(player).getTickets(skill) == 1 && profile(player).lockedPerks(skill).size() == locked - 1,
            "watching the animation changed something");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void prestigeNeedsLevel100(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        SkillType skill = SkillType.RIDING;
        TestSupport.setLevel(player, skill, 99);
        click(player, Action.PRESTIGE, skill, "", "");
        helper.assertTrue(profile(player).getPrestige(skill) == 0, "prestiged at level 99");
        TestSupport.setLevel(player, skill, 100);
        click(player, Action.PRESTIGE, skill, "", "");
        helper.assertTrue(profile(player).getPrestige(skill) == 1, "the prestige did not happen");
        helper.assertTrue(profile(player).getProgress(skill).level() == 0, "the level was not reset");
        helper.succeed();
    }

    /** Counts the title packets that really go out to the player. */
    @GameTest(template = EMPTY)
    public void theLevelUpTitleCanBeTurnedOff(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        SkillType skill = SkillType.FISHING;
        helper.assertTrue(titlesOnLevelUp(player, skill) == 1, "the title should be on at first");
        click(player, Action.LEVEL_UP_TITLE, skill, "", "false");
        helper.assertTrue(titlesOnLevelUp(player, skill) == 0, "the title was still shown");
        click(player, Action.LEVEL_UP_TITLE, skill, "", "BOGUS");
        helper.assertTrue(!SkillTreeNetwork.snapshot(player, skill, SkillTreeNetwork.View.TREE).levelUpTitle(), "the screen shows it as on");
        helper.assertTrue(!PlayerSkillProfile.fromNbt(profile(player).toNbt()).showsLevelUpTitle(), "the setting was not saved");
        jp.foxhound.cobblemonmmoskills.state.SkillPersistentState.get(player.server).reset(player.getUUID());
        helper.assertTrue(profile(player).getProgress(skill).level() == 0 && !profile(player).showsLevelUpTitle(),
            "a skill reset should clear the levels and keep the setting");
        click(player, Action.LEVEL_UP_TITLE, skill, "", "true");
        helper.assertTrue(titlesOnLevelUp(player, skill) == 1, "the title did not come back");
        helper.succeed();
    }

    private static int titlesOnLevelUp(ServerPlayer player, SkillType skill) {
        int[] titles = {0};
        var original = player.connection;
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(player.getGameProfile(), false);
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        player.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(player.server, connection, player, cookie) {
            @Override
            public void send(net.minecraft.network.protocol.Packet<?> packet) {
                if (packet instanceof net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket) {
                    titles[0]++;
                }
            }
        };
        try {
            int level = profile(player).getProgress(skill).level();
            manager().awardSkillXp(player, skill, 1020 + level * 20);
            if (profile(player).getProgress(skill).level() != level + 1) {
                throw new IllegalStateException("no level-up");
            }
        } finally {
            player.connection = original;
        }
        return titles[0];
    }

    @GameTest(template = EMPTY)
    public void theRankingListsTheBestFirstAndAlwaysTheViewer(GameTestHelper helper) {
        SkillType skill = SkillType.SMELTING;
        int tab = Leaderboard.tabForSkill(skill);
        ServerPlayer viewer = player(helper);
        manager().setTickets(viewer, skill, 0); // saves the profile
        for (int i = 1; i <= 12; i++) {
            ServerPlayer other = player(helper);
            TestSupport.setLevel(other, skill, 900 + i);
            manager().setTickets(other, skill, 0);
        }
        var ranking = SkillTreeNetwork.ranking(viewer, tab);
        var rows = ranking.rows();
        helper.assertTrue(rows.size() == 10, "expected 9 players and the viewer, got " + rows.size());
        for (int i = 0; i < 9; i++) {
            helper.assertTrue(rows.get(i).rank() == i + 1 && !rows.get(i).self(), "row " + i + " is " + rows.get(i));
        }
        for (int i = 1; i < 9; i++) {
            var above = rows.get(i - 1);
            var below = rows.get(i);
            helper.assertTrue(above.stars() > below.stars() || above.stars() == below.stars() && above.level() >= below.level(),
                "the order is wrong at row " + i);
        }
        helper.assertTrue(rows.get(9).self() && rows.get(9).player().equals(viewer.getUUID()) && rows.get(9).rank() > 12,
            "the last row should be the viewer: " + rows.get(9));

        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        SkillTreeNetwork.ShowRanking.CODEC.encode(buf, ranking);
        helper.assertTrue(SkillTreeNetwork.ShowRanking.CODEC.decode(buf).equals(ranking) && buf.readableBytes() == 0, "the ranking changed on the way");

        for (String bad : new String[] {"", "x", "-5", "999"}) {
            click(viewer, Action.RANKING, skill, "", bad); // must not throw
        }
        helper.succeed();
    }

    private static boolean equipped(ServerPlayer player, SkillPerk... perks) {
        return java.util.Set.copyOf(manager().getSelectedPassives(player, perks[0].skillType())).equals(java.util.Set.of(perks));
    }
}
