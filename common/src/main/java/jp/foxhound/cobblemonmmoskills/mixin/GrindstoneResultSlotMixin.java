package jp.foxhound.cobblemonmmoskills.mixin;

import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The grindstone result slot (an anonymous class); the inputs are still in place at HEAD. */
@Mixin(targets = "net.minecraft.world.inventory.GrindstoneMenu$4")
public abstract class GrindstoneResultSlotMixin {
    @Inject(method = {"onTake", "method_7667"}, at = @At("HEAD"), require = 0)
    private void cobblemonmmoskills$onTake(Player player, ItemStack stack, CallbackInfo ci) {
        if (!(player instanceof ServerPlayer serverPlayer) || !(player.containerMenu instanceof GrindstoneMenu menu)) {
            return;
        }
        Container inputs = ((GrindstoneMenuAccessor) menu).cobblemonmmoskills$getRepairSlots();
        SkillManager.getInstance().perks().onGrindstoneTake(serverPlayer, inputs.getItem(0).copy(), inputs.getItem(1).copy());
    }
}
