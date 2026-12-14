package jp.foxhound.cobblemonmmoskills.mixin;

import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BrewingStandMenu.PotionSlot.class)
public class BrewingStandPotionSlotMixin {
    @Inject(method = "onTake", at = @At("TAIL"))
    private void cobblemonmmoskills$onTakePotion(Player player, ItemStack stack, CallbackInfo ci) {
        Slot slot = (Slot) (Object) this;
        if (slot.container instanceof BlockEntity blockEntity && blockEntity.getLevel() instanceof ServerLevel serverLevel) {
            SkillManager.getInstance().onAlchemyPotionTaken(player, serverLevel, blockEntity.getBlockPos(), slot.getContainerSlot(), stack);
        }
    }
}
