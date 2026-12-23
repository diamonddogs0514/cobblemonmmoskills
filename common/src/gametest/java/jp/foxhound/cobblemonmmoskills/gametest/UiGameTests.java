package jp.foxhound.cobblemonmmoskills.gametest;

import jp.foxhound.cobblemonmmoskills.skill.*;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.manager;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.player;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.profile;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.CommandDispatcher;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** What the skill screens are sent, at several progress states, and the player commands. */
public class UiGameTests {
    private static final String EMPTY = TestSupport.EMPTY;

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public void everyScreenIsTranslatedForANewPlayer(GameTestHelper helper) {
        checkEverything(helper, player(helper));
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public void everyScreenIsTranslatedForAVeteran(GameTestHelper helper) {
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
        checkEverything(helper, player);
        helper.succeed();
    }

    /** Collects every text of every screen and checks its keys and number of arguments against both languages. */
    private static void checkEverything(GameTestHelper helper, ServerPlayer player) {
        List<Component> texts = new ArrayList<>();
        for (SkillType skill : SkillType.values()) {
            var tree = SkillTreeNetwork.snapshot(player, skill, SkillTreeNetwork.View.TREE);
            texts.addAll(tree.prestigeInfo());
            tree.skills().forEach(entry -> {
                texts.add(entry.name());
                texts.addAll(entry.details());
            });
            tree.perks().forEach(perk -> {
                texts.add(perk.name());
                texts.addAll(perk.details());
            });
            SkillTreeNetwork.open(player, skill); // must not throw; the client check covers what arrives
            SkillTreeNetwork.openLottery(player, skill); // must not throw; the client check covers what arrives
        }
        for (int tab = 0; tab < Leaderboard.TAB_COUNT; tab++) {
            SkillTreeNetwork.ranking(player, tab).rows().forEach(row -> texts.addAll(row.details()));
            SkillTreeNetwork.openRanking(player, tab); // must not throw; the client check covers what arrives
        }
        List<SkillPerk> perks = new ArrayList<>(List.of(PassiveType.values()));
        perks.addAll(List.of(AbilityType.values()));
        for (SkillPerk perk : perks) {
            texts.add(PerkCatalog.description(perk));
            for (int level = 0; level <= SkillProgress.MAX_LEVEL; level += 5) {
                Component value = PerkCatalog.levelValue(perk, level);
                if (value != null) {
                    texts.add(value);
                }
            }
        }
        Set<String> problems = new TreeSet<>();
        for (String language : new String[] {"en_us", "ja_jp"}) {
            JsonObject known = language(language);
            texts.forEach(text -> collectProblems(text, known, language, problems));
        }
        helper.assertTrue(problems.isEmpty(), "bad texts: " + problems);
    }

    private static JsonObject language(String name) {
        try (var in = SkillType.class.getClassLoader().getResourceAsStream("assets/cobblemonmmoskills/lang/" + name + ".json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private static void collectProblems(Component text, JsonObject known, String language, Set<String> problems) {
        if (text.getContents() instanceof TranslatableContents translatable) {
            String key = translatable.getKey();
            if (key.contains("cobblemonmmoskills")) {
                if (!known.has(key)) {
                    problems.add(language + " lacks " + key);
                } else {
                    // Minecraft shows the raw pattern when an argument is missing or the format is not %s.
                    String pattern = known.get(key).getAsString().replace("%%", "");
                    int wanted = pattern.split("%(\\d+\\$)?s", -1).length - 1;
                    if (wanted > translatable.getArgs().length || pattern.replaceAll("%(\\d+\\$)?[sd]", "").contains("%")) {
                        problems.add(language + " " + key + ": " + pattern + " with " + translatable.getArgs().length + " arguments");
                    }
                }
            }
            for (Object arg : translatable.getArgs()) {
                if (arg instanceof Component component) {
                    collectProblems(component, known, language, problems);
                }
            }
        }
        text.getSiblings().forEach(sibling -> collectProblems(sibling, known, language, problems));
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

    /** A new player owns only the base perks: every other passive and active shows as a barrier, in every skill. */
    @GameTest(template = EMPTY)
    public void lockedPerksShowAsBarriersInEverySkill(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        var barrier = BuiltInRegistries.ITEM.getKey(Items.BARRIER);
        for (SkillType skill : SkillType.values()) {
            for (var perk : SkillTreeNetwork.snapshot(player, skill, SkillTreeNetwork.View.TREE).perks()) {
                helper.assertTrue(perk.unlocked() == perk.base(), skill + " " + perk.id() + ": unlocked=" + perk.unlocked());
                helper.assertTrue(perk.icon().equals(barrier) != perk.unlocked(), skill + " " + perk.id() + " has the icon " + perk.icon());
            }
        }
        helper.succeed();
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
