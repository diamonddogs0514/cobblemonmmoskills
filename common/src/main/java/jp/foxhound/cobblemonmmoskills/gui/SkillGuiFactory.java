package jp.foxhound.cobblemonmmoskills.gui;

import com.cobblemon.mod.common.CobblemonSounds;
import eu.pb4.sgui.api.elements.GuiElementBuilder;
import eu.pb4.sgui.api.elements.GuiElementInterface;
import eu.pb4.sgui.api.gui.SimpleGui;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import jp.foxhound.cobblemonmmoskills.skill.AbilityType;
import jp.foxhound.cobblemonmmoskills.skill.AbilityActivationMode;
import jp.foxhound.cobblemonmmoskills.skill.ActiveAbilityTracker;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.PlayerSkillProfile;
import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import jp.foxhound.cobblemonmmoskills.skill.SkillProgress;
import jp.foxhound.cobblemonmmoskills.skill.SkillTables;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import jp.foxhound.cobblemonmmoskills.state.SkillPersistentState;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class SkillGuiFactory {
    private static final int[] ROADMAP_SLOTS = {
        10, 11, 12, 13, 14, 15, 16,
        25, 24, 23, 22, 21, 20, 19,
        28, 29, 30, 31, 32, 33, 34,
        43, 42, 41, 40, 39, 38, 37
    };
    private static final int ROADMAP_STEP = 5;
    private static final Set<UUID> SUPPRESS_NEXT_CLICK_SOUND = ConcurrentHashMap.newKeySet();

    private SkillGuiFactory() {
    }

    public static void openMain(ServerPlayer player) {
        playPcClickSound(player);
        SimpleGui gui = new SimpleGui(MenuType.GENERIC_9x6, player, false);
        gui.setTitle(t("gui.title.main"));
        fillBackground(gui);

        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29};
        SkillType[] skills = SkillType.values();

        for (int i = 0; i < skills.length && i < slots.length; i++) {
            SkillType skillType = skills[i];
            PlayerSkillProfile profile = SkillManager.getInstance().getProfile(player);
            SkillProgress progress = profile.getProgress(skillType);
            gui.setSlot(slots[i], new GuiElementBuilder(icon(skillType))
                .setName(skillName(skillType).copy().withStyle(ChatFormatting.GOLD))
                .addLoreLine(t("gui.common.level", progress.level()).copy().withStyle(ChatFormatting.YELLOW))
                .addLoreLine(Component.literal(xpLine(progress)).withStyle(ChatFormatting.GRAY))
                .addLoreLine(Component.empty())
                .addLoreLine(t("gui.main.click_details").copy().withStyle(ChatFormatting.GREEN))
                .setCallback((index, type, action, slotGui) -> openDetail(player, skillType))
            );
        }

        gui.setSlot(49, new GuiElementBuilder(Items.PAPER)
            .setName(t("gui.main.leaderboard").copy().withStyle(ChatFormatting.AQUA))
            .addLoreLine(t("gui.main.leaderboard_desc").copy().withStyle(ChatFormatting.GRAY))
            .setCallback((index, type, action, slotGui) -> openLeaderboard(player, 0))
        );

        gui.open();
    }

    public static void openDetail(ServerPlayer player, SkillType skillType) {
        playPcClickSound(player);
        SimpleGui gui = new SimpleGui(MenuType.GENERIC_9x6, player, false);
        gui.setTitle(t("gui.title.detail", skillName(skillType)));
        fillBackground(gui);

        PlayerSkillProfile profile = SkillManager.getInstance().getProfile(player);
        SkillProgress progress = profile.getProgress(skillType);
        ActiveAbilityTracker activeAbilities = SkillManager.getInstance().getActiveAbilities();

        gui.setSlot(13, new GuiElementBuilder(icon(skillType))
            .setName(skillName(skillType).copy().withStyle(ChatFormatting.GOLD))
            .addLoreLine(t("gui.common.level", progress.level()).copy().withStyle(ChatFormatting.YELLOW))
            .addLoreLine(Component.literal(xpLine(progress)).withStyle(ChatFormatting.GRAY))
            .addLoreLine(Component.empty())
            .addLoreLine(t("gui.detail.overview").copy().withStyle(ChatFormatting.AQUA))
            .addLoreLine(skillOverview(skillType))
        );

        fillSection(gui, new int[]{19, 20, 21, 28, 29, 30, 37, 38, 39}, Items.LIME_STAINED_GLASS_PANE, "Passive");
        fillSection(gui, new int[]{23, 24, 25, 32, 33, 34, 41, 42, 43}, Items.ORANGE_STAINED_GLASS_PANE, "Active");

        List<PassiveType> passives = passiveAbilitiesFor(skillType);
        if (!passives.isEmpty() && unlockedPassiveAbilities(passives, progress.level()).isEmpty()) {
            gui.setSlot(29, buildLockedPassiveItem(skillType, passives));
        } else {
            gui.setSlot(29, buildPassiveItem(player, skillType, progress.level())
                .addLoreLine(Component.empty())
                .addLoreLine((passives.isEmpty() ? t("gui.passive.no_selection") : t("gui.passive.click_select")).copy().withStyle(passives.isEmpty() ? ChatFormatting.DARK_GRAY : ChatFormatting.GREEN))
                .setCallback((index, type, action, slotGui) -> {
                    if (!passives.isEmpty()) {
                        openPassiveSelector(player, skillType);
                    }
                })
            );
        }
        List<AbilityType> abilities = activeAbilitiesFor(skillType);
        if (unlockedActiveAbilities(abilities, progress.level()).isEmpty()) {
            gui.setSlot(33, buildLockedActiveItem(skillType, abilities, progress.level()));
        } else {
            gui.setSlot(33, buildActiveItem(player, skillType, progress.level(), activeAbilities)
                .addLoreLine(Component.empty())
                .addLoreLine(t("gui.active.click_select").copy().withStyle(ChatFormatting.GREEN))
                .setCallback((index, type, action, slotGui) -> openActiveSelector(player, skillType))
            );
        }

        gui.setSlot(45, new GuiElementBuilder(Items.ARROW)
            .setName(t("gui.common.back").copy().withStyle(ChatFormatting.YELLOW))
            .setCallback(backCallback(player, () -> openMain(player)))
        );
        gui.setSlot(49, new GuiElementBuilder(Items.PAPER)
            .setName(t("gui.main.leaderboard").copy().withStyle(ChatFormatting.AQUA))
            .addLoreLine(t("gui.detail.leaderboard_desc", skillName(skillType)).copy().withStyle(ChatFormatting.GRAY))
            .setCallback((index, type, action, slotGui) -> openLeaderboard(player, tabIndexForSkill(skillType)))
        );

        gui.open();
    }

    public static void openPassiveSelector(ServerPlayer player, SkillType skillType) {
        playPcClickSound(player);
        SimpleGui gui = new SimpleGui(MenuType.GENERIC_9x6, player, false);
        gui.setTitle(t("gui.title.passive_select", skillName(skillType)));
        fillBackground(gui);

        PlayerSkillProfile profile = SkillManager.getInstance().getProfile(player);
        int level = profile.getProgress(skillType).level();
        fillSection(gui, new int[]{19, 20, 21, 22, 23, 24, 25, 30, 31, 32}, Items.LIME_STAINED_GLASS_PANE, "Passive");

        List<PassiveType> passives = passiveAbilitiesFor(skillType);
        int[] slots = centeredSlots(passives.size());
        for (int i = 0; i < passives.size() && i < slots.length; i++) {
            PassiveType passive = passives.get(i);
            GuiElementBuilder builder = buildPassiveAbilityItem(player, passive, level);
            if (passive.isUnlocked(level)) {
                builder.addLoreLine(Component.empty())
                    .addLoreLine(t("gui.passive.click_equip").copy().withStyle(ChatFormatting.GREEN))
                    .setCallback((index, type, action, slotGui) -> {
                        SkillManager.getInstance().selectPassiveAbility(player, passive);
                        openDetail(player, skillType);
                    });
            }
            gui.setSlot(slots[i], builder);
        }

        gui.setSlot(45, new GuiElementBuilder(Items.ARROW)
            .setName(t("gui.common.back").copy().withStyle(ChatFormatting.YELLOW))
            .setCallback(backCallback(player, () -> openDetail(player, skillType)))
        );
        gui.setSlot(49, new GuiElementBuilder(Items.BARRIER)
            .setName(t("gui.passive.unequip").copy().withStyle(ChatFormatting.RED))
            .addLoreLine(t("gui.passive.unequip_desc").copy().withStyle(ChatFormatting.GRAY))
            .setCallback((index, type, action, slotGui) -> {
                SkillManager.getInstance().clearPassiveAbility(player, skillType);
                openDetail(player, skillType);
            })
        );

        gui.open();
    }

    public static void openActiveSelector(ServerPlayer player, SkillType skillType) {
        playPcClickSound(player);
        SimpleGui gui = new SimpleGui(MenuType.GENERIC_9x6, player, false);
        gui.setTitle(t("gui.title.active_select", skillName(skillType)));
        fillBackground(gui);

        PlayerSkillProfile profile = SkillManager.getInstance().getProfile(player);
        int level = profile.getProgress(skillType).level();
        ActiveAbilityTracker tracker = SkillManager.getInstance().getActiveAbilities();
        fillSection(gui, new int[]{19, 20, 21, 22, 23, 24, 25, 30, 31, 32}, Items.ORANGE_STAINED_GLASS_PANE, "Active");

        List<AbilityType> abilities = activeAbilitiesFor(skillType);
        if (abilities.isEmpty()) {
            gui.setSlot(22, new GuiElementBuilder(Items.BARRIER)
                .setName(t("gui.active.none").copy().withStyle(ChatFormatting.RED))
                .addLoreLine(t("gui.roadmap.no_active").copy().withStyle(ChatFormatting.GRAY))
            );
        }
        int[] slots = centeredSlots(abilities.size());
        for (int i = 0; i < abilities.size() && i < slots.length; i++) {
            AbilityType ability = abilities.get(i);
            GuiElementBuilder builder = buildActiveAbilityItem(player, ability, level, tracker);
            if (level >= ability.unlockLevel()) {
                builder.addLoreLine(Component.empty())
                    .addLoreLine(t("gui.active.click_select").copy().withStyle(ChatFormatting.GREEN))
                    .setCallback((index, type, action, slotGui) -> {
                        SkillManager.getInstance().selectActiveAbility(player, ability);
                        openDetail(player, skillType);
                    });
            }
            gui.setSlot(slots[i], builder);
        }

        gui.setSlot(45, new GuiElementBuilder(Items.ARROW)
            .setName(t("gui.common.back").copy().withStyle(ChatFormatting.YELLOW))
            .setCallback(backCallback(player, () -> openDetail(player, skillType)))
        );
        gui.setSlot(49, new GuiElementBuilder(Items.BARRIER)
            .setName(t("gui.active.unequip").copy().withStyle(ChatFormatting.RED))
            .addLoreLine(t("gui.active.unequip_desc").copy().withStyle(ChatFormatting.GRAY))
            .setCallback((index, type, action, slotGui) -> {
                SkillManager.getInstance().clearActiveAbility(player, skillType);
                openDetail(player, skillType);
            })
        );

        gui.open();
    }

    public static void openPassiveRoadmap(ServerPlayer player, SkillType skillType, int page) {
        playPcClickSound(player);
        SimpleGui gui = new SimpleGui(MenuType.GENERIC_9x6, player, false);
        gui.setTitle(t("gui.title.passive_roadmap", skillName(skillType)));
        fillBackground(gui);

        PlayerSkillProfile profile = SkillManager.getInstance().getProfile(player);
        int level = profile.getProgress(skillType).level();
        int capLevel = passiveCapLevel(skillType);
        int safePage = clampRoadmapPage(page, capLevel);
        fillPassiveRoadmap(gui, skillType, level, capLevel, safePage);

        addRoadmapControls(gui, player, skillType, safePage, capLevel, true);
        gui.setSlot(45, new GuiElementBuilder(Items.ARROW)
            .setName(t("gui.common.back").copy().withStyle(ChatFormatting.YELLOW))
            .setCallback(backCallback(player, () -> openDetail(player, skillType)))
        );

        gui.open();
    }

    public static void openPassiveRoadmap(ServerPlayer player, PassiveType passive, int page) {
        playPcClickSound(player);
        SimpleGui gui = new SimpleGui(MenuType.GENERIC_9x6, player, false);
        gui.setTitle(t("gui.title.passive_roadmap", Component.literal(passive.displayName())));
        fillBackground(gui);

        PlayerSkillProfile profile = SkillManager.getInstance().getProfile(player);
        int level = profile.getProgress(passive.skillType()).level();
        int capLevel = passiveCapLevel(passive.skillType());
        int safePage = clampRoadmapPage(page, capLevel);
        fillPassiveRoadmap(gui, passive, level, capLevel, safePage);

        addPassiveRoadmapControls(gui, player, passive, safePage, capLevel);
        gui.setSlot(45, new GuiElementBuilder(Items.ARROW)
            .setName(t("gui.common.back").copy().withStyle(ChatFormatting.YELLOW))
            .setCallback(backCallback(player, () -> openPassiveSelector(player, passive.skillType())))
        );

        gui.open();
    }

    public static void openActiveRoadmap(ServerPlayer player, SkillType skillType, int page) {
        playPcClickSound(player);
        SimpleGui gui = new SimpleGui(MenuType.GENERIC_9x6, player, false);
        gui.setTitle(t("gui.title.active_roadmap", skillName(skillType)));
        fillBackground(gui);

        PlayerSkillProfile profile = SkillManager.getInstance().getProfile(player);
        int level = profile.getProgress(skillType).level();
        AbilityType ability = SkillManager.getInstance().getSelectedAbility(player, skillType);

        if (ability == null) {
            gui.setSlot(13, new GuiElementBuilder(Items.BARRIER)
                .setName(t("gui.active.none").copy().withStyle(ChatFormatting.RED))
                .addLoreLine(t("gui.roadmap.no_active").copy().withStyle(ChatFormatting.GRAY))
            );
        } else {
            int capLevel = skillType == SkillType.HERBALISM || skillType == SkillType.TRAINING ? 1000 : 50;
            int safePage = clampRoadmapPage(page, capLevel);
            fillActiveRoadmap(gui, ability, level, capLevel, safePage);
            addRoadmapControls(gui, player, skillType, safePage, capLevel, false);
        }

        gui.setSlot(45, new GuiElementBuilder(Items.ARROW)
            .setName(t("gui.common.back").copy().withStyle(ChatFormatting.YELLOW))
            .setCallback(backCallback(player, () -> openDetail(player, skillType)))
        );

        gui.open();
    }

    public static void openActiveRoadmap(ServerPlayer player, AbilityType ability, int page) {
        playPcClickSound(player);
        SimpleGui gui = new SimpleGui(MenuType.GENERIC_9x6, player, false);
        gui.setTitle(t("gui.title.active_roadmap", Component.literal(ability.displayName())));
        fillBackground(gui);

        PlayerSkillProfile profile = SkillManager.getInstance().getProfile(player);
        int level = profile.getProgress(ability.skillType()).level();
        int capLevel = ability.skillType() == SkillType.HERBALISM || ability.skillType() == SkillType.TRAINING ? 1000 : 50;
        int safePage = clampRoadmapPage(page, capLevel);
        fillActiveRoadmap(gui, ability, level, capLevel, safePage);
        addActiveRoadmapControls(gui, player, ability, safePage, capLevel);

        gui.setSlot(45, new GuiElementBuilder(Items.ARROW)
            .setName(t("gui.common.back").copy().withStyle(ChatFormatting.YELLOW))
            .setCallback(backCallback(player, () -> openActiveSelector(player, ability.skillType())))
        );

        gui.open();
    }

    public static void openLeaderboard(ServerPlayer player, int tabIndex) {
        playPcClickSound(player);
        SimpleGui gui = new SimpleGui(MenuType.GENERIC_9x6, player, false);
        gui.setTitle(t("gui.title.leaderboard", leaderboardLabel(tabIndex)));
        fillBackground(gui);

        List<Map.Entry<UUID, PlayerSkillProfile>> rankedPlayers = new ArrayList<>(SkillPersistentState.get(player.server).entries());
        rankedPlayers.sort(Comparator
            .comparingInt((Map.Entry<UUID, PlayerSkillProfile> other) -> rankValue(other.getValue(), tabIndex))
            .thenComparingDouble(other -> tieBreakValue(other.getValue(), tabIndex))
            .reversed()
        );

        int slot = 10;
        for (int i = 0; i < rankedPlayers.size() && i < 10; i++) {
            Map.Entry<UUID, PlayerSkillProfile> ranked = rankedPlayers.get(i);
            SkillProgress progress = progressForTab(ranked.getValue(), tabIndex);
            gui.setSlot(slot++, new GuiElementBuilder(Items.PLAYER_HEAD)
                .setName(Component.literal((i + 1) + ". " + resolvePlayerName(player, ranked.getKey())).withStyle(ChatFormatting.GOLD))
                .addLoreLine(t("gui.common.level", rankValue(ranked.getValue(), tabIndex)).copy().withStyle(ChatFormatting.YELLOW))
                .addLoreLine(leaderboardXpLine(ranked.getValue(), progress, tabIndex))
            );
            if (slot == 17) {
                slot = 19;
            }
        }

        int previous = previousTab(tabIndex);
        int next = nextTab(tabIndex);

        gui.setSlot(45, new GuiElementBuilder(Items.ARROW)
            .setName(t("gui.common.back").copy().withStyle(ChatFormatting.YELLOW))
            .setCallback(backCallback(player, () -> openMain(player)))
        );
        gui.setSlot(47, new GuiElementBuilder(Items.SPECTRAL_ARROW)
            .setName(t("gui.leaderboard.previous", leaderboardLabel(previous)).copy().withStyle(ChatFormatting.GRAY))
            .setCallback((index, type, action, slotGui) -> openLeaderboard(player, previous))
        );
        gui.setSlot(51, new GuiElementBuilder(Items.SPECTRAL_ARROW)
            .setName(t("gui.leaderboard.next", leaderboardLabel(next)).copy().withStyle(ChatFormatting.GRAY))
            .setCallback((index, type, action, slotGui) -> openLeaderboard(player, next))
        );
        gui.setSlot(49, new GuiElementBuilder(iconForTab(tabIndex))
            .setName(leaderboardLabel(tabIndex).copy().withStyle(ChatFormatting.AQUA))
            .addLoreLine(t("gui.leaderboard.saved_players").copy().withStyle(ChatFormatting.GRAY))
        );

        gui.open();
    }

    private static void playPcClickSound(ServerPlayer player) {
        if (SUPPRESS_NEXT_CLICK_SOUND.remove(player.getUUID())) {
            return;
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), CobblemonSounds.GUI_CLICK, SoundSource.PLAYERS, 0.7F, 1.0F);
    }

    private static GuiElementInterface.ClickCallback backCallback(ServerPlayer player, Runnable action) {
        return (index, type, clickAction, slotGui) -> {
            playBackSound(player);
            SUPPRESS_NEXT_CLICK_SOUND.add(player.getUUID());
            action.run();
        };
    }

    private static void playBackSound(ServerPlayer player) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), CobblemonSounds.POKEDEX_CLOSE, SoundSource.PLAYERS, 0.7F, 1.0F);
    }

    private static void fillBackground(SimpleGui gui) {
        for (int i = 0; i < gui.getSize(); i++) {
            gui.setSlot(i, new GuiElementBuilder(Items.GRAY_STAINED_GLASS_PANE)
                .setName(Component.literal(" "))
                .hideDefaultTooltip()
            );
        }
    }

    private static void fillSection(SimpleGui gui, int[] slots, Item item, String label) {
        for (int slot : slots) {
            gui.setSlot(slot, new GuiElementBuilder(item)
                .setName(Component.literal(label).withStyle(ChatFormatting.DARK_GRAY))
                .hideDefaultTooltip()
            );
        }
    }

    private static void fillPassiveRoadmap(SimpleGui gui, SkillType skillType, int currentLevel, int capLevel, int page) {
        int startLevel = pageStartLevel(page);
        for (int i = 0; i < ROADMAP_SLOTS.length; i++) {
            int milestoneLevel = startLevel + i * ROADMAP_STEP;
            if (milestoneLevel > capLevel) {
                break;
            }

            gui.setSlot(ROADMAP_SLOTS[i], new GuiElementBuilder(roadmapTileItem(currentLevel, milestoneLevel))
                .setName(roadmapTileName(currentLevel, milestoneLevel))
                .addLoreLine(roadmapStatusLine(currentLevel, milestoneLevel))
                .addLoreLine(passiveValue(skillType, milestoneLevel).copy().withStyle(ChatFormatting.GRAY))
            );
        }
    }

    private static void fillPassiveRoadmap(SimpleGui gui, PassiveType passive, int currentLevel, int capLevel, int page) {
        int startLevel = pageStartLevel(page);
        for (int i = 0; i < ROADMAP_SLOTS.length; i++) {
            int milestoneLevel = startLevel + i * ROADMAP_STEP;
            if (milestoneLevel > capLevel) {
                break;
            }

            gui.setSlot(ROADMAP_SLOTS[i], new GuiElementBuilder(roadmapTileItem(currentLevel, milestoneLevel))
                .setName(roadmapTileName(currentLevel, milestoneLevel))
                .addLoreLine(roadmapStatusLine(currentLevel, milestoneLevel))
                .addLoreLine(passiveValue(passive, milestoneLevel).copy().withStyle(ChatFormatting.GRAY))
            );
        }
    }

    private static void fillActiveRoadmap(SimpleGui gui, AbilityType ability, int currentLevel, int capLevel, int page) {
        int startLevel = pageStartLevel(page);
        for (int i = 0; i < ROADMAP_SLOTS.length; i++) {
            int milestoneLevel = startLevel + i * ROADMAP_STEP;
            if (milestoneLevel > capLevel) {
                break;
            }

            gui.setSlot(ROADMAP_SLOTS[i], new GuiElementBuilder(roadmapTileItem(currentLevel, milestoneLevel))
                .setName(roadmapTileName(currentLevel, milestoneLevel))
                .addLoreLine(roadmapStatusLine(currentLevel, milestoneLevel))
                .addLoreLine(activeValue(ability, milestoneLevel).copy().withStyle(ChatFormatting.GRAY))
            );
        }
    }

    private static void addRoadmapControls(SimpleGui gui, ServerPlayer player, SkillType skillType, int page, int capLevel, boolean passive) {
        int maxPage = maxRoadmapPage(capLevel);
        int startLevel = pageStartLevel(page);
        int endLevel = Math.min(capLevel, startLevel + (ROADMAP_SLOTS.length - 1) * ROADMAP_STEP);

        gui.setSlot(4, new GuiElementBuilder(icon(skillType))
            .setName(skillName(skillType).copy().withStyle(ChatFormatting.GOLD))
            .addLoreLine(t("gui.roadmap.page_range", startLevel, endLevel).copy().withStyle(ChatFormatting.YELLOW))
            .addLoreLine(t("gui.roadmap.step_desc", ROADMAP_STEP).copy().withStyle(ChatFormatting.GRAY))
        );

        if (page > 0) {
            gui.setSlot(47, new GuiElementBuilder(Items.SPECTRAL_ARROW)
                .setName(t("gui.leaderboard.previous", t("gui.roadmap.page_range", pageStartLevel(page - 1), Math.min(capLevel, pageStartLevel(page - 1) + (ROADMAP_SLOTS.length - 1) * ROADMAP_STEP))).copy().withStyle(ChatFormatting.GRAY))
                .setCallback((index, type, action, slotGui) -> {
                    if (passive) {
                        openPassiveRoadmap(player, skillType, page - 1);
                    } else {
                        openActiveRoadmap(player, skillType, page - 1);
                    }
                })
            );
        }

        if (page < maxPage) {
            gui.setSlot(51, new GuiElementBuilder(Items.SPECTRAL_ARROW)
                .setName(t("gui.leaderboard.next", t("gui.roadmap.page_range", pageStartLevel(page + 1), Math.min(capLevel, pageStartLevel(page + 1) + (ROADMAP_SLOTS.length - 1) * ROADMAP_STEP))).copy().withStyle(ChatFormatting.GRAY))
                .setCallback((index, type, action, slotGui) -> {
                    if (passive) {
                        openPassiveRoadmap(player, skillType, page + 1);
                    } else {
                        openActiveRoadmap(player, skillType, page + 1);
                    }
                })
            );
        }
    }

    private static void addPassiveRoadmapControls(SimpleGui gui, ServerPlayer player, PassiveType passive, int page, int capLevel) {
        int maxPage = maxRoadmapPage(capLevel);
        int startLevel = pageStartLevel(page);
        int endLevel = Math.min(capLevel, startLevel + (ROADMAP_SLOTS.length - 1) * ROADMAP_STEP);

        gui.setSlot(4, new GuiElementBuilder(passiveIcon(passive))
            .setName(Component.literal(passive.displayName()).withStyle(ChatFormatting.GOLD))
            .addLoreLine(t("gui.roadmap.page_range", startLevel, endLevel).copy().withStyle(ChatFormatting.YELLOW))
            .addLoreLine(t("gui.roadmap.step_desc", ROADMAP_STEP).copy().withStyle(ChatFormatting.GRAY))
        );

        if (page > 0) {
            gui.setSlot(47, new GuiElementBuilder(Items.SPECTRAL_ARROW)
                .setName(t("gui.leaderboard.previous", t("gui.roadmap.page_range", pageStartLevel(page - 1), Math.min(capLevel, pageStartLevel(page - 1) + (ROADMAP_SLOTS.length - 1) * ROADMAP_STEP))).copy().withStyle(ChatFormatting.GRAY))
                .setCallback((index, type, action, slotGui) -> openPassiveRoadmap(player, passive, page - 1))
            );
        }

        if (page < maxPage) {
            gui.setSlot(51, new GuiElementBuilder(Items.SPECTRAL_ARROW)
                .setName(t("gui.leaderboard.next", t("gui.roadmap.page_range", pageStartLevel(page + 1), Math.min(capLevel, pageStartLevel(page + 1) + (ROADMAP_SLOTS.length - 1) * ROADMAP_STEP))).copy().withStyle(ChatFormatting.GRAY))
                .setCallback((index, type, action, slotGui) -> openPassiveRoadmap(player, passive, page + 1))
            );
        }
    }

    private static void addActiveRoadmapControls(SimpleGui gui, ServerPlayer player, AbilityType ability, int page, int capLevel) {
        int maxPage = maxRoadmapPage(capLevel);
        int startLevel = pageStartLevel(page);
        int endLevel = Math.min(capLevel, startLevel + (ROADMAP_SLOTS.length - 1) * ROADMAP_STEP);

        gui.setSlot(4, new GuiElementBuilder(activeIcon(ability))
            .setName(Component.literal(ability.displayName()).withStyle(ChatFormatting.GOLD))
            .addLoreLine(t("gui.roadmap.page_range", startLevel, endLevel).copy().withStyle(ChatFormatting.YELLOW))
            .addLoreLine(t("gui.roadmap.step_desc", ROADMAP_STEP).copy().withStyle(ChatFormatting.GRAY))
        );

        if (page > 0) {
            gui.setSlot(47, new GuiElementBuilder(Items.SPECTRAL_ARROW)
                .setName(t("gui.leaderboard.previous", t("gui.roadmap.page_range", pageStartLevel(page - 1), Math.min(capLevel, pageStartLevel(page - 1) + (ROADMAP_SLOTS.length - 1) * ROADMAP_STEP))).copy().withStyle(ChatFormatting.GRAY))
                .setCallback((index, type, action, slotGui) -> openActiveRoadmap(player, ability, page - 1))
            );
        }

        if (page < maxPage) {
            gui.setSlot(51, new GuiElementBuilder(Items.SPECTRAL_ARROW)
                .setName(t("gui.leaderboard.next", t("gui.roadmap.page_range", pageStartLevel(page + 1), Math.min(capLevel, pageStartLevel(page + 1) + (ROADMAP_SLOTS.length - 1) * ROADMAP_STEP))).copy().withStyle(ChatFormatting.GRAY))
                .setCallback((index, type, action, slotGui) -> openActiveRoadmap(player, ability, page + 1))
            );
        }
    }

    private static int[] centeredSlots(int count) {
        return switch (count) {
            case 1 -> new int[]{22};
            case 2 -> new int[]{21, 23};
            case 3 -> new int[]{20, 22, 24};
            case 4 -> new int[]{20, 21, 23, 24};
            default -> new int[]{19, 20, 21, 22, 23, 24, 25};
        };
    }

    private static Item roadmapTileItem(int currentLevel, int milestoneLevel) {
        if (currentLevel >= milestoneLevel) {
            return Items.LIME_STAINED_GLASS_PANE;
        }
        int nextMilestone = nextStep(currentLevel, ROADMAP_STEP, SkillProgress.MAX_LEVEL);
        if (milestoneLevel == nextMilestone) {
            return Items.YELLOW_STAINED_GLASS_PANE;
        }
        return Items.WHITE_STAINED_GLASS_PANE;
    }

    private static Component roadmapTileName(int currentLevel, int milestoneLevel) {
        ChatFormatting color = currentLevel >= milestoneLevel ? ChatFormatting.GREEN : ChatFormatting.GRAY;
        if (milestoneLevel == nextStep(currentLevel, ROADMAP_STEP, SkillProgress.MAX_LEVEL) && currentLevel < milestoneLevel) {
            color = ChatFormatting.YELLOW;
        }
        return t("gui.roadmap.level_tile", milestoneLevel).copy().withStyle(color);
    }

    private static Component roadmapStatusLine(int currentLevel, int milestoneLevel) {
        if (currentLevel >= milestoneLevel) {
            return t("gui.roadmap.status.unlocked").copy().withStyle(ChatFormatting.GREEN);
        }
        if (milestoneLevel == nextStep(currentLevel, ROADMAP_STEP, SkillProgress.MAX_LEVEL)) {
            return t("gui.roadmap.status.next").copy().withStyle(ChatFormatting.YELLOW);
        }
        return t("gui.roadmap.status.locked").copy().withStyle(ChatFormatting.DARK_GRAY);
    }

    private static int clampRoadmapPage(int page, int capLevel) {
        return Math.min(Math.max(0, page), maxRoadmapPage(capLevel));
    }

    private static int maxRoadmapPage(int capLevel) {
        int milestoneCount = Math.max(1, capLevel / ROADMAP_STEP);
        return Math.max(0, (milestoneCount - 1) / ROADMAP_SLOTS.length);
    }

    private static int pageStartLevel(int page) {
        return ROADMAP_STEP + page * ROADMAP_SLOTS.length * ROADMAP_STEP;
    }

    private static int previousTab(int current) {
        return current <= 0 ? SkillType.values().length : current - 1;
    }

    private static int nextTab(int current) {
        return current >= SkillType.values().length ? 0 : current + 1;
    }

    private static int tabIndexForSkill(SkillType skillType) {
        return skillType.ordinal() + 1;
    }

    private static Component leaderboardLabel(int tabIndex) {
        return tabIndex == 0 ? t("gui.leaderboard.overall") : skillName(SkillType.values()[tabIndex - 1]);
    }

    private static Item iconForTab(int tabIndex) {
        return tabIndex == 0 ? Items.NETHER_STAR : icon(SkillType.values()[tabIndex - 1]);
    }

    private static int rankValue(PlayerSkillProfile profile, int tabIndex) {
        if (tabIndex == 0) {
            int total = 0;
            for (SkillType type : SkillType.values()) {
                total += profile.getProgress(type).level();
            }
            return total;
        }
        return profile.getProgress(SkillType.values()[tabIndex - 1]).level();
    }

    private static double tieBreakValue(PlayerSkillProfile profile, int tabIndex) {
        if (tabIndex == 0) {
            double total = 0.0;
            for (SkillType type : SkillType.values()) {
                total += profile.getProgress(type).totalXp();
            }
            return total;
        }
        return profile.getProgress(SkillType.values()[tabIndex - 1]).totalXp();
    }

    private static SkillProgress progressForTab(PlayerSkillProfile profile, int tabIndex) {
        return tabIndex == 0 ? null : profile.getProgress(SkillType.values()[tabIndex - 1]);
    }

    private static Component leaderboardXpLine(PlayerSkillProfile profile, SkillProgress progress, int tabIndex) {
        if (tabIndex == 0) {
            return Component.literal(String.format("Total XP %.0f", totalXp(profile))).withStyle(ChatFormatting.GRAY);
        }
        return Component.literal(xpLine(progress)).withStyle(ChatFormatting.GRAY);
    }

    private static double totalXp(PlayerSkillProfile profile) {
        double total = 0.0;
        for (SkillType type : SkillType.values()) {
            total += profile.getProgress(type).totalXp();
        }
        return total;
    }

    private static String xpLine(SkillProgress progress) {
        int nextLevelXp = SkillProgress.xpRequiredForNextLevel(progress.level());
        return nextLevelXp <= 0 ? "XP MAX" : String.format("XP %.0f/%d", progress.xpIntoLevel(), nextLevelXp);
    }

    private static String resolvePlayerName(ServerPlayer viewer, UUID playerId) {
        ServerPlayer online = viewer.server.getPlayerList().getPlayer(playerId);
        if (online != null) {
            return online.getGameProfile().getName();
        }
        var cached = viewer.server.getProfileCache().get(playerId);
        if (cached.isPresent()) {
            return cached.get().getName();
        }
        return playerId.toString().substring(0, 8);
    }

    private static Item icon(SkillType skillType) {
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
        };
    }

    private static Component skillName(SkillType skillType) {
        return Component.translatable(skillType.translationKey());
    }

    private static List<Component> passiveDescription(SkillType skillType, int level) {
        List<PassiveType> passives = passiveAbilitiesFor(skillType);
        if (!passives.isEmpty()) {
            List<Component> lines = new ArrayList<>();
            lines.add(t("gui.passive.multiple", passives.size()).copy().withStyle(ChatFormatting.YELLOW));
            for (PassiveType passive : passives) {
                ChatFormatting color = passive.isUnlocked(level) ? ChatFormatting.GRAY : ChatFormatting.DARK_GRAY;
                lines.add(Component.literal(passive.displayName()).withStyle(color));
            }
            return lines;
        }

        List<Component> lines = new ArrayList<>();
        switch (skillType) {
            case MINING -> {
                lines.add(t("gui.passive.current_chance", formatPercent(mcmmoDoubleDropChance(level))).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.mining.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.mining.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case WOODCUTTING -> {
                lines.add(t("gui.passive.current_chance", formatPercent(mcmmoDoubleDropChance(level))).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.woodcutting.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.woodcutting.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case EXCAVATION -> {
                lines.add(t("gui.passive.excavation.value", formatPercent(SkillTables.archaeologyRank(level) * 2.0)).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.excavation.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.excavation.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case ACROBATICS -> {
                lines.add(t("gui.passive.current_chance", formatPercent(SkillTables.acrobaticsRollChance(level))).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.acrobatics.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.acrobatics.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case FISHING -> {
                lines.add(t("gui.passive.current_chance", formatPercent(SkillTables.fishingTreasureHunterChance(level))).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.fishing.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.fishing.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case SWORDS -> {
                lines.add(t("gui.passive.swords.value", formatPercent(SkillTables.swordsBleedChance(level)), SkillTables.swordsBleedSeconds(level)).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.swords.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.swords.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case AXES -> {
                lines.add(t("gui.passive.axes.value", formatPercent(SkillTables.axesArmorImpactChance(level)), SkillTables.axesArmorImpactSeconds(level)).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.axes.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.axes.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case UNARMED -> {
                lines.add(t("gui.passive.unarmed.iron_arm.value", formatPercent(SkillTables.unarmedIronArmChance(level))).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.unarmed.iron_arm.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.unarmed.iron_arm.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
                lines.add(Component.empty());
                lines.add(t("gui.passive.unarmed.heavy_hands.value", SkillTables.unarmedBaseDamageBonus(level)).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.unarmed.heavy_hands.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.unarmed.heavy_hands.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
                lines.add(Component.empty());
                lines.add(t("gui.passive.unarmed.flash_insight.value", formatPercent(SkillTables.unarmedBlackFlashChance(level))).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.unarmed.flash_insight.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.unarmed.flash_insight.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case ARCHERY -> {
                lines.add(t("gui.passive.archery.value", formatPercent(SkillTables.archeryDazeChance(level)), SkillTables.archeryDazeSeconds(level)).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.archery.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.archery.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case HERBALISM -> {
                lines.add(t("gui.passive.herbalism.green_thumb.value", formatPercent(SkillTables.herbalismGreenThumbChance(level)), formatPercent(SkillTables.herbalismFreeReplantChance(level))).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.herbalism.green_thumb.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.herbalism.green_thumb.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
                lines.add(Component.empty());
                lines.add(t("gui.passive.herbalism.double_drops.value", formatPercent(SkillTables.herbalismDoubleDropsChance(level))).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.herbalism.double_drops.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.herbalism.double_drops.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
                lines.add(Component.empty());
                lines.add(t("gui.passive.herbalism.farmers_diet.value", SkillTables.herbalismFarmersDietBonusNutrition(level)).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.herbalism.farmers_diet.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.herbalism.farmers_diet.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case ALCHEMY -> {
                lines.add(t("gui.passive.current_chance", formatPercent(SkillTables.alchemyPotionBountyChance(level))).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.alchemy.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.alchemy.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case REPAIR -> {
                lines.add(t("gui.passive.repair.value", formatPercent(SkillTables.repairMasteryChance(level)), SkillTables.repairMasteryRefundLevels(level, 3)).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.repair.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.repair.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case SMELTING -> {
                lines.add(t("gui.passive.current_chance", formatPercent(SkillTables.smeltingSecondSmeltChance(level))).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.smelting.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.smelting.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case TRAINING -> {
                lines.add(t("gui.passive.current_bonus", formatPercent(SkillTables.trainingBattleExperienceBonusPercent(level))).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.training.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.training.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
                lines.add(Component.empty());
                lines.add(t("gui.passive.training.battle_bond.value", SkillTables.trainingBattleBondFriendshipBonus(level)).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.training.battle_bond.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.training.battle_bond.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
                lines.add(Component.empty());
                lines.add(t("gui.passive.training.second_wind.value", formatPercent(SkillTables.trainingSecondWindChance(level))).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.training.second_wind.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.training.second_wind.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case CAPTURE -> {
                lines.add(t("gui.passive.current_bonus", formatPercent(SkillTables.captureCatchRateBonusPercent(level))).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.capture.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.capture.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
                lines.add(Component.empty());
                lines.add(t("gui.passive.capture.ball_salvage.value", formatPercent(SkillTables.captureBallSalvageChance(level))).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.capture.ball_salvage.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.capture.ball_salvage.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
                lines.add(Component.empty());
                lines.add(t("gui.passive.capture.critical_eye.value", formatPercent(SkillTables.captureCriticalEyeChance(level))).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.capture.critical_eye.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.capture.critical_eye.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case BREEDING -> {
                lines.add(t("gui.passive.breeding.value", SkillTables.breedingWarmNestFriendshipBonus(level)).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.breeding.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.breeding.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
                lines.add(Component.empty());
                lines.add(t("gui.passive.breeding.perfect_potential.value", formatPercent(SkillTables.breedingPerfectPotentialChance(level))).copy().withStyle(ChatFormatting.YELLOW));
                lines.add(t("gui.passive.breeding.perfect_potential.name").copy().withStyle(ChatFormatting.GRAY));
                lines.add(t("gui.passive.breeding.perfect_potential.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        lines.add(nextPassiveLine(skillType, level));
        return lines;
    }

    private static List<Component> passiveDescription(PassiveType passive, int level) {
        List<Component> lines = new ArrayList<>();
        ChatFormatting valueColor = passive.isUnlocked(level) ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY;
        if (!passive.isUnlocked(level)) {
            lines.add(t("gui.passive.unlocks", passive.unlockLevel()).copy().withStyle(ChatFormatting.RED));
        }

        switch (passive) {
            case MINING_DOUBLE_DROPS -> {
                lines.add(t("gui.passive.current_chance", formatPercent(mcmmoDoubleDropChance(level))).copy().withStyle(valueColor));
                lines.add(t("gui.passive.mining.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case HARVEST_LUMBER -> {
                lines.add(t("gui.passive.current_chance", formatPercent(mcmmoDoubleDropChance(level))).copy().withStyle(valueColor));
                lines.add(t("gui.passive.woodcutting.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case ARCHAEOLOGY -> {
                lines.add(t("gui.passive.excavation.value", formatPercent(SkillTables.archaeologyRank(level) * 2.0)).copy().withStyle(valueColor));
                lines.add(t("gui.passive.excavation.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case ROLL -> {
                lines.add(t("gui.passive.current_chance", formatPercent(SkillTables.acrobaticsRollChance(level))).copy().withStyle(valueColor));
                lines.add(t("gui.passive.acrobatics.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case TREASURE_HUNTER -> {
                lines.add(t("gui.passive.current_chance", formatPercent(SkillTables.fishingTreasureHunterChance(level))).copy().withStyle(valueColor));
                lines.add(t("gui.passive.fishing.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case BLEED -> {
                lines.add(t("gui.passive.swords.value", formatPercent(SkillTables.swordsBleedChance(level)), SkillTables.swordsBleedSeconds(level)).copy().withStyle(valueColor));
                lines.add(t("gui.passive.swords.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case ARMOR_IMPACT -> {
                lines.add(t("gui.passive.axes.value", formatPercent(SkillTables.axesArmorImpactChance(level)), SkillTables.axesArmorImpactSeconds(level)).copy().withStyle(valueColor));
                lines.add(t("gui.passive.axes.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case GREEN_THUMB -> {
                lines.add(t("gui.passive.herbalism.green_thumb.value", formatPercent(SkillTables.herbalismGreenThumbChance(level)), formatPercent(SkillTables.herbalismFreeReplantChance(level))).copy().withStyle(valueColor));
                lines.add(t("gui.passive.herbalism.green_thumb.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case DOUBLE_DROPS -> {
                lines.add(t("gui.passive.herbalism.double_drops.value", formatPercent(SkillTables.herbalismDoubleDropsChance(level))).copy().withStyle(valueColor));
                lines.add(t("gui.passive.herbalism.double_drops.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case FARMERS_DIET -> {
                lines.add(t("gui.passive.herbalism.farmers_diet.value", SkillTables.herbalismFarmersDietBonusNutrition(level)).copy().withStyle(valueColor));
                lines.add(t("gui.passive.herbalism.farmers_diet.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case ALCHEMISTS_BOUNTY -> {
                lines.add(t("gui.passive.current_chance", formatPercent(SkillTables.alchemyPotionBountyChance(level))).copy().withStyle(valueColor));
                lines.add(t("gui.passive.alchemy.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case REPAIR_MASTERY -> {
                lines.add(t("gui.passive.repair.value", formatPercent(SkillTables.repairMasteryChance(level)), SkillTables.repairMasteryRefundLevels(level, 3)).copy().withStyle(valueColor));
                lines.add(t("gui.passive.repair.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case SECOND_SMELT -> {
                lines.add(t("gui.passive.current_chance", formatPercent(SkillTables.smeltingSecondSmeltChance(level))).copy().withStyle(valueColor));
                lines.add(t("gui.passive.smelting.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case MENTOR -> {
                lines.add(t("gui.passive.current_bonus", formatPercent(SkillTables.trainingBattleExperienceBonusPercent(level))).copy().withStyle(valueColor));
                lines.add(t("gui.passive.training.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case BATTLE_BOND -> {
                lines.add(t("gui.passive.training.battle_bond.value", SkillTables.trainingBattleBondFriendshipBonus(level)).copy().withStyle(valueColor));
                lines.add(t("gui.passive.training.battle_bond.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case SECOND_WIND -> {
                lines.add(t("gui.passive.training.second_wind.value", formatPercent(SkillTables.trainingSecondWindChance(level))).copy().withStyle(valueColor));
                lines.add(t("gui.passive.training.second_wind.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case STEADY_HAND -> {
                lines.add(t("gui.passive.current_bonus", formatPercent(SkillTables.captureCatchRateBonusPercent(level))).copy().withStyle(valueColor));
                lines.add(t("gui.passive.capture.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case BALL_SALVAGE -> {
                lines.add(t("gui.passive.capture.ball_salvage.value", formatPercent(SkillTables.captureBallSalvageChance(level))).copy().withStyle(valueColor));
                lines.add(t("gui.passive.capture.ball_salvage.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case CRITICAL_EYE -> {
                lines.add(t("gui.passive.capture.critical_eye.value", formatPercent(SkillTables.captureCriticalEyeChance(level))).copy().withStyle(valueColor));
                lines.add(t("gui.passive.capture.critical_eye.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case IRON_ARM -> {
                lines.add(t("gui.passive.unarmed.iron_arm.value", formatPercent(SkillTables.unarmedIronArmChance(level))).copy().withStyle(valueColor));
                lines.add(t("gui.passive.unarmed.iron_arm.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case HEAVY_HANDS -> {
                lines.add(t("gui.passive.unarmed.heavy_hands.value", SkillTables.unarmedBaseDamageBonus(level)).copy().withStyle(valueColor));
                lines.add(t("gui.passive.unarmed.heavy_hands.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case FLASH_INSIGHT -> {
                lines.add(t("gui.passive.unarmed.flash_insight.value", formatPercent(SkillTables.unarmedBlackFlashChance(level))).copy().withStyle(valueColor));
                lines.add(t("gui.passive.unarmed.flash_insight.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case DAZE -> {
                lines.add(t("gui.passive.archery.value", formatPercent(SkillTables.archeryDazeChance(level)), SkillTables.archeryDazeSeconds(level)).copy().withStyle(valueColor));
                lines.add(t("gui.passive.archery.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case WARM_NEST -> {
                lines.add(t("gui.passive.breeding.value", SkillTables.breedingWarmNestFriendshipBonus(level)).copy().withStyle(valueColor));
                lines.add(t("gui.passive.breeding.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case NURTURING -> {
                lines.add(t("gui.passive.breeding.value", SkillTables.breedingEggFriendshipBonus(level)).copy().withStyle(valueColor));
                lines.add(t("gui.passive.breeding.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            case PERFECT_POTENTIAL -> {
                lines.add(t("gui.passive.breeding.perfect_potential.value", formatPercent(SkillTables.breedingPerfectPotentialChance(level))).copy().withStyle(valueColor));
                lines.add(t("gui.passive.breeding.perfect_potential.desc").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        lines.add(nextPassiveLine(passive, level));
        return lines;
    }

    private static List<Component> activeDescription(ServerPlayer player, SkillType skillType, int level, ActiveAbilityTracker tracker) {
        List<Component> lines = new ArrayList<>();
        AbilityType ability = SkillManager.getInstance().getSelectedAbility(player, skillType);
        if (ability == null) {
            lines.add(t("gui.active.no_selection").copy().withStyle(ChatFormatting.DARK_GRAY));
            return lines;
        }

        return activeDescription(player, ability, level, tracker);
    }

    private static List<Component> activeDescription(ServerPlayer player, AbilityType ability, int level, ActiveAbilityTracker tracker) {
        List<Component> lines = new ArrayList<>();
        String status;
        long activeSeconds = tracker.remainingActiveSeconds(player, ability);
        long cooldownSeconds = tracker.remainingCooldownSeconds(player, ability);
        if (activeSeconds > 0) {
            status = t("gui.active.status.active", activeSeconds).getString();
        } else if (cooldownSeconds > 0) {
            status = t("gui.active.status.cooldown", cooldownSeconds).getString();
        } else if (level >= ability.unlockLevel()) {
            status = t("gui.active.status.ready").getString();
        } else {
            status = t("gui.active.status.unlock", ability.unlockLevel()).getString();
        }

        lines.add(Component.literal(ability.displayName()).withStyle(ChatFormatting.GRAY));
        if (ability.activationMode() == AbilityActivationMode.TIMED) {
            lines.add(t("gui.active.duration", ability.durationSeconds(level)).copy().withStyle(ChatFormatting.DARK_GRAY));
        } else if (ability.activationMode() == AbilityActivationMode.NEXT_BATTLE) {
            lines.add(t("gui.active.next_battle").copy().withStyle(ChatFormatting.DARK_GRAY));
        } else {
            lines.add(t("gui.active.instant").copy().withStyle(ChatFormatting.DARK_GRAY));
        }
        lines.add(t("gui.active.cooldown", ability.cooldownSeconds()).copy().withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.literal(status).withStyle(ChatFormatting.YELLOW));
        lines.add(nextActiveLine(ability, level));
        lines.add(activeOverview(ability));
        return lines;
    }

    private static Component nextPassiveLine(PassiveType passive, int level) {
        int nextLevel = nextPassiveMilestone(passive, level);
        if (nextLevel <= level) {
            return t("gui.ability.next.max").copy().withStyle(ChatFormatting.DARK_GRAY);
        }
        return t("gui.ability.next.passive", nextLevel, passiveValue(passive, nextLevel)).copy().withStyle(ChatFormatting.AQUA);
    }

    private static Component nextPassiveLine(SkillType skillType, int level) {
        int nextLevel = nextPassiveMilestone(skillType, level);
        if (nextLevel <= level) {
            return t("gui.ability.next.max").copy().withStyle(ChatFormatting.DARK_GRAY);
        }
        return t("gui.ability.next.passive", nextLevel, passiveValue(skillType, nextLevel)).copy().withStyle(ChatFormatting.AQUA);
    }

    private static Component nextActiveLine(AbilityType ability, int level) {
        int nextLevel = nextActiveMilestone(ability, level);
        if (nextLevel <= level) {
            return t("gui.ability.next.max").copy().withStyle(ChatFormatting.DARK_GRAY);
        }
        return t("gui.ability.next.active", nextLevel, activeValue(ability, nextLevel)).copy().withStyle(ChatFormatting.AQUA);
    }

    private static AbilityType activeAbility(SkillType skillType) {
        List<AbilityType> abilities = activeAbilitiesFor(skillType);
        return abilities.isEmpty() ? null : abilities.getFirst();
    }

    private static List<AbilityType> activeAbilitiesFor(SkillType skillType) {
        return switch (skillType) {
            case MINING -> List.of(AbilityType.SUPER_BREAKER);
            case WOODCUTTING -> List.of(AbilityType.TREE_FELLER);
            case EXCAVATION -> List.of(AbilityType.GIGA_DRILL_BREAKER);
            case SWORDS -> List.of(AbilityType.SERRATED_STRIKES);
            case AXES -> List.of(AbilityType.SKULL_SPLITTER);
            case UNARMED -> List.of(AbilityType.BERSERK, AbilityType.BLACK_FLASH, AbilityType.IRON_GUARD);
            case HERBALISM -> List.of(AbilityType.GROWTH_PULSE, AbilityType.GREEN_TERRA);
            case TRAINING -> List.of(AbilityType.COACHS_FOCUS, AbilityType.INTENSIVE_TRAINING);
            default -> List.of();
        };
    }

    private static List<AbilityType> unlockedActiveAbilities(List<AbilityType> abilities, int level) {
        List<AbilityType> unlocked = new ArrayList<>();
        for (AbilityType ability : abilities) {
            if (level >= ability.unlockLevel()) {
                unlocked.add(ability);
            }
        }
        return unlocked;
    }

    private static List<PassiveType> unlockedPassiveAbilities(List<PassiveType> passives, int level) {
        List<PassiveType> unlocked = new ArrayList<>();
        for (PassiveType passive : passives) {
            if (passive.isUnlocked(level)) {
                unlocked.add(passive);
            }
        }
        return unlocked;
    }

    private static List<PassiveType> passiveAbilitiesFor(SkillType skillType) {
        return switch (skillType) {
            case MINING -> List.of(PassiveType.MINING_DOUBLE_DROPS);
            case WOODCUTTING -> List.of(PassiveType.HARVEST_LUMBER);
            case EXCAVATION -> List.of(PassiveType.ARCHAEOLOGY);
            case ACROBATICS -> List.of(PassiveType.ROLL);
            case FISHING -> List.of(PassiveType.TREASURE_HUNTER);
            case SWORDS -> List.of(PassiveType.BLEED);
            case AXES -> List.of(PassiveType.ARMOR_IMPACT);
            case HERBALISM -> List.of(PassiveType.GREEN_THUMB, PassiveType.DOUBLE_DROPS, PassiveType.FARMERS_DIET);
            case ALCHEMY -> List.of(PassiveType.ALCHEMISTS_BOUNTY);
            case REPAIR -> List.of(PassiveType.REPAIR_MASTERY);
            case SMELTING -> List.of(PassiveType.SECOND_SMELT);
            case TRAINING -> List.of(PassiveType.MENTOR, PassiveType.BATTLE_BOND, PassiveType.SECOND_WIND);
            case CAPTURE -> List.of(PassiveType.STEADY_HAND, PassiveType.BALL_SALVAGE, PassiveType.CRITICAL_EYE);
            case BREEDING -> List.of(PassiveType.WARM_NEST, PassiveType.NURTURING, PassiveType.PERFECT_POTENTIAL);
            case UNARMED -> List.of(PassiveType.IRON_ARM, PassiveType.HEAVY_HANDS, PassiveType.FLASH_INSIGHT);
            case ARCHERY -> List.of(PassiveType.DAZE);
        };
    }

    private static Component passiveValue(SkillType skillType, int level) {
        return switch (skillType) {
            case MINING -> t("gui.roadmap.value.chance", t("gui.passive.mining.name"), formatPercent(mcmmoDoubleDropChance(level)));
            case WOODCUTTING -> t("gui.roadmap.value.chance", t("gui.passive.woodcutting.name"), formatPercent(mcmmoDoubleDropChance(level)));
            case EXCAVATION -> t(
                "gui.roadmap.value.excavation",
                t("gui.passive.excavation.name"),
                formatPercent(SkillTables.archaeologyRank(level) * 2.0),
                SkillTables.archaeologyRank(level)
            );
            case ACROBATICS -> t("gui.roadmap.value.chance", t("gui.passive.acrobatics.name"), formatPercent(SkillTables.acrobaticsRollChance(level)));
            case FISHING -> t("gui.roadmap.value.chance", t("gui.passive.fishing.name"), formatPercent(SkillTables.fishingTreasureHunterChance(level)));
            case SWORDS -> t("gui.roadmap.value.chance_duration", t("gui.passive.swords.name"), formatPercent(SkillTables.swordsBleedChance(level)), SkillTables.swordsBleedSeconds(level));
            case AXES -> t("gui.roadmap.value.chance_duration", t("gui.passive.axes.name"), formatPercent(SkillTables.axesArmorImpactChance(level)), SkillTables.axesArmorImpactSeconds(level));
            case UNARMED -> t("gui.roadmap.value.chance", t("gui.passive.unarmed.iron_arm.name"), formatPercent(SkillTables.unarmedIronArmChance(level)));
            case ARCHERY -> t("gui.roadmap.value.chance_duration", t("gui.passive.archery.name"), formatPercent(SkillTables.archeryDazeChance(level)), SkillTables.archeryDazeSeconds(level));
            case HERBALISM -> t("gui.roadmap.value.chance", t("gui.passive.herbalism.name"), formatPercent(SkillTables.herbalismGreenThumbChance(level)));
            case ALCHEMY -> t("gui.roadmap.value.chance", t("gui.passive.alchemy.name"), formatPercent(SkillTables.alchemyPotionBountyChance(level)));
            case REPAIR -> t("gui.roadmap.value.repair", t("gui.passive.repair.name"), formatPercent(SkillTables.repairMasteryChance(level)), SkillTables.repairMasteryRefundLevels(level, 3));
            case SMELTING -> t("gui.roadmap.value.chance", t("gui.passive.smelting.name"), formatPercent(SkillTables.smeltingSecondSmeltChance(level)));
            case TRAINING -> t("gui.roadmap.value.bonus", t("gui.passive.training.name"), formatPercent(SkillTables.trainingBattleExperienceBonusPercent(level)));
            case CAPTURE -> t("gui.roadmap.value.bonus", t("gui.passive.capture.name"), formatPercent(SkillTables.captureCatchRateBonusPercent(level)));
            case BREEDING -> t("gui.roadmap.value.friendship", t("gui.passive.breeding.name"), SkillTables.breedingWarmNestFriendshipBonus(level));
        };
    }

    private static Component passiveValue(PassiveType passive, int level) {
        return switch (passive) {
            case MINING_DOUBLE_DROPS -> t("gui.roadmap.value.chance", passive.displayName(), formatPercent(mcmmoDoubleDropChance(level)));
            case HARVEST_LUMBER -> t("gui.roadmap.value.chance", passive.displayName(), formatPercent(mcmmoDoubleDropChance(level)));
            case ARCHAEOLOGY -> t("gui.roadmap.value.excavation", passive.displayName(), formatPercent(SkillTables.archaeologyRank(level) * 2.0), SkillTables.archaeologyRank(level));
            case ROLL -> t("gui.roadmap.value.chance", passive.displayName(), formatPercent(SkillTables.acrobaticsRollChance(level)));
            case TREASURE_HUNTER -> t("gui.roadmap.value.chance", passive.displayName(), formatPercent(SkillTables.fishingTreasureHunterChance(level)));
            case BLEED -> t("gui.roadmap.value.chance_duration", passive.displayName(), formatPercent(SkillTables.swordsBleedChance(level)), SkillTables.swordsBleedSeconds(level));
            case ARMOR_IMPACT -> t("gui.roadmap.value.chance_duration", passive.displayName(), formatPercent(SkillTables.axesArmorImpactChance(level)), SkillTables.axesArmorImpactSeconds(level));
            case GREEN_THUMB -> t("gui.passive.herbalism.green_thumb.value", formatPercent(SkillTables.herbalismGreenThumbChance(level)), formatPercent(SkillTables.herbalismFreeReplantChance(level)));
            case DOUBLE_DROPS -> t("gui.passive.herbalism.double_drops.value", formatPercent(SkillTables.herbalismDoubleDropsChance(level)));
            case FARMERS_DIET -> t("gui.passive.herbalism.farmers_diet.value", SkillTables.herbalismFarmersDietBonusNutrition(level));
            case ALCHEMISTS_BOUNTY -> t("gui.roadmap.value.chance", passive.displayName(), formatPercent(SkillTables.alchemyPotionBountyChance(level)));
            case REPAIR_MASTERY -> t("gui.roadmap.value.repair", passive.displayName(), formatPercent(SkillTables.repairMasteryChance(level)), SkillTables.repairMasteryRefundLevels(level, 3));
            case SECOND_SMELT -> t("gui.roadmap.value.chance", passive.displayName(), formatPercent(SkillTables.smeltingSecondSmeltChance(level)));
            case MENTOR -> t("gui.roadmap.value.bonus", passive.displayName(), formatPercent(SkillTables.trainingBattleExperienceBonusPercent(level)));
            case BATTLE_BOND -> t("gui.passive.training.battle_bond.value", SkillTables.trainingBattleBondFriendshipBonus(level));
            case SECOND_WIND -> t("gui.passive.training.second_wind.value", formatPercent(SkillTables.trainingSecondWindChance(level)));
            case STEADY_HAND -> t("gui.roadmap.value.bonus", passive.displayName(), formatPercent(SkillTables.captureCatchRateBonusPercent(level)));
            case BALL_SALVAGE -> t("gui.passive.capture.ball_salvage.value", formatPercent(SkillTables.captureBallSalvageChance(level)));
            case CRITICAL_EYE -> t("gui.passive.capture.critical_eye.value", formatPercent(SkillTables.captureCriticalEyeChance(level)));
            case IRON_ARM -> t("gui.passive.unarmed.iron_arm.value", formatPercent(SkillTables.unarmedIronArmChance(level)));
            case HEAVY_HANDS -> t("gui.passive.unarmed.heavy_hands.value", SkillTables.unarmedBaseDamageBonus(level));
            case FLASH_INSIGHT -> t("gui.passive.unarmed.flash_insight.value", formatPercent(SkillTables.unarmedBlackFlashChance(level)));
            case DAZE -> t("gui.roadmap.value.chance_duration", passive.displayName(), formatPercent(SkillTables.archeryDazeChance(level)), SkillTables.archeryDazeSeconds(level));
            case WARM_NEST -> t("gui.roadmap.value.friendship", passive.displayName(), SkillTables.breedingWarmNestFriendshipBonus(level));
            case NURTURING -> t("gui.roadmap.value.friendship", passive.displayName(), SkillTables.breedingEggFriendshipBonus(level));
            case PERFECT_POTENTIAL -> t("gui.passive.breeding.perfect_potential.value", formatPercent(SkillTables.breedingPerfectPotentialChance(level)));
        };
    }

    private static Component activeValue(AbilityType ability, int level) {
        if (ability.activationMode() == AbilityActivationMode.INSTANT) {
            return t("gui.roadmap.active.instant_value", ability.displayName(), SkillTables.growthPulseRadius(level), SkillTables.growthPulseMaxTargets(level), ability.cooldownSeconds());
        }
        if (ability.activationMode() == AbilityActivationMode.NEXT_BATTLE) {
            return t("gui.roadmap.active.next_battle_value", ability.displayName(), ability.cooldownSeconds());
        }
        return t("gui.roadmap.active.value", ability.displayName(), ability.durationSeconds(level), ability.cooldownSeconds());
    }

    private static int nextPassiveMilestone(SkillType skillType, int level) {
        return switch (skillType) {
            case MINING, WOODCUTTING -> nextStep(level, 50, 1000);
            case EXCAVATION -> nextFrom(level, 1, 25, 35, 50, 65, 75, 85, 100);
            case SWORDS, AXES -> nextFrom(level, 10, 25, 35, 50, 65, 75, 85, 100);
            case ARCHERY -> nextFrom(level, 10, 30, 50, 60, 90, 100);
            case HERBALISM, TRAINING, CAPTURE, BREEDING -> nextStep(level, 5, 1000);
            default -> nextStep(level, 10, passiveCapLevel(skillType));
        };
    }

    private static int nextPassiveMilestone(PassiveType passive, int level) {
        if (level < passive.unlockLevel()) {
            return passive.unlockLevel();
        }
        return nextStep(level, 5, passiveCapLevel(passive.skillType()));
    }

    private static int passiveCapLevel(SkillType skillType) {
        return switch (skillType) {
            case MINING, WOODCUTTING, HERBALISM, TRAINING, CAPTURE, BREEDING -> 1000;
            case EXCAVATION, ACROBATICS, FISHING, SWORDS, AXES, UNARMED, ARCHERY, ALCHEMY, REPAIR, SMELTING -> 100;
        };
    }

    private static int nextActiveMilestone(AbilityType ability, int level) {
        if (level < ability.unlockLevel()) {
            return ability.unlockLevel();
        }
        int cap = ability.skillType() == SkillType.HERBALISM || ability.skillType() == SkillType.TRAINING ? 1000 : 50;
        return nextStep(level, 5, cap);
    }

    private static int nextStep(int level, int step, int cap) {
        if (level >= cap) {
            return level;
        }
        int next = ((level / step) + 1) * step;
        return Math.min(next, cap);
    }

    private static int nextFrom(int level, int... milestones) {
        for (int milestone : milestones) {
            if (milestone > level) {
                return milestone;
            }
        }
        return level;
    }

    private static GuiElementBuilder buildPassiveItem(ServerPlayer player, SkillType skillType, int level) {
        PassiveType selected = SkillManager.getInstance().getSelectedPassive(player, skillType);
        GuiElementBuilder builder = new GuiElementBuilder(selected == null ? Items.BARRIER : passiveIcon(selected))
            .setName(t("gui.section.passive").copy().withStyle(ChatFormatting.GREEN))
            .addLoreLine(t("gui.detail.passive_for", skillName(skillType)).copy().withStyle(ChatFormatting.GRAY))
            .addLoreLine((selected == null
                ? t("gui.passive.no_equipped")
                : t("gui.passive.equipped", selected.displayName())).copy().withStyle(selected == null ? ChatFormatting.DARK_GRAY : ChatFormatting.GOLD))
            .addLoreLine(Component.empty());
        if (selected == null) {
            for (Component line : passiveDescription(skillType, level)) {
                builder.addLoreLine(line);
            }
        } else {
            for (Component line : passiveDescription(selected, level)) {
                builder.addLoreLine(line);
            }
        }
        return builder;
    }

    private static GuiElementBuilder buildPassiveAbilityItem(ServerPlayer player, PassiveType passive, int level) {
        boolean selected = SkillManager.getInstance().getSelectedPassive(player, passive.skillType()) == passive;
        ChatFormatting nameColor = selected ? ChatFormatting.GOLD : passive.isUnlocked(level) ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY;
        GuiElementBuilder builder = new GuiElementBuilder(passive.isUnlocked(level) ? passiveIcon(passive) : Items.BARRIER)
            .setName(Component.literal((selected ? "[Equipped] " : "") + passive.displayName()).withStyle(nameColor))
            .addLoreLine(t("gui.detail.passive_for", skillName(passive.skillType())).copy().withStyle(ChatFormatting.GRAY))
            .addLoreLine(Component.empty());
        for (Component line : passiveDescription(passive, level)) {
            builder.addLoreLine(line);
        }
        return builder;
    }

    private static GuiElementBuilder buildLockedPassiveItem(SkillType skillType, List<PassiveType> passives) {
        GuiElementBuilder builder = new GuiElementBuilder(Items.BARRIER)
            .setName(t("gui.section.passive").copy().withStyle(ChatFormatting.GREEN))
            .addLoreLine(t("gui.detail.passive_for", skillName(skillType)).copy().withStyle(ChatFormatting.GRAY))
            .addLoreLine(Component.empty());

        PassiveType next = passives.getFirst();
        for (PassiveType passive : passives) {
            if (passive.unlockLevel() < next.unlockLevel()) {
                next = passive;
            }
        }
        builder.addLoreLine(t("gui.passive.locked_until", next.displayName(), next.unlockLevel()).copy().withStyle(ChatFormatting.RED));
        builder.addLoreLine(t("gui.ability.next.passive", next.unlockLevel(), passiveValue(next, next.unlockLevel())).copy().withStyle(ChatFormatting.AQUA));
        return builder;
    }

    private static GuiElementBuilder buildActiveItem(ServerPlayer player, SkillType skillType, int level, ActiveAbilityTracker tracker) {
        AbilityType selected = SkillManager.getInstance().getSelectedAbility(player, skillType);
        GuiElementBuilder builder = new GuiElementBuilder(selected == null ? Items.BARRIER : activeIcon(selected))
            .setName(t("gui.section.active").copy().withStyle(ChatFormatting.RED))
            .addLoreLine(t("gui.detail.active_for", skillName(skillType)).copy().withStyle(ChatFormatting.GRAY))
            .addLoreLine((selected == null
                ? t("gui.active.no_selection")
                : t("gui.active.equipped", selected.displayName())).copy().withStyle(selected == null ? ChatFormatting.DARK_GRAY : ChatFormatting.GOLD))
            .addLoreLine(Component.empty());
        for (Component line : activeDescription(player, skillType, level, tracker)) {
            builder.addLoreLine(line);
        }
        return builder;
    }

    private static GuiElementBuilder buildLockedActiveItem(SkillType skillType, List<AbilityType> abilities, int level) {
        GuiElementBuilder builder = new GuiElementBuilder(Items.BARRIER)
            .setName(t("gui.section.active").copy().withStyle(ChatFormatting.RED))
            .addLoreLine(t("gui.detail.active_for", skillName(skillType)).copy().withStyle(ChatFormatting.GRAY))
            .addLoreLine(Component.empty());

        if (abilities.isEmpty()) {
            builder.addLoreLine(t("gui.active.none").copy().withStyle(ChatFormatting.DARK_GRAY));
            return builder;
        }

        AbilityType next = abilities.getFirst();
        for (AbilityType ability : abilities) {
            if (ability.unlockLevel() < next.unlockLevel()) {
                next = ability;
            }
        }
        builder.addLoreLine(t("gui.active.locked_until", next.displayName(), next.unlockLevel()).copy().withStyle(ChatFormatting.RED));
        builder.addLoreLine(t("gui.ability.next.active", next.unlockLevel(), activeValue(next, next.unlockLevel())).copy().withStyle(ChatFormatting.AQUA));
        return builder;
    }

    private static GuiElementBuilder buildActiveAbilityItem(ServerPlayer player, AbilityType ability, int level, ActiveAbilityTracker tracker) {
        boolean selected = SkillManager.getInstance().getSelectedAbility(player, ability.skillType()) == ability;
        GuiElementBuilder builder = new GuiElementBuilder(activeIcon(ability))
            .setName(Component.literal((selected ? "[Equipped] " : "") + ability.displayName()).withStyle(selected ? ChatFormatting.GOLD : ChatFormatting.RED))
            .addLoreLine(t("gui.detail.active_for", skillName(ability.skillType())).copy().withStyle(ChatFormatting.GRAY))
            .addLoreLine(Component.empty());
        for (Component line : activeDescription(player, ability, level, tracker)) {
            builder.addLoreLine(line);
        }
        return builder;
    }

    private static Item passiveIcon(SkillType skillType) {
        return switch (skillType) {
            case MINING -> Items.RAW_IRON;
            case WOODCUTTING -> Items.OAK_LOG;
            case EXCAVATION -> Items.BRUSH;
            case ACROBATICS -> Items.RABBIT_FOOT;
            case FISHING -> Items.CHEST;
            case SWORDS -> Items.REDSTONE;
            case AXES -> Items.IRON_INGOT;
            case UNARMED -> Items.SLIME_BALL;
            case ARCHERY -> Items.TIPPED_ARROW;
            case HERBALISM -> Items.WHEAT_SEEDS;
            case ALCHEMY -> Items.GLOWSTONE_DUST;
            case REPAIR -> Items.IRON_INGOT;
            case SMELTING -> Items.BLAST_FURNACE;
            case TRAINING -> Items.EXPERIENCE_BOTTLE;
            case CAPTURE -> Items.ENDER_EYE;
            case BREEDING -> Items.CAKE;
        };
    }

    private static Item passiveIcon(PassiveType passive) {
        return switch (passive) {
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
        };
    }

    private static Item activeIcon(SkillType skillType) {
        return switch (skillType) {
            case MINING -> Items.GOLDEN_PICKAXE;
            case WOODCUTTING -> Items.GOLDEN_AXE;
            case EXCAVATION -> Items.GOLDEN_SHOVEL;
            case SWORDS -> Items.GOLDEN_SWORD;
            case AXES -> Items.GOLDEN_AXE;
            case UNARMED -> Items.GOLDEN_CARROT;
            case HERBALISM -> Items.GOLDEN_HOE;
            case TRAINING -> Items.EXPERIENCE_BOTTLE;
            default -> Items.BARRIER;
        };
    }

    private static Item activeIcon(AbilityType ability) {
        return switch (ability) {
            case GROWTH_PULSE -> Items.BONE_MEAL;
            case GREEN_TERRA -> Items.GOLDEN_HOE;
            case COACHS_FOCUS -> Items.EXPERIENCE_BOTTLE;
            case INTENSIVE_TRAINING -> Items.ENCHANTED_BOOK;
            case BLACK_FLASH -> Items.BLACK_DYE;
            case IRON_GUARD -> Items.SHIELD;
            default -> activeIcon(ability.skillType());
        };
    }

    private static Component skillOverview(SkillType skillType) {
        return t("gui.overview." + skillType.name().toLowerCase()).copy().withStyle(ChatFormatting.DARK_GRAY);
    }

    private static Component activeOverview(SkillType skillType) {
        return switch (skillType) {
            case MINING, WOODCUTTING, EXCAVATION, SWORDS, AXES, UNARMED, HERBALISM ->
                t("gui.active.overview." + skillType.name().toLowerCase()).copy().withStyle(ChatFormatting.DARK_GRAY);
            default -> t("gui.active.none").copy().withStyle(ChatFormatting.DARK_GRAY);
        };
    }

    private static Component activeOverview(AbilityType ability) {
        return switch (ability) {
            case GROWTH_PULSE, GREEN_TERRA, COACHS_FOCUS, INTENSIVE_TRAINING, BLACK_FLASH, IRON_GUARD ->
                t("gui.active.ability." + ability.name().toLowerCase() + ".desc").copy().withStyle(ChatFormatting.DARK_GRAY);
            default -> activeOverview(ability.skillType());
        };
    }

    private static Component t(String key, Object... args) {
        String normalized = key.startsWith("gui.") ? key.substring(4) : key;
        return Component.translatable("gui.cobblemonmmoskills." + normalized, args);
    }

    private static String formatPercent(double value) {
        return String.format("%.1f%%", value);
    }

    private static double mcmmoDoubleDropChance(int level) {
        return Math.min(100.0, level * 0.1);
    }
}
