package jp.foxhound.cobblemonmmoskills.gui;

import java.util.ArrayList;
import java.util.List;
import jp.foxhound.cobblemonmmoskills.skill.Messages;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.PerkCatalog;
import jp.foxhound.cobblemonmmoskills.skill.PlayerSkillProfile;
import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import jp.foxhound.cobblemonmmoskills.skill.SkillPerk;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

/**
 * The prestige lottery: spends one ticket of a skill to unlock one of its locked passives or abilities. The perk is
 * drawn and saved the moment the button is clicked; the spinning reel only reveals it. Built on a plain chest menu so
 * that Fabric and NeoForge share it.
 *
 * <pre>
 *  row 0   . . . . [ticket] . . . .
 *  row 1   # # # # [ v ] # # # #
 *  row 2   # [reel x7, middle wins] #
 *  row 3   # # # # [ ^ ] # # # #
 *  row 4   . . > > [START] < < . .
 *  row 5   [back] . . . [prizes] . . . .
 * </pre>
 */
public final class LotteryScreen {
    private static final int SIZE = 54;
    private static final int[] REEL = {19, 20, 21, 22, 23, 24, 25};
    private static final int[] FRAME = {9, 10, 11, 12, 14, 15, 16, 17, 18, 26, 27, 28, 29, 30, 32, 33, 34, 35};
    private static final int CENTER_INDEX = 3;
    private static final int POINTER_TOP = 13;
    private static final int POINTER_BOTTOM = 31;
    private static final int TICKET_SLOT = 4;
    private static final int START_SLOT = 40;
    /** Panes beside the start button that also start the draw. */
    private static final int[] START_SIDES = {38, 39, 41, 42};
    private static final int PRIZES_SLOT = 49;
    private static final int BACK_SLOT = 45;
    private static final int STEPS = 30;

    private LotteryScreen() {
    }

    /** Opens the lottery for the skill. {@code back} runs when the player clicks the back button. */
    public static void open(ServerPlayer player, SkillType skillType, Runnable back) {
        SimpleContainer container = new SimpleContainer(SIZE);
        player.openMenu(new SimpleMenuProvider(
            (containerId, inventory, ignored) -> new LotteryMenu(containerId, inventory, container, player, skillType, back),
            t("title.lottery", Messages.skill(skillType))
        ));
    }

    private static final class LotteryMenu extends ChestMenu {
        private final SimpleContainer container;
        private final ServerPlayer player;
        private final SkillType skillType;
        private final Runnable back;
        private List<SkillPerk> reel = List.of();
        private SkillPerk winner;
        private int step = -1;
        private int wait;
        private boolean announced;

        private LotteryMenu(int containerId, Inventory inventory, SimpleContainer container, ServerPlayer player,
                            SkillType skillType, Runnable back) {
            super(MenuType.GENERIC_9x6, containerId, inventory, container, 6);
            this.container = container;
            this.player = player;
            this.skillType = skillType;
            this.back = back;
            drawIdle();
        }

        private boolean spinning() {
            return step >= 0 && step < STEPS;
        }

        private PlayerSkillProfile profile() {
            return SkillManager.getInstance().getProfile(player);
        }

        private boolean canDraw() {
            PlayerSkillProfile profile = profile();
            return profile.getTickets(skillType) > 0 && !profile.lockedPerks(skillType).isEmpty();
        }

        private void drawIdle() {
            for (int i = 0; i < SIZE; i++) {
                container.setItem(i, pane(Items.BLACK_STAINED_GLASS_PANE));
            }
            fillFrame(Items.PURPLE_STAINED_GLASS_PANE);
            container.setItem(POINTER_TOP, pointer("lottery.pointer_down"));
            container.setItem(POINTER_BOTTOM, pointer("lottery.pointer_up"));
            boolean ready = canDraw();
            for (int slot : REEL) {
                container.setItem(slot, ready
                    ? lore(named(Items.ENDER_EYE, t("lottery.mystery").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)),
                        t("lottery.mystery_desc").withStyle(ChatFormatting.GRAY))
                    : pane(Items.GRAY_STAINED_GLASS_PANE));
            }
            container.setItem(BACK_SLOT, named(Items.ARROW, t("common.back").withStyle(ChatFormatting.YELLOW)));
            refreshButtons(false);
        }

        /** The ticket, the start button and the prize list, after any change to tickets or unlocks. */
        private void refreshButtons(boolean again) {
            PlayerSkillProfile profile = profile();
            List<SkillPerk> pool = profile.lockedPerks(skillType);
            int tickets = profile.getTickets(skillType);
            boolean ready = tickets > 0 && !pool.isEmpty();

            ItemStack ticket = lore(named(Items.PAPER, t("lottery.ticket_count", tickets).withStyle(tickets > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY, ChatFormatting.BOLD)),
                t("lottery.ticket_desc").withStyle(ChatFormatting.GRAY));
            ticket.setCount(Math.max(1, Math.min(64, tickets)));
            if (tickets > 0) {
                ticket.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            }
            container.setItem(TICKET_SLOT, ticket);

            ItemStack start;
            if (ready) {
                start = lore(named(Items.NETHER_STAR, t(again ? "lottery.start_again" : "lottery.start").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)),
                    t("lottery.start_desc", tickets).withStyle(ChatFormatting.GRAY));
                start.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            } else if (pool.isEmpty()) {
                start = lore(named(Items.GRAY_DYE, t("lottery.pool_empty").withStyle(ChatFormatting.GRAY)),
                    t("lottery.pool_empty_desc").withStyle(ChatFormatting.DARK_GRAY));
            } else {
                start = lore(named(Items.GRAY_DYE, t("lottery.no_ticket").withStyle(ChatFormatting.GRAY)),
                    t("lottery.no_ticket_desc").withStyle(ChatFormatting.DARK_GRAY));
            }
            container.setItem(START_SLOT, start);
            for (int i = 0; i < START_SIDES.length; i++) {
                container.setItem(START_SIDES[i], ready
                    ? lore(named(Items.LIME_STAINED_GLASS_PANE, t(i < 2 ? "lottery.start_right" : "lottery.start_left").withStyle(ChatFormatting.GREEN)),
                        t("lottery.start_desc", tickets).withStyle(ChatFormatting.GRAY))
                    : pane(Items.BLACK_STAINED_GLASS_PANE));
            }

            List<Component> prizeLore = new ArrayList<>();
            if (pool.isEmpty()) {
                prizeLore.add(t("lottery.pool_empty").withStyle(ChatFormatting.GREEN));
            } else {
                for (SkillPerk perk : pool) {
                    prizeLore.add(kindTag(perk).append(Component.literal(" " + perk.displayName()).withStyle(ChatFormatting.WHITE)));
                }
            }
            ItemStack prizes = named(Items.BOOK, t("lottery.prizes", pool.size()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            prizes.set(DataComponents.LORE, new ItemLore(prizeLore));
            container.setItem(PRIZES_SLOT, prizes);
        }

        private void startDraw() {
            List<SkillPerk> pool = profile().lockedPerks(skillType);
            SkillPerk drawn = SkillManager.getInstance().drawLottery(player, skillType);
            if (drawn == null || pool.isEmpty()) {
                drawIdle();
                return;
            }
            winner = drawn;
            announced = false;
            List<SkillPerk> sequence = new ArrayList<>();
            for (int i = 0; i < STEPS + REEL.length; i++) {
                sequence.add(pool.get(player.getRandom().nextInt(pool.size())));
            }
            sequence.set(STEPS + CENTER_INDEX, drawn);
            reel = sequence;
            step = 0;
            wait = 0;
            fillFrame(Items.PURPLE_STAINED_GLASS_PANE);
            container.setItem(POINTER_TOP, pointer("lottery.pointer_down"));
            container.setItem(POINTER_BOTTOM, pointer("lottery.pointer_up"));
            container.setItem(START_SLOT, lore(named(Items.CLOCK, t("lottery.spinning").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)),
                t("lottery.spinning_desc").withStyle(ChatFormatting.GRAY)));
            for (int slot : START_SIDES) {
                container.setItem(slot, pane(Items.BLACK_STAINED_GLASS_PANE));
            }
            showReel(0);
            player.playNotifySound(SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.PLAYERS, 1.0F, 1.0F);
        }

        private void showReel(int offset) {
            for (int i = 0; i < REEL.length; i++) {
                container.setItem(REEL[i], perkItem(reel.get(offset + i)));
            }
        }

        private void tickSpin() {
            if (!spinning()) {
                return;
            }
            if (wait > 0) {
                wait--;
                return;
            }
            step++;
            showReel(step);
            float progress = (float) step / STEPS;
            player.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.8F, 0.9F + progress * 0.9F);
            // Fast at first, then slowing down towards the end.
            wait = Math.round(progress * progress * 9.0F);
            if (step >= STEPS) {
                finish();
            } else if (step % 2 == 0) {
                fillFrame(step % 4 == 0 ? Items.MAGENTA_STAINED_GLASS_PANE : Items.PURPLE_STAINED_GLASS_PANE);
            }
        }

        private void finish() {
            fillFrame(Items.YELLOW_STAINED_GLASS_PANE);
            for (int i = 0; i < REEL.length; i++) {
                if (i != CENTER_INDEX) {
                    container.setItem(REEL[i], pane(Items.GRAY_STAINED_GLASS_PANE));
                }
            }
            ItemStack prize = named(PerkCatalog.icon(winner), t("lottery.won_name", winner.displayName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            prize.set(DataComponents.LORE, new ItemLore(List.of(
                kindTag(winner),
                PerkCatalog.description(winner).copy().withStyle(ChatFormatting.WHITE),
                Component.empty(),
                t("lottery.won_desc").withStyle(ChatFormatting.GREEN)
            )));
            prize.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            prize.set(DataComponents.HIDE_ADDITIONAL_TOOLTIP, Unit.INSTANCE);
            container.setItem(REEL[CENTER_INDEX], prize);
            container.setItem(POINTER_TOP, pointer("lottery.pointer_won"));
            container.setItem(POINTER_BOTTOM, pointer("lottery.pointer_won"));
            refreshButtons(true);
            announce();
        }

        private void announce() {
            if (!announced && winner != null) {
                announced = true;
                SkillManager.getInstance().announceLotteryWin(player, winner);
            }
        }

        private ItemStack perkItem(SkillPerk perk) {
            boolean passive = perk instanceof PassiveType;
            ItemStack stack = named(PerkCatalog.icon(perk),
                Component.literal(perk.displayName()).withStyle(passive ? ChatFormatting.GREEN : ChatFormatting.RED, ChatFormatting.BOLD));
            stack.set(DataComponents.LORE, new ItemLore(List.of(
                kindTag(perk),
                PerkCatalog.description(perk).copy().withStyle(ChatFormatting.WHITE)
            )));
            stack.set(DataComponents.HIDE_ADDITIONAL_TOOLTIP, Unit.INSTANCE);
            return stack;
        }

        private void fillFrame(Item item) {
            for (int slot : FRAME) {
                container.setItem(slot, pane(item));
            }
        }

        @Override
        public void broadcastChanges() {
            tickSpin();
            super.broadcastChanges();
        }

        @Override
        public void clicked(int slotId, int button, ClickType clickType, Player clicker) {
            setCarried(ItemStack.EMPTY);
            if (spinning() || slotId < 0 || slotId >= SIZE) {
                return;
            }
            if (slotId == BACK_SLOT) {
                back.run();
            } else if (isStartSlot(slotId) && canDraw()) {
                startDraw();
            }
        }

        private boolean isStartSlot(int slotId) {
            if (slotId == START_SLOT) {
                return true;
            }
            for (int slot : START_SIDES) {
                if (slot == slotId) {
                    return true;
                }
            }
            // Before the first draw the "?" reel can be clicked too.
            if (winner == null) {
                for (int slot : REEL) {
                    if (slot == slotId) {
                        return true;
                    }
                }
            }
            return false;
        }

        @Override
        public void removed(Player closer) {
            super.removed(closer);
            // Closed mid-spin: the perk is already unlocked, so still tell the player what it was.
            announce();
        }

        @Override
        public ItemStack quickMoveStack(Player clicker, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean canDragTo(Slot slot) {
            return false;
        }
    }

    private static MutableComponent kindTag(SkillPerk perk) {
        return perk instanceof PassiveType
            ? t("lottery.kind.passive").withStyle(ChatFormatting.GREEN)
            : t("lottery.kind.active").withStyle(ChatFormatting.RED);
    }

    private static ItemStack pointer(String key) {
        return lore(named(Items.YELLOW_STAINED_GLASS_PANE, t(key).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)),
            t("lottery.pointer_desc").withStyle(ChatFormatting.GRAY));
    }

    private static ItemStack pane(Item item) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.HIDE_TOOLTIP, Unit.INSTANCE);
        return stack;
    }

    private static ItemStack named(Item item, Component name) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.ITEM_NAME, name);
        return stack;
    }

    private static ItemStack lore(ItemStack stack, Component... lines) {
        stack.set(DataComponents.LORE, new ItemLore(List.of(lines)));
        return stack;
    }

    private static MutableComponent t(String key, Object... args) {
        return Component.translatable("gui.cobblemonmmoskills." + key, args);
    }
}
