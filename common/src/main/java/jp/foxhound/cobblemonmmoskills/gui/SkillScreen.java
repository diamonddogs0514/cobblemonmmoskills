package jp.foxhound.cobblemonmmoskills.gui;

import com.cobblemon.mod.common.CobblemonSounds;
import java.util.ArrayList;
import java.util.List;
import jp.foxhound.cobblemonmmoskills.skill.AbilityType;
import jp.foxhound.cobblemonmmoskills.skill.Leaderboard;
import jp.foxhound.cobblemonmmoskills.skill.Messages;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.PerkCatalog;
import jp.foxhound.cobblemonmmoskills.skill.PlayerSkillProfile;
import jp.foxhound.cobblemonmmoskills.skill.PrestigeText;
import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import jp.foxhound.cobblemonmmoskills.skill.SkillProgress;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

/**
 * The skill screen: skill info, what is equipped, every passive and active with a status band under it, and the
 * activate, prestige and lottery buttons, all on one chest screen shared by Fabric and NeoForge.
 *
 * <pre>
 *  row 0  [skill] [P label] [P1] [P2] .  [A label] [A] [activate] [prestige]
 *  row 1  passives
 *  row 2  status band   green = equipped, white = click to equip, red = locked, yellow = being swapped in
 *  row 3  actives
 *  row 4  status band
 *  row 5  [back] . [leaderboard] . [lottery] . [help]
 * </pre>
 *
 * With every passive slot taken, clicking another passive starts a swap: the equipped ones light up and the next
 * click on one of them swaps it out; clicking anywhere else cancels.
 */
public final class SkillScreen {
    private static final int SKILL_SLOT = 0;
    private static final int[] PASSIVE_SLOTS = {2, 3};
    private static final int ACTIVE_SLOT = 6;
    private static final int ACTIVATE_SLOT = 7;
    private static final int PRESTIGE_SLOT = 8;
    private static final int PASSIVE_ROW = 1;
    private static final int ACTIVE_ROW = 3;
    private static final int BACK_SLOT = 45;
    private static final int LEADERBOARD_SLOT = 47;
    private static final int LOTTERY_SLOT = 49;
    private static final int HELP_SLOT = 53;

    private SkillScreen() {
    }

    public static void open(ServerPlayer player, SkillType skillType) {
        open(player, skillType, null);
    }

    /** {@code swapping}: a passive waiting for the player to pick which equipped passive it replaces. */
    private static void open(ServerPlayer player, SkillType skillType, PassiveType swapping) {
        SkillManager manager = SkillManager.getInstance();
        PlayerSkillProfile profile = manager.getProfile(player);
        Runnable reopen = () -> open(player, skillType);
        Component title = swapping == null
            ? t("title.detail", Messages.skill(skillType))
            : t("skill.swap_title", swapping.displayName());
        ActionMenu menu = new ActionMenu(title).fill(Items.GRAY_STAINED_GLASS_PANE);

        // Clicking anything that is not a swap target cancels a swap.
        Runnable cancelSwap = swapping == null ? null : () -> {
            player.playNotifySound(SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5F, 0.8F);
            reopen.run();
        };

        // ---- Top row ----
        menu.set(SKILL_SLOT, skillIcon(player, profile, skillType), cancelSwap);

        List<PassiveType> equipped = manager.getSelectedPassives(player, skillType);
        int slotCount = manager.passiveSlots(player, skillType);
        menu.set(1, ActionMenu.item(Items.LIME_STAINED_GLASS_PANE,
            t("skill.equipped_passives", equipped.size(), slotCount).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
            List.of(t(slotCount > 1 ? "skill.slots_multi" : "skill.slots_single", PlayerSkillProfile.SECOND_PASSIVE_SLOT_PRESTIGE).withStyle(ChatFormatting.GRAY))),
            cancelSwap);
        for (int n = 0; n < PASSIVE_SLOTS.length; n++) {
            int slot = PASSIVE_SLOTS[n];
            if (n >= slotCount) {
                menu.set(slot, ActionMenu.item(Items.BARRIER, t("loadout.locked_slot").withStyle(ChatFormatting.DARK_GRAY),
                    List.of(t("passive.slots_desc_single", PlayerSkillProfile.SECOND_PASSIVE_SLOT_PRESTIGE).withStyle(ChatFormatting.GRAY))), cancelSwap);
            } else if (n < equipped.size()) {
                PassiveType current = equipped.get(n);
                PerkView view = PerkView.of(player, current);
                if (swapping != null) {
                    ItemStack target = withLines(view.stack(false),
                        t("skill.swap_here", swapping.displayName()).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
                    menu.set(slot, ActionMenu.glow(target), () -> {
                        manager.unequipPassive(player, current);
                        manager.selectPassiveAbility(player, swapping);
                        player.playNotifySound(SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.PLAYERS, 0.8F, 1.2F);
                        reopen.run();
                    });
                } else {
                    menu.set(slot, withLines(view.stack(false),
                            t("passive.click_unequip").withStyle(ChatFormatting.YELLOW),
                            t("skill.right_click_roadmap").withStyle(ChatFormatting.DARK_GRAY)),
                        () -> {
                            manager.unequipPassive(player, current);
                            reopen.run();
                        },
                        () -> SkillGuiBridge.openPassiveRoadmap(player, current));
                }
            } else {
                menu.set(slot, ActionMenu.item(Items.LIGHT_GRAY_STAINED_GLASS_PANE, t("loadout.empty_slot").withStyle(ChatFormatting.GRAY),
                    List.of(t("loadout.empty_passive_desc").withStyle(ChatFormatting.DARK_GRAY))), cancelSwap);
            }
        }

        menu.set(5, ActionMenu.item(Items.ORANGE_STAINED_GLASS_PANE,
            t("skill.equipped_active").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), List.of()), cancelSwap);
        AbilityType ability = manager.getSelectedAbility(player, skillType);
        if (ability != null) {
            menu.set(ACTIVE_SLOT, withLines(PerkView.of(player, ability).stack(false),
                    t("active.click_unequip").withStyle(ChatFormatting.YELLOW),
                    t("skill.right_click_roadmap").withStyle(ChatFormatting.DARK_GRAY)),
                swapping != null ? cancelSwap : () -> {
                    manager.clearActiveAbility(player, skillType);
                    reopen.run();
                },
                swapping != null ? null : () -> SkillGuiBridge.openActiveRoadmap(player, ability));
        } else {
            menu.set(ACTIVE_SLOT, ActionMenu.item(Items.LIGHT_GRAY_STAINED_GLASS_PANE, t("loadout.empty_slot").withStyle(ChatFormatting.GRAY),
                List.of(t("loadout.empty_active_desc").withStyle(ChatFormatting.DARK_GRAY))), cancelSwap);
        }
        menu.set(ACTIVATE_SLOT, activateButton(player, skillType, ability), swapping != null ? cancelSwap : ability == null ? null : () -> {
            player.closeContainer();
            manager.activateSelectedAbility(player, skillType);
        });
        Component blocker = PrestigeText.blocker(profile, skillType);
        menu.set(PRESTIGE_SLOT, prestigeButton(profile, skillType, blocker),
            swapping != null ? cancelSwap : blocker != null ? null : () -> openPrestigeConfirm(player, skillType));

        // ---- Passives and actives with their status band ----
        List<PerkView> passives = PerkView.passives(player, skillType);
        int[] passiveSlots = rowSlots(PASSIVE_ROW, passives.size());
        for (int i = 0; i < passiveSlots.length; i++) {
            PerkView view = passives.get(i);
            boolean beingSwapped = view.perk() == swapping;
            Runnable click = swapping != null ? cancelSwap : passiveClick(player, skillType, view, equipped, slotCount, reopen);
            Runnable roadmap = swapping != null ? null : () -> SkillGuiBridge.openPassiveRoadmap(player, (PassiveType) view.perk());
            ItemStack stack = withLines(view.stack(false), hint(view, equipped.size() >= slotCount && slotCount > 1),
                t("skill.right_click_roadmap").withStyle(ChatFormatting.DARK_GRAY));
            menu.set(passiveSlots[i], beingSwapped ? ActionMenu.glow(stack) : stack, click, roadmap);
            menu.set(passiveSlots[i] + 9, beingSwapped ? swapPane() : statusPane(view, profile.getTickets(skillType)), click);
        }

        List<PerkView> actives = PerkView.actives(player, skillType);
        int[] activeSlots = rowSlots(ACTIVE_ROW, actives.size());
        for (int i = 0; i < activeSlots.length; i++) {
            PerkView view = actives.get(i);
            Runnable click = swapping != null ? cancelSwap : activeClick(player, skillType, view, reopen);
            Runnable roadmap = swapping != null ? null : () -> SkillGuiBridge.openActiveRoadmap(player, (AbilityType) view.perk());
            ItemStack stack = withLines(view.stack(false), hint(view, false),
                t("skill.right_click_roadmap").withStyle(ChatFormatting.DARK_GRAY));
            menu.set(activeSlots[i], stack, click, roadmap);
            menu.set(activeSlots[i] + 9, statusPane(view, profile.getTickets(skillType)), click);
        }
        if (actives.isEmpty()) {
            menu.set(ACTIVE_ROW * 9 + 4, ActionMenu.item(Items.BARRIER, t("active.none").withStyle(ChatFormatting.RED), List.of()), cancelSwap);
        }

        // ---- Bottom row ----
        menu.set(BACK_SLOT, ActionMenu.item(Items.ARROW, t("common.back").withStyle(ChatFormatting.YELLOW), List.of()),
            swapping != null ? cancelSwap : () -> {
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), CobblemonSounds.POKEDEX_CLOSE, SoundSource.PLAYERS, 0.7F, 1.0F);
                if (!SkillGuiBridge.openMain(player)) {
                    player.closeContainer();
                }
            });
        menu.set(LEADERBOARD_SLOT, ActionMenu.item(Items.PAPER, t("main.leaderboard").withStyle(ChatFormatting.AQUA),
                List.of(t("detail.leaderboard_desc", Messages.skill(skillType)).withStyle(ChatFormatting.GRAY))),
            swapping != null ? cancelSwap : () -> SkillGuiBridge.openLeaderboard(player, Leaderboard.tabForSkill(skillType)));
        int tickets = profile.getTickets(skillType);
        ItemStack lottery = ActionMenu.item(Items.PAPER, t("lottery.ticket_count", tickets).withStyle(tickets > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY, ChatFormatting.BOLD),
            List.of(t("lottery.ticket_desc").withStyle(ChatFormatting.GRAY), Component.empty(), t("lottery.click").withStyle(ChatFormatting.GREEN)));
        menu.set(LOTTERY_SLOT, tickets > 0 ? ActionMenu.glow(lottery) : lottery,
            swapping != null ? cancelSwap : () -> LotteryScreen.open(player, skillType, reopen));
        menu.set(HELP_SLOT, ActionMenu.item(Items.BOOK, t("skill.help").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), List.of(
            t("skill.help.band").withStyle(ChatFormatting.GRAY),
            t("skill.help.equip").withStyle(ChatFormatting.GRAY),
            t("skill.help.swap").withStyle(ChatFormatting.GRAY),
            t("skill.help.locked").withStyle(ChatFormatting.GRAY),
            t("skill.help.roadmap").withStyle(ChatFormatting.GRAY))), cancelSwap);

        if (swapping == null) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), CobblemonSounds.GUI_CLICK, SoundSource.PLAYERS, 0.7F, 1.0F);
        }
        menu.open(player);
    }

    private static Runnable passiveClick(ServerPlayer player, SkillType skillType, PerkView view, List<PassiveType> equipped,
                                         int slotCount, Runnable reopen) {
        SkillManager manager = SkillManager.getInstance();
        PassiveType passive = (PassiveType) view.perk();
        if (!view.unlocked()) {
            return () -> LotteryScreen.open(player, skillType, reopen);
        }
        if (view.equipped()) {
            return () -> {
                manager.unequipPassive(player, passive);
                reopen.run();
            };
        }
        if (equipped.size() < slotCount) {
            return () -> {
                manager.selectPassiveAbility(player, passive);
                player.playNotifySound(SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.PLAYERS, 0.8F, 1.2F);
                reopen.run();
            };
        }
        if (slotCount == 1) {
            // One slot: replacing it is the only thing a click can mean.
            return () -> {
                for (PassiveType old : equipped) {
                    manager.unequipPassive(player, old);
                }
                manager.selectPassiveAbility(player, passive);
                player.playNotifySound(SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.PLAYERS, 0.8F, 1.2F);
                reopen.run();
            };
        }
        return () -> {
            player.playNotifySound(SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.6F, 1.4F);
            open(player, skillType, passive);
        };
    }

    private static Runnable activeClick(ServerPlayer player, SkillType skillType, PerkView view, Runnable reopen) {
        if (!view.unlocked()) {
            return () -> LotteryScreen.open(player, skillType, reopen);
        }
        return () -> {
            PerkView.toggle(player, view.perk());
            if (!view.equipped()) {
                player.playNotifySound(SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.PLAYERS, 0.8F, 1.2F);
            }
            reopen.run();
        };
    }

    /** What a left click does, shown under the perk. */
    private static Component hint(PerkView view, boolean slotsFull) {
        if (!view.unlocked()) {
            return t("skill.click_lottery").withStyle(ChatFormatting.LIGHT_PURPLE);
        }
        if (view.equipped()) {
            return t(view.passive() ? "passive.click_unequip" : "active.click_unequip").withStyle(ChatFormatting.YELLOW);
        }
        if (view.passive() && slotsFull) {
            return t("skill.click_swap").withStyle(ChatFormatting.GREEN);
        }
        return t(view.passive() ? "passive.click_equip" : "active.click_select").withStyle(ChatFormatting.GREEN);
    }

    private static ItemStack statusPane(PerkView view, int tickets) {
        if (!view.unlocked()) {
            return ActionMenu.item(Items.RED_STAINED_GLASS_PANE, t("skill.status.locked").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                List.of(t("skill.click_lottery").withStyle(ChatFormatting.LIGHT_PURPLE), t("lottery.tickets", tickets).withStyle(ChatFormatting.GRAY)));
        }
        if (view.equipped()) {
            return ActionMenu.item(Items.LIME_STAINED_GLASS_PANE, t("skill.status.equipped").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                List.of(view.clickHint()));
        }
        return ActionMenu.item(Items.WHITE_STAINED_GLASS_PANE, t("skill.status.available").withStyle(ChatFormatting.WHITE),
            List.of(view.clickHint()));
    }

    private static ItemStack swapPane() {
        return ActionMenu.glow(ActionMenu.item(Items.YELLOW_STAINED_GLASS_PANE, t("skill.swapping").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD),
            List.of(t("skill.swapping_desc").withStyle(ChatFormatting.GRAY))));
    }

    private static ItemStack skillIcon(ServerPlayer player, PlayerSkillProfile profile, SkillType skillType) {
        SkillProgress progress = profile.getProgress(skillType);
        int stars = profile.getPrestige(skillType);
        int next = SkillProgress.xpRequiredForNextLevel(progress.level());
        List<Component> lore = new ArrayList<>();
        lore.add(t("common.level", progress.level()).withStyle(ChatFormatting.YELLOW));
        lore.add(Component.literal(next <= 0 ? "XP MAX" : String.format("XP %.0f/%d", progress.xpIntoLevel(), next)).withStyle(ChatFormatting.GRAY));
        lore.add(PrestigeText.starLine(stars));
        lore.add(Component.empty());
        lore.add(t("detail.overview").withStyle(ChatFormatting.AQUA));
        lore.add(t("overview." + skillType.name().toLowerCase()).withStyle(ChatFormatting.DARK_GRAY));
        ItemStack stack = ActionMenu.item(PerkCatalog.skillIcon(skillType),
            PrestigeText.withBadge(Messages.skill(skillType).copy().withStyle(ChatFormatting.GOLD), stars), lore);
        return PrestigeText.glows(stars) ? ActionMenu.glow(stack) : stack;
    }

    private static ItemStack activateButton(ServerPlayer player, SkillType skillType, AbilityType ability) {
        if (ability == null) {
            return ActionMenu.item(Items.GRAY_DYE, t("activate.button").withStyle(ChatFormatting.GRAY),
                List.of(t("active.no_selection").withStyle(ChatFormatting.DARK_GRAY)));
        }
        List<Component> lore = new ArrayList<>();
        lore.add(Component.literal(ability.displayName()).withStyle(ChatFormatting.YELLOW));
        lore.add(t("activate.desc").withStyle(ChatFormatting.GRAY));
        long cooldown = SkillManager.getInstance().getActiveAbilities().remainingCooldownSeconds(player, ability);
        if (cooldown > 0) {
            lore.add(t("active.status.cooldown", cooldown).withStyle(ChatFormatting.DARK_GRAY));
        }
        return ActionMenu.item(Items.BLAZE_POWDER, t("activate.button").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), lore);
    }

    private static ItemStack prestigeButton(PlayerSkillProfile profile, SkillType skillType, Component blocker) {
        if (blocker != null) {
            return ActionMenu.item(Items.FIREWORK_STAR, t("prestige.button").withStyle(ChatFormatting.GRAY),
                List.of(PrestigeText.starLine(profile.getPrestige(skillType)), blocker.copy().withStyle(ChatFormatting.DARK_GRAY)));
        }
        List<Component> lore = new ArrayList<>(PrestigeText.details(profile, skillType));
        lore.add(Component.empty());
        lore.add(t("prestige.click").withStyle(ChatFormatting.GREEN));
        return ActionMenu.glow(ActionMenu.item(Items.NETHER_STAR,
            PrestigeText.header(profile, skillType).copy().withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), lore));
    }

    public static void openPrestigeConfirm(ServerPlayer player, SkillType skillType) {
        PlayerSkillProfile profile = SkillManager.getInstance().getProfile(player);
        if (PrestigeText.blocker(profile, skillType) != null) {
            open(player, skillType);
            return;
        }
        ActionMenu menu = new ActionMenu(t("title.prestige", Messages.skill(skillType))).fill(Items.GRAY_STAINED_GLASS_PANE);
        menu.set(13, ActionMenu.glow(ActionMenu.item(Items.NETHER_STAR,
            PrestigeText.header(profile, skillType).copy().withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD),
            PrestigeText.details(profile, skillType))));
        menu.set(29, ActionMenu.item(Items.LIME_CONCRETE, t("prestige.confirm").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
            List.of(t("prestige.confirm_desc").withStyle(ChatFormatting.GRAY))), () -> {
                // Close first so the title and fireworks are in view.
                player.closeContainer();
                SkillManager.getInstance().prestige(player, skillType);
            });
        menu.set(33, ActionMenu.item(Items.RED_CONCRETE, t("prestige.cancel").withStyle(ChatFormatting.RED), List.of()),
            () -> open(player, skillType));
        menu.set(BACK_SLOT, ActionMenu.item(Items.ARROW, t("common.back").withStyle(ChatFormatting.YELLOW), List.of()),
            () -> open(player, skillType));
        menu.open(player);
    }

    /** Slots for {@code count} items in one row, spaced out when there are few. */
    public static int[] rowSlots(int row, int count) {
        int shown = Math.min(9, count);
        int[] slots = new int[shown];
        if (shown <= 4) {
            int start = (9 - (shown * 2 - 1)) / 2;
            for (int i = 0; i < shown; i++) {
                slots[i] = row * 9 + start + i * 2;
            }
        } else {
            int start = (9 - shown) / 2;
            for (int i = 0; i < shown; i++) {
                slots[i] = row * 9 + start + i;
            }
        }
        return slots;
    }

    private static ItemStack withLines(ItemStack stack, Component... lines) {
        var lore = stack.get(net.minecraft.core.component.DataComponents.LORE);
        List<Component> all = new ArrayList<>(lore == null ? List.of() : lore.lines());
        all.add(Component.empty());
        all.addAll(List.of(lines));
        stack.set(net.minecraft.core.component.DataComponents.LORE, new ItemLore(all));
        return stack;
    }

    private static MutableComponent t(String key, Object... args) {
        return Component.translatable("gui.cobblemonmmoskills." + key, args);
    }
}
