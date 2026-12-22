package jp.foxhound.cobblemonmmoskills.skill;

import static jp.foxhound.cobblemonmmoskills.skill.TestSupport.manager;
import static jp.foxhound.cobblemonmmoskills.skill.TestSupport.player;
import static jp.foxhound.cobblemonmmoskills.skill.TestSupport.profile;

import com.mojang.brigadier.CommandDispatcher;
import java.util.List;
import jp.foxhound.cobblemonmmoskills.gui.SkillGuiFactory;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;

/** Every GUI screen and the player commands open without throwing, at several progress states. */
public class UiGameTests {
    private static final String EMPTY = FabricGameTest.EMPTY_STRUCTURE;

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public void everyGuiScreenOpensForANewPlayer(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        openEverything(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public void everyGuiScreenOpensForAVeteran(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        PlayerSkillProfile profile = profile(player);
        for (SkillType skill : SkillType.values()) {
            profile.getProgress(skill).setLevel(1000);
            profile.setPrestige(skill, PlayerSkillProfile.MAX_PRESTIGE);
        }
        for (PassiveType passive : PassiveType.values()) {
            profile.unlock(passive);
            manager().selectPassiveAbility(player, passive);
        }
        for (AbilityType ability : AbilityType.values()) {
            profile.unlock(ability);
            manager().selectActiveAbility(player, ability);
        }
        openEverything(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void lotteryScreenSpinsAndRevealsThePerk(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        manager().setTickets(player, SkillType.MINING, 1);
        int lockedBefore = profile(player).lockedPerks(SkillType.MINING).size();
        jp.foxhound.cobblemonmmoskills.gui.LotteryScreen.open(player, SkillType.MINING, player::closeContainer);
        var menu = player.containerMenu;
        helper.assertTrue(menu.getSlot(40).getItem().is(net.minecraft.world.item.Items.NETHER_STAR), "no draw button with a ticket");
        assertEveryTextIsTranslated(helper, menu);

        menu.clicked(40, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        helper.assertTrue(profile(player).getTickets(SkillType.MINING) == 0, "the ticket was not used");
        helper.assertTrue(profile(player).lockedPerks(SkillType.MINING).size() == lockedBefore - 1, "nothing was unlocked");
        helper.assertTrue(menu.getSlot(40).getItem().is(net.minecraft.world.item.Items.CLOCK), "the reel is not spinning");
        menu.clicked(40, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        helper.assertTrue(profile(player).getTickets(SkillType.MINING) == 0, "clicked twice while spinning");

        for (int tick = 0; tick < 400; tick++) {
            menu.broadcastChanges();
        }
        helper.assertTrue(!menu.getSlot(40).getItem().is(net.minecraft.world.item.Items.CLOCK), "the reel never stopped");
        var prize = menu.getSlot(22).getItem();
        boolean matches = false;
        for (SkillPerk perk : PerkCatalog.passives(SkillType.MINING)) {
            matches |= profile(player).isUnlocked(perk) && !perk.isBase() && prize.is(PerkCatalog.icon(perk));
        }
        for (SkillPerk perk : PerkCatalog.abilities(SkillType.MINING)) {
            matches |= profile(player).isUnlocked(perk) && !perk.isBase() && prize.is(PerkCatalog.icon(perk));
        }
        helper.assertTrue(matches, "the reel stopped on something other than the unlocked perk: " + prize);
        assertEveryTextIsTranslated(helper, menu);
        player.closeContainer();
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void adminUnlockAllUnlocksEveryPerk(GameTestHelper helper) throws Exception {
        ServerPlayer player = player(helper);
        CommandDispatcher<CommandSourceStack> dispatcher = helper.getLevel().getServer().getCommands().getDispatcher();
        CommandSourceStack source = player.createCommandSourceStack().withPermission(4);
        String name = "@s"; // mock players share one name, so target the player itself
        dispatcher.execute("mmoskills admin unlockall " + name + " mining", source);
        helper.assertTrue(profile(player).lockedPerks(SkillType.MINING).isEmpty(), "Mining still has locked perks");
        helper.assertTrue(!profile(player).lockedPerks(SkillType.RIDING).isEmpty(), "unlocked more than Mining");
        dispatcher.execute("mmoskills admin unlockall " + name + " all", source);
        for (SkillType skill : SkillType.values()) {
            helper.assertTrue(profile(player).lockedPerks(skill).isEmpty(), skill + " still has locked perks");
        }
        helper.succeed();
    }

    /** Every mod translation key used by item names and lore in the menu exists in en_us.json. */
    private static void assertEveryTextIsTranslated(GameTestHelper helper, net.minecraft.world.inventory.AbstractContainerMenu menu) {
        java.util.Set<String> known;
        try (var in = UiGameTests.class.getResourceAsStream("/assets/cobblemonmmoskills/lang/en_us.json")) {
            known = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8))
                .getAsJsonObject().keySet();
        } catch (java.io.IOException error) {
            throw new IllegalStateException(error);
        }
        java.util.Set<String> missing = new java.util.TreeSet<>();
        for (int slot = 0; slot < 54; slot++) {
            var stack = menu.getSlot(slot).getItem();
            java.util.List<net.minecraft.network.chat.Component> texts = new java.util.ArrayList<>();
            texts.add(stack.get(net.minecraft.core.component.DataComponents.ITEM_NAME));
            texts.add(stack.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME));
            var lore = stack.get(net.minecraft.core.component.DataComponents.LORE);
            if (lore != null) {
                texts.addAll(lore.lines());
            }
            for (var text : texts) {
                collectMissingKeys(text, known, missing);
            }
        }
        helper.assertTrue(missing.isEmpty(), "untranslated keys in " + menu.getClass().getSimpleName() + ": " + missing);
    }

    private static void collectMissingKeys(net.minecraft.network.chat.Component text, java.util.Set<String> known, java.util.Set<String> missing) {
        if (text == null) {
            return;
        }
        if (text.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents translatable) {
            if (translatable.getKey().contains("cobblemonmmoskills") && !known.contains(translatable.getKey())) {
                missing.add(translatable.getKey());
            }
            for (Object arg : translatable.getArgs()) {
                if (arg instanceof net.minecraft.network.chat.Component component) {
                    collectMissingKeys(component, known, missing);
                }
            }
        }
        for (var sibling : text.getSiblings()) {
            collectMissingKeys(sibling, known, missing);
        }
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public void skillScreenEquipsSwapsAndIsTranslated(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevelForAll(player);
        SkillType skill = SkillType.MINING;
        for (SkillPerk perk : PerkCatalog.passives(skill)) {
            profile(player).unlock(perk);
        }
        manager().setPrestige(player, skill, PlayerSkillProfile.SECOND_PASSIVE_SLOT_PRESTIGE);
        for (PassiveType passive : List.copyOf(manager().getSelectedPassives(player, skill))) {
            manager().unequipPassive(player, passive);
        }
        var views = jp.foxhound.cobblemonmmoskills.gui.PerkView.passives(player, skill);
        int[] slots = jp.foxhound.cobblemonmmoskills.gui.SkillScreen.rowSlots(1, views.size());
        PassiveType first = (PassiveType) views.get(0).perk();
        PassiveType second = (PassiveType) views.get(1).perk();
        PassiveType third = (PassiveType) views.get(2).perk();
        var pickup = net.minecraft.world.inventory.ClickType.PICKUP;

        SkillGuiFactory.openDetail(player, skill);
        assertEveryTextIsTranslated(helper, player.containerMenu);
        helper.assertTrue(player.containerMenu.getSlot(2).getItem().is(net.minecraft.world.item.Items.LIGHT_GRAY_STAINED_GLASS_PANE), "slot 1 is not empty");
        player.containerMenu.clicked(slots[0], 0, pickup, player);
        player.containerMenu.clicked(slots[1] + 9, 0, pickup, player); // the status pane works too
        helper.assertTrue(manager().getSelectedPassives(player, skill).equals(List.of(first, second)), "equip failed: " + manager().getSelectedPassives(player, skill));
        helper.assertTrue(player.containerMenu.getSlot(slots[0] + 9).getItem().is(net.minecraft.world.item.Items.LIME_STAINED_GLASS_PANE), "no green band under the equipped passive");

        // Full: clicking a third starts a swap; clicking elsewhere cancels it.
        player.containerMenu.clicked(slots[2], 0, pickup, player);
        helper.assertTrue(player.containerMenu.getSlot(slots[2] + 9).getItem().is(net.minecraft.world.item.Items.YELLOW_STAINED_GLASS_PANE), "no swap marker under the passive being swapped in");
        assertEveryTextIsTranslated(helper, player.containerMenu);
        player.containerMenu.clicked(53, 0, pickup, player);
        helper.assertTrue(player.containerMenu.getSlot(slots[2] + 9).getItem().is(net.minecraft.world.item.Items.WHITE_STAINED_GLASS_PANE), "the swap was not cancelled");
        helper.assertTrue(manager().getSelectedPassives(player, skill).equals(List.of(first, second)), "cancel changed the loadout");

        // Swap the first slot for the third passive.
        player.containerMenu.clicked(slots[2], 0, pickup, player);
        player.containerMenu.clicked(2, 0, pickup, player);
        List<PassiveType> after = manager().getSelectedPassives(player, skill);
        helper.assertTrue(after.size() == 2 && after.contains(second) && after.contains(third) && !after.contains(first), "swap failed: " + after);

        // Clicking an equipped one unequips it.
        player.containerMenu.clicked(2, 0, pickup, player);
        helper.assertTrue(manager().getSelectedPassives(player, skill).size() == 1, "unequip from the top row failed");

        for (SkillType each : SkillType.values()) {
            SkillGuiFactory.openDetail(player, each);
            assertEveryTextIsTranslated(helper, player.containerMenu);
        }
        player.closeContainer();
        helper.succeed();
    }

    /** A new player owns only the base perks: every other passive and active shows as a barrier, in every skill. */
    @GameTest(template = EMPTY)
    public void lockedPerksShowAsBarriersInEverySkill(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        for (SkillType skill : SkillType.values()) {
            SkillGuiFactory.openDetail(player, skill);
            checkIcons(helper, player, skill, jp.foxhound.cobblemonmmoskills.gui.PerkView.passives(player, skill), 1);
            checkIcons(helper, player, skill, jp.foxhound.cobblemonmmoskills.gui.PerkView.actives(player, skill), 3);
        }
        player.closeContainer();
        helper.succeed();
    }

    private static void checkIcons(GameTestHelper helper, ServerPlayer player, SkillType skill,
                                   List<jp.foxhound.cobblemonmmoskills.gui.PerkView> views, int row) {
        int[] slots = jp.foxhound.cobblemonmmoskills.gui.SkillScreen.rowSlots(row, views.size());
        for (int i = 0; i < slots.length; i++) {
            var view = views.get(i);
            boolean barrier = player.containerMenu.getSlot(slots[i]).getItem().is(net.minecraft.world.item.Items.BARRIER);
            helper.assertTrue(barrier != view.unlocked(), skill + " " + view.perk() + ": unlocked=" + view.unlocked() + ", barrier=" + barrier);
        }
    }

    private static void setLevelForAll(ServerPlayer player) {
        for (SkillType skill : SkillType.values()) {
            profile(player).getProgress(skill).setLevel(300);
        }
    }

    private static void openEverything(GameTestHelper helper, ServerPlayer player) {
        StringBuilder failures = new StringBuilder();
        run(failures, "main", () -> SkillGuiFactory.openMain(player));
        for (int tab = 0; tab <= SkillType.values().length; tab++) {
            int index = tab;
            run(failures, "leaderboard " + tab, () -> SkillGuiFactory.openLeaderboard(player, index));
        }
        for (SkillType skill : SkillType.values()) {
            run(failures, "detail " + skill, () -> SkillGuiFactory.openDetail(player, skill));
            run(failures, "prestige " + skill, () -> SkillGuiFactory.openPrestigeConfirm(player, skill));
            run(failures, "loadout " + skill, () -> SkillGuiFactory.openLoadout(player, skill));
            run(failures, "lottery " + skill, () -> jp.foxhound.cobblemonmmoskills.gui.LotteryScreen.open(player, skill, () -> SkillGuiFactory.openLoadout(player, skill)));
            run(failures, "passive roadmap " + skill, () -> SkillGuiFactory.openPassiveRoadmap(player, skill, 0));
            run(failures, "active roadmap " + skill, () -> SkillGuiFactory.openActiveRoadmap(player, skill, 0));
        }
        for (PassiveType passive : PassiveType.values()) {
            run(failures, "roadmap " + passive, () -> SkillGuiFactory.openPassiveRoadmap(player, passive, 0));
        }
        for (AbilityType ability : AbilityType.values()) {
            run(failures, "roadmap " + ability, () -> SkillGuiFactory.openActiveRoadmap(player, ability, 0));
        }
        player.closeContainer();
        helper.assertTrue(failures.isEmpty(), failures.toString());
    }

    private static void run(StringBuilder failures, String what, Runnable action) {
        try {
            action.run();
        } catch (Throwable error) {
            failures.append(what).append(": ").append(error).append('\n');
        }
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public void playerCommandsRun(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        CommandDispatcher<CommandSourceStack> dispatcher = helper.getLevel().getServer().getCommands().getDispatcher();
        CommandSourceStack source = player.createCommandSourceStack();
        StringBuilder failures = new StringBuilder();
        String[] commands = {
            "mmoskills stats",
            "mmoskills typespecialist",
            "mmoskills typespecialist fire",
            "mmoskills typespecialist clear",
            "mmoskills prestige mining",
            "mmoskills lottery mining",
            "enchanting",
            "riding",
        };
        for (String command : commands) {
            try {
                dispatcher.execute(command, source);
            } catch (Throwable error) {
                failures.append('/').append(command).append(": ").append(error).append('\n');
            }
        }
        for (SkillType skill : SkillType.values()) {
            String command = "mmoskills stats " + skill.name().toLowerCase();
            try {
                dispatcher.execute(command, source);
            } catch (Throwable error) {
                failures.append('/').append(command).append(": ").append(error).append('\n');
            }
        }
        helper.assertTrue(failures.isEmpty(), failures.toString());

        try {
            dispatcher.execute("mmoskills typespecialist fire", source);
        } catch (Exception error) {
            helper.fail(error.toString());
        }
        helper.assertTrue("fire".equals(profile(player).getTypeSpecialist()), "Type Specialist was not saved");
        helper.succeed();
    }
}
