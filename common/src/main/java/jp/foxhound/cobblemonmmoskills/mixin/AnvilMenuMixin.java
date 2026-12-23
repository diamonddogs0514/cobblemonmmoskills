package jp.foxhound.cobblemonmmoskills.mixin;

import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {
    @Shadow
    private DataSlot cost;

    @Unique
    private ItemStack cobblemonmmoskills$leftInput = ItemStack.EMPTY;

    @Unique
    private ItemStack cobblemonmmoskills$rightInput = ItemStack.EMPTY;

    @Unique
    private int cobblemonmmoskills$repairCost;

    @Unique
    private ItemStack cobblemonmmoskills$offered = ItemStack.EMPTY;

    @Unique
    private ItemStack cobblemonmmoskills$taken = ItemStack.EMPTY;

    @Inject(method = "createResult", at = @At("RETURN"))
    private void cobblemonmmoskills$rememberResult(CallbackInfo ci) {
        this.cobblemonmmoskills$offered = ((AbstractContainerMenu) (Object) this).getSlot(2).getItem().copy();
    }

    /** On shift-click vanilla passes onTake an empty stack; the result is already in the player's inventory. */
    @Unique
    private ItemStack cobblemonmmoskills$findTaken(Player player, ItemStack stack) {
        if (!stack.isEmpty()) {
            return stack;
        }
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack held = player.getInventory().getItem(slot);
            if (!held.isEmpty() && ItemStack.matches(held, this.cobblemonmmoskills$offered)) {
                return held;
            }
        }
        return this.cobblemonmmoskills$offered;
    }

    @Inject(method = "onTake", at = @At("HEAD"))
    private void cobblemonmmoskills$captureRepairContext(Player player, ItemStack stack, CallbackInfo ci) {
        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        this.cobblemonmmoskills$leftInput = menu.getSlot(0).getItem().copy();
        this.cobblemonmmoskills$rightInput = menu.getSlot(1).getItem().copy();
        this.cobblemonmmoskills$repairCost = this.cost.get();
        this.cobblemonmmoskills$taken = cobblemonmmoskills$findTaken(player, stack);
    }

    @Inject(method = "onTake", at = @At("TAIL"))
    private void cobblemonmmoskills$awardRepairSkill(Player player, ItemStack stack, CallbackInfo ci) {
        SkillManager.getInstance().onRepairResultTaken(
            player,
            this.cobblemonmmoskills$taken,
            this.cobblemonmmoskills$leftInput,
            this.cobblemonmmoskills$rightInput,
            this.cobblemonmmoskills$repairCost
        );
        this.cobblemonmmoskills$leftInput = ItemStack.EMPTY;
        this.cobblemonmmoskills$rightInput = ItemStack.EMPTY;
        this.cobblemonmmoskills$repairCost = 0;
        this.cobblemonmmoskills$taken = ItemStack.EMPTY;
    }
}
