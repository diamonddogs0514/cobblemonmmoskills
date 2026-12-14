package jp.foxhound.cobblemonmmoskills.mixin;

import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FurnaceResultSlot.class)
public class FurnaceResultSlotMixin {
    @Shadow @Final private Player player;
    @Shadow private int removeCount;

    /**
     * Hook checkTakeAchievements instead of onTake: on shift-click, vanilla passes the
     * leftover (usually empty) stack to onTake, but removeCount always holds the number
     * of items actually taken, for both normal clicks and shift-click (onQuickCraft).
     */
    @Inject(method = "checkTakeAchievements", at = @At("HEAD"))
    private void cobblemonmmoskills$onTakeSmelted(ItemStack stack, CallbackInfo ci) {
        if (removeCount <= 0 || stack.isEmpty()) {
            return;
        }
        SkillManager.getInstance().onSmeltingResultTaken(player, stack.copyWithCount(removeCount));
    }
}
