package jp.foxhound.cobblemonmmoskills.gui;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.item.component.ItemLore;

/** A 6-row chest screen whose slots run actions when clicked. Plain vanilla, so Fabric and NeoForge share it. */
final class ActionMenu {
    static final int SIZE = 54;

    private final Component title;
    private final SimpleContainer container = new SimpleContainer(SIZE);
    private final Map<Integer, Runnable> actions = new HashMap<>();
    private final Map<Integer, Runnable> rightActions = new HashMap<>();

    ActionMenu(Component title) {
        this.title = title;
    }

    ActionMenu fill(Item pane) {
        for (int slot = 0; slot < SIZE; slot++) {
            container.setItem(slot, blank(pane));
        }
        return this;
    }

    ActionMenu set(int slot, ItemStack stack) {
        container.setItem(slot, stack);
        actions.remove(slot);
        rightActions.remove(slot);
        return this;
    }

    ActionMenu set(int slot, ItemStack stack, Runnable action) {
        container.setItem(slot, stack);
        if (action != null) {
            actions.put(slot, action);
        }
        return this;
    }

    /** Left click runs {@code left}, right click runs {@code right}. */
    ActionMenu set(int slot, ItemStack stack, Runnable left, Runnable right) {
        set(slot, stack, left);
        if (right != null) {
            rightActions.put(slot, right);
        }
        return this;
    }

    void open(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider(
            (containerId, inventory, ignored) -> new Menu(containerId, inventory, container, actions, rightActions),
            title
        ));
    }

    static ItemStack blank(Item pane) {
        ItemStack stack = new ItemStack(pane);
        stack.set(DataComponents.HIDE_TOOLTIP, Unit.INSTANCE);
        return stack;
    }

    static ItemStack item(Item item, Component name, List<Component> lore) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.ITEM_NAME, name);
        if (!lore.isEmpty()) {
            stack.set(DataComponents.LORE, new ItemLore(lore));
        }
        stack.set(DataComponents.HIDE_ADDITIONAL_TOOLTIP, Unit.INSTANCE);
        return stack;
    }

    static ItemStack glow(ItemStack stack) {
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }

    private static final class Menu extends ChestMenu {
        private final Map<Integer, Runnable> actions;
        private final Map<Integer, Runnable> rightActions;

        private Menu(int containerId, Inventory inventory, SimpleContainer container, Map<Integer, Runnable> actions,
                     Map<Integer, Runnable> rightActions) {
            super(MenuType.GENERIC_9x6, containerId, inventory, container, 6);
            this.actions = actions;
            this.rightActions = rightActions;
        }

        @Override
        public void clicked(int slotId, int button, ClickType clickType, Player player) {
            setCarried(ItemStack.EMPTY);
            if (slotId < 0 || slotId >= SIZE) {
                return;
            }
            Runnable action = button == 1 && clickType == ClickType.PICKUP && rightActions.containsKey(slotId)
                ? rightActions.get(slotId)
                : actions.get(slotId);
            if (action != null) {
                action.run();
            }
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean canDragTo(Slot slot) {
            return false;
        }
    }
}
