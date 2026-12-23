package jp.foxhound.cobblemonmmoskills.mixin;

import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin {
    @Unique
    private int cobblemonmmoskills$requiredLevel;

    // The costs are recomputed for the enchanted item during the click, so read them first.
    @Inject(method = "clickMenuButton", at = @At("HEAD"))
    private void cobblemonmmoskills$captureCost(Player player, int id, CallbackInfoReturnable<Boolean> cir) {
        EnchantmentMenu menu = (EnchantmentMenu) (Object) this;
        this.cobblemonmmoskills$requiredLevel = id >= 0 && id < menu.costs.length ? menu.costs[id] : 0;
    }

    @Inject(method = "clickMenuButton", at = @At("RETURN"))
    private void cobblemonmmoskills$afterEnchant(Player player, int id, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() || !(player instanceof ServerPlayer serverPlayer) || this.cobblemonmmoskills$requiredLevel <= 0) {
            return;
        }
        EnchantmentMenu menu = (EnchantmentMenu) (Object) this;
        SkillManager.getInstance().perks().onEnchanted(
            serverPlayer,
            menu.getSlot(0).getItem(),
            this.cobblemonmmoskills$requiredLevel,
            id
        );
    }
}
