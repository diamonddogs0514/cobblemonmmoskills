package jp.foxhound.cobblemonmmoskills.gametest;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import jp.foxhound.cobblemonmmoskills.clientui.PokedexScreen;
import jp.foxhound.cobblemonmmoskills.clientui.SkillTreeScreen;
import jp.foxhound.cobblemonmmoskills.config.SkillConfig;
import jp.foxhound.cobblemonmmoskills.item.SkillBookItem;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork;
import jp.foxhound.cobblemonmmoskills.skill.AbilityType;
import jp.foxhound.cobblemonmmoskills.skill.Leaderboard;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.PerkCatalog;
import jp.foxhound.cobblemonmmoskills.skill.PlayerSkillProfile;
import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * Drives a real client (./gradlew :fabric:runClientcheck, :neoforge:runClientcheck): makes a world, right-clicks the
 * skill book, clicks through every skill screen and saves screenshots. Each step waits for its result; the first one that
 * does not arrive fails the run (Gradle reads result.txt). Client-only.
 */
public final class ClientCheck {
    private static final int STEP_TIMEOUT_TICKS = 600;

    private record Step(String name, Runnable action, BooleanSupplier done) {
    }

    private static ClientCheck running;

    private final Minecraft minecraft = Minecraft.getInstance();
    private final Deque<Step> steps = new ArrayDeque<>();
    private Step current;
    private int waited;
    private boolean finished;
    private volatile long cooldown;

    private ClientCheck() {
        plan();
    }

    public static boolean enabled() {
        return Boolean.getBoolean("cobblemonmmoskills.clientcheck");
    }

    /** Call at the end of every client tick. */
    public static void tick() {
        if (running == null) {
            running = new ClientCheck();
        }
        running.advance();
    }

    private void advance() {
        if (finished) {
            return;
        }
        try {
            if (current != null) {
                if (!current.done().getAsBoolean()) {
                    if (++waited > STEP_TIMEOUT_TICKS) {
                        finish("FAILED: " + current.name() + " (screen: " + minecraft.screen + ")");
                    }
                    return;
                }
                System.out.println("[clientcheck] ok: " + current.name());
            }
            current = steps.poll();
            waited = 0;
            if (current == null) {
                finish("OK");
                return;
            }
            current.action().run();
        } catch (Throwable error) {
            error.printStackTrace();
            finish("FAILED: " + (current == null ? "start" : current.name()) + ": " + error);
        }
    }

    private void finish(String result) {
        System.out.println("[clientcheck] " + result);
        try {
            Files.writeString(Path.of("result.txt"), result);
        } catch (IOException error) {
            error.printStackTrace();
        }
        if (!result.equals("OK")) {
            Screenshot.grab(minecraft.gameDirectory, "failed.png", minecraft.getMainRenderTarget(), message -> { });
        }
        finished = true;
        minecraft.stop();
    }

    // ---- The plan ----

    private void plan() {
        step("title screen", () -> { }, () -> minecraft.screen instanceof TitleScreen && minecraft.getOverlay() == null);
        step("join a new world", () -> createWorld("clientcheck"), () -> minecraft.player != null && minecraft.level != null
            && minecraft.screen == null && minecraft.player.tickCount > 60);
        step("get a skill book", () -> onServer(ClientCheck::prepare), () -> minecraft.player.getMainHandItem().is(BuiltInRegistries.ITEM.get(SkillBookItem.ID)));

        step("right-click opens the tree", this::useBook, () -> tree() != null);
        select(SkillType.MINING);
        shot("tree_mining");
        step("swap mode", () -> clickPerk(spare(), 0), () -> field(tree(), "swapping") != null);
        shot("tree_swapping");
        step("swap", () -> clickPerk(PerkCatalog.basePassive(SkillType.MINING), 0), () -> equipped(spare()) && field(tree(), "swapping") == null);
        step("unequip", () -> clickPerk(spare(), 0), () -> !equipped(spare()));
        hover(PerkCatalog.basePassive(SkillType.MINING));
        shot("tree_tooltip");

        step("move the mouse away", () -> {
            set(minecraft.mouseHandler, "xpos", 0.0);
            set(minecraft.mouseHandler, "ypos", 0.0);
        }, () -> true);

        step("right-click opens the entry", () -> clickPerk(PerkCatalog.basePassive(SkillType.MINING), 1), () -> screen("PerkScreen"));
        shot("perk");
        step("equip from the entry", () -> button(1), () -> data().perks().stream().anyMatch(perk ->
            perk.id().equals(PerkCatalog.basePassive(SkillType.MINING).name()) && perk.equipped()));
        step("scroll the levels", () -> {
            int before = (int) field(minecraft.screen, "scroll");
            minecraft.screen.mouseScrolled(0, 0, 0, -1);
            if ((int) field(minecraft.screen, "scroll") != before + 3) {
                throw new IllegalStateException("the list did not scroll");
            }
        }, () -> true);
        back(SkillType.MINING);

        select(SkillType.TRAINING);
        shot("tree_training");
        step("a locked perk opens the lottery", () -> clickPerk(locked(SkillType.TRAINING), 0), () -> screen("LotteryScreen"));
        shot("lottery");
        step("draw", () -> button(1), () -> (int) field(minecraft.screen, "age") > 8);
        shot("lottery_shaking");
        step("the ball opens", () -> { }, () -> (int) field(minecraft.screen, "age") > 95);
        shot("lottery_won");
        step("one ticket is left", () -> { }, () -> data().skills().get(SkillType.TRAINING.ordinal()).tickets() == 1);
        step("draw again", () -> button(1), () -> (int) field(minecraft.screen, "age") < 40 && field(minecraft.screen, "won") != null);
        back(SkillType.TRAINING); // leaving during the animation keeps the perk

        step("leaderboard", () -> button(3), () -> screen("LeaderboardScreen"));
        shot("ranking");
        step("another tab", () -> minecraft.screen.mouseClicked((int) call("tabX", 0) + 5, (int) call("tabY", 0) + 5, 0),
            () -> ((SkillTreeNetwork.ShowRanking) field(minecraft.screen, "ranking")).tab() == 0);
        shot("ranking_overall");
        back(SkillType.TRAINING);
        step("prestige asks first", () -> button(1), () -> screen("PrestigeScreen"));
        shot("prestige");
        back(SkillType.TRAINING);

        step("settings", () -> button(4), () -> screen("SettingsScreen"));
        shot("settings_on");
        step("turn the level-up title off", this::clickSetting, () -> !data().levelUpTitle());
        shot("settings_off");
        back(SkillType.TRAINING);

        step("smallest window", () -> minecraft.getWindow().setWindowed(640, 480), () -> tree() != null && minecraft.getWindow().getGuiScaledWidth() == 320);
        shot("small_tree");
        step("small lottery", () -> button(2), () -> screen("LotteryScreen"));
        shot("small_lottery");
        back(SkillType.TRAINING);
        step("small entry", () -> clickPerk(locked(SkillType.TRAINING), 1), () -> screen("PerkScreen"));
        shot("small_perk");
        back(SkillType.TRAINING);
        step("small leaderboard", () -> button(3), () -> screen("LeaderboardScreen"));
        shot("small_ranking");
        back(SkillType.TRAINING);
        step("small settings", () -> button(4), () -> screen("SettingsScreen"));
        shot("small_settings");
        step("turn it on again", this::clickSetting, () -> data().levelUpTitle());
        back(SkillType.TRAINING);
        step("small prestige", () -> button(1), () -> screen("PrestigeScreen"));
        shot("small_prestige");
        step("prestige", () -> button(1), () -> minecraft.screen == null);
        step("the star arrived", this::useBook, () -> tree() != null && data().skills().get(SkillType.TRAINING.ordinal()).stars() == 13);

        select(SkillType.MINING);

        step("activate closes the screen", () -> button(0), () -> minecraft.screen == null);
        step("the book opens it again at the same skill", this::useBook, () -> tree() != null && data().selected().equals("MINING"));
        step("escape closes it", () -> tree().keyPressed(256, 0, 0), () -> minecraft.screen == null);

        // Single player starts a new server per world, with its tick counter back at 0: nothing timed may carry over.
        step("the ability is cooling down", this::readCooldown, () -> cooldown > 0);
        step("leave the world", () -> {
            minecraft.level.disconnect();
            minecraft.disconnect(new TitleScreen());
        }, () -> minecraft.level == null && minecraft.getSingleplayerServer() == null && minecraft.screen instanceof TitleScreen);
        step("join another world", () -> createWorld("clientcheck2"), () -> minecraft.player != null && minecraft.level != null
            && minecraft.screen == null && minecraft.player.tickCount > 20);
        step("read the cooldown again", this::readCooldown, () -> cooldown >= 0);
        step("no cooldown came along", () -> { }, () -> cooldown == 0);

        step("a server without three skills", () -> onServer(player -> {
            SkillConfig.setDisabled(java.util.Set.of(SkillType.MINING, SkillType.SMELTING, SkillType.BREEDING));
            SkillTreeNetwork.open(player);
        }), () -> tree() != null && data().skills().size() == SkillType.values().length - 3 && data().selected().equals("WOODCUTTING"));
        shot("tree_disabled_skills");
        step("its leaderboard", () -> button(3), () -> screen("LeaderboardScreen"));
        step("the last tab is the total stars", () -> {
            int last = SkillType.values().length - 3 + 1;
            minecraft.screen.mouseClicked((int) call("tabX", last) + 5, (int) call("tabY", last) + 5, 0);
        }, () -> ((SkillTreeNetwork.ShowRanking) field(minecraft.screen, "ranking")).tab() == Leaderboard.STARS_TAB);
        shot("ranking_disabled_skills");
    }

    private void step(String name, Runnable action, BooleanSupplier done) {
        steps.add(new Step(name, action, done));
    }

    private void select(SkillType skill) {
        step("select " + skill, () -> {
            int index = skill.ordinal();
            tree().mouseClicked((int) call("cellX", index) + 5, (int) call("cellY", index) + 5, 0);
        }, () -> data().selected().equals(skill.name()));
    }

    private void back(SkillType skill) {
        step("back to the tree", () -> button(0), () -> tree() != null && data().selected().equals(skill.name()));
    }

    /** Waits a few frames so the picture shows the current state. */
    private void shot(String name) {
        step("draw " + name, () -> { }, () -> {
            minecraft.getToasts().clear(); // Cobblemon's starter hint covers the corner
            return waited > 8;
        });
        step("screenshot " + name, () -> {
            Path file = minecraft.gameDirectory.toPath().resolve("screenshots").resolve(name + ".png");
            Screenshot.grab(minecraft.gameDirectory, name + ".png", minecraft.getMainRenderTarget(), message -> { });
            System.out.println("[clientcheck] " + file);
        }, () -> Files.exists(minecraft.gameDirectory.toPath().resolve("screenshots").resolve(name + ".png")));
    }

    private void clickSetting() {
        minecraft.screen.mouseClicked(minecraft.screen.width / 2.0, minecraft.screen.height / 2.0 - 60, 0);
    }

    private void hover(PassiveType passive) {
        step("hover " + passive, () -> {
            double[] at = position(passive.name());
            double scale = minecraft.getWindow().getGuiScale();
            set(minecraft.mouseHandler, "xpos", at[0] * scale);
            set(minecraft.mouseHandler, "ypos", at[1] * scale);
        }, () -> true);
    }

    // ---- World ----

    /** Asks the server for the remaining Super Breaker cooldown or active time; -1 until it answers. */
    private void readCooldown() {
        cooldown = -1;
        onServer(player -> {
            var abilities = SkillManager.getInstance().getActiveAbilities();
            cooldown = Math.max(abilities.remainingCooldownSeconds(player, AbilityType.SUPER_BREAKER),
                abilities.remainingActiveSeconds(player, AbilityType.SUPER_BREAKER));
        });
    }

    private void createWorld(String name) {
        LevelSettings settings = new LevelSettings(name, GameType.SURVIVAL, false, Difficulty.PEACEFUL, true,
            new GameRules(), WorldDataConfiguration.DEFAULT);
        minecraft.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(1L, false, false),
            access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
            minecraft.screen);
    }

    private void onServer(Consumer<ServerPlayer> action) {
        var server = minecraft.getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayer(minecraft.player.getUUID())));
    }

    /** Mining has both slots filled and a spare passive; Training can be prestiged and has tickets. */
    private static void prepare(ServerPlayer player) {
        SkillManager manager = SkillManager.getInstance();
        PlayerSkillProfile profile = manager.getProfile(player);
        profile.getProgress(SkillType.MINING).setLevel(57);
        profile.getProgress(SkillType.MINING).addXp(900);
        profile.setPrestige(SkillType.MINING, PlayerSkillProfile.SECOND_PASSIVE_SLOT_PRESTIGE);
        List<PassiveType> others = PerkCatalog.passives(SkillType.MINING).stream().filter(passive -> !passive.isBase()).toList();
        profile.unlock(others.get(0));
        profile.unlock(others.get(1));
        manager.clearPassiveAbility(player, SkillType.MINING);
        manager.selectPassiveAbility(player, PerkCatalog.basePassive(SkillType.MINING));
        manager.selectPassiveAbility(player, others.get(0));
        manager.selectActiveAbility(player, PerkCatalog.abilities(SkillType.MINING).stream().filter(ability -> ability.isBase()).findFirst().orElseThrow());
        profile.getProgress(SkillType.TRAINING).setLevel(1000);
        profile.setPrestige(SkillType.TRAINING, 12);
        manager.setTickets(player, SkillType.TRAINING, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(SkillBookItem.ID)));
    }

    private static PassiveType spare() {
        return PerkCatalog.passives(SkillType.MINING).stream().filter(passive -> !passive.isBase()).toList().get(1);
    }

    private PassiveType locked(SkillType skill) {
        return PerkCatalog.passives(skill).stream()
            .filter(passive -> data().perks().stream().anyMatch(perk -> perk.id().equals(passive.name()) && !perk.unlocked()))
            .findFirst().orElseThrow();
    }

    private void useBook() {
        minecraft.gameMode.useItem(minecraft.player, InteractionHand.MAIN_HAND);
    }

    // ---- The screen ----

    private SkillTreeScreen tree() {
        return minecraft.screen instanceof SkillTreeScreen screen ? screen : null;
    }

    /** The other screens are not public, so they are told apart by name. */
    private boolean screen(String name) {
        return minecraft.screen != null && minecraft.screen.getClass().getSimpleName().equals(name);
    }

    private SkillTreeNetwork.ShowTree data() {
        return (SkillTreeNetwork.ShowTree) field(minecraft.screen, "data");
    }

    private boolean equipped(PassiveType passive) {
        return data().perks().stream().anyMatch(perk -> perk.id().equals(passive.name()) && perk.equipped());
    }

    private void clickPerk(PassiveType passive, int button) {
        double[] at = position(passive.name());
        tree().mouseClicked(at[0], at[1], button);
    }

    private double[] position(String perk) {
        for (Object node : (List<?>) field(tree(), "nodes")) {
            if (((SkillTreeNetwork.Perk) field(node, "perk")).id().equals(perk)) {
                return new double[] {(int) field(node, "x") + 8, (int) field(node, "y") + 8};
            }
        }
        throw new IllegalStateException(perk + " is not on the screen");
    }

    private void button(int index) {
        Button button = (Button) minecraft.screen.children().get(index);
        if (!button.active) {
            throw new IllegalStateException("button " + index + " is disabled");
        }
        button.onPress();
    }

    private static Object field(Object owner, String name) {
        try {
            Class<?> type = owner.getClass();
            if (name.equals("data")) {
                type = PokedexScreen.class;
            }
            Field field = type.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(owner);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }
    }

    private static void set(MouseHandler mouse, String name, double value) {
        try {
            Field field = MouseHandler.class.getDeclaredField(name);
            field.setAccessible(true);
            field.setDouble(mouse, value);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }
    }

    private Object call(String name, int argument) {
        try {
            Method method = minecraft.screen.getClass().getDeclaredMethod(name, int.class);
            method.setAccessible(true);
            return method.invoke(minecraft.screen, argument);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }
    }
}
