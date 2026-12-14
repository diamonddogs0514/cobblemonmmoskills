package jp.foxhound.cobblemonmmoskills.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BrewingStandMenu.class, priority = 2000)
public abstract class BrewingStandMenuQuickMoveMixin extends AbstractContainerMenu {
    @Shadow
    @Final
    private Slot ingredientSlot;

    protected BrewingStandMenuQuickMoveMixin() {
        super(null, 0);
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void cobblemonmmoskills$quickMoveStack(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        cir.setReturnValue(cobblemonmmoskills$quickMoveStackCompat(player, index));
    }

    @Unique
    private ItemStack cobblemonmmoskills$quickMoveStackCompat(Player player, int index) {
        ItemStack original = ItemStack.EMPTY;
        Slot sourceSlot = this.slots.get(index);
        if (sourceSlot != null && sourceSlot.hasItem()) {
            ItemStack movingStack = sourceSlot.getItem();
            original = movingStack.copy();

            if ((index < 0 || index > 2) && index != 3 && index != 4) {
                if (BrewingStandMenu.FuelSlot.mayPlaceItem(original)) {
                    if (!this.moveItemStackTo(movingStack, 4, 5, false)
                            && (!this.ingredientSlot.mayPlace(movingStack) || !this.moveItemStackTo(movingStack, 3, 4, false))) {
                        return ItemStack.EMPTY;
                    }
                } else if (this.ingredientSlot.mayPlace(movingStack)) {
                    if (!this.moveItemStackTo(movingStack, 3, 4, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (cobblemonmmoskills$canMoveToPotionSlots(movingStack)) {
                    if (!this.moveItemStackTo(movingStack, 0, 3, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (index >= 5 && index < 32) {
                    if (!this.moveItemStackTo(movingStack, 32, 41, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (index >= 32 && index < 41) {
                    if (!this.moveItemStackTo(movingStack, 5, 32, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!this.moveItemStackTo(movingStack, 5, 41, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!this.moveItemStackTo(movingStack, 5, 41, true)) {
                    return ItemStack.EMPTY;
                }
                sourceSlot.onQuickCraft(movingStack, original);
            }

            if (movingStack.isEmpty()) {
                sourceSlot.setByPlayer(ItemStack.EMPTY);
            } else {
                sourceSlot.setChanged();
            }

            if (movingStack.getCount() == original.getCount()) {
                return ItemStack.EMPTY;
            }

            sourceSlot.onTake(player, original);
        }

        return original;
    }

    @Unique
    private boolean cobblemonmmoskills$canMoveToPotionSlots(ItemStack stack) {
        for (int slot = 0; slot < 3; slot++) {
            if (this.slots.get(slot).mayPlace(stack)) {
                return true;
            }
        }
        return false;
    }
}
