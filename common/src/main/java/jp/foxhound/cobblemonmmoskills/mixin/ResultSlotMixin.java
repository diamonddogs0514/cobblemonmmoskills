package jp.foxhound.cobblemonmmoskills.mixin;

import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ResultSlot.class)
public abstract class ResultSlotMixin {
    @Shadow @Final private Player player;
    @Shadow private int removeCount;

    // Not onTake: on shift-click vanilla passes it the leftover, usually empty, stack.
    @Inject(method = "checkTakeAchievements", at = @At("HEAD"))
    private void cobblemonmmoskills$onCraft(ItemStack stack, CallbackInfo ci) {
        if (removeCount > 0 && player instanceof ServerPlayer serverPlayer && !stack.isEmpty()) {
            SkillManager.getInstance().perks().onCrafted(serverPlayer, stack);
        }
    }
}
