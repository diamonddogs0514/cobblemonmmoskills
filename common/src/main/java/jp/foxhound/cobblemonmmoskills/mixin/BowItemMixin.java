package jp.foxhound.cobblemonmmoskills.mixin;

import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import jp.foxhound.cobblemonmmoskills.skill.SkillTables;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Quick Draw: a bow reaches full power sooner. */
@Mixin(BowItem.class)
public abstract class BowItemMixin {
    @Unique
    private static final ThreadLocal<LivingEntity> COBBLEMONMMOSKILLS_SHOOTER = new ThreadLocal<>();

    @Inject(method = "releaseUsing", at = @At("HEAD"))
    private void cobblemonmmoskills$rememberShooter(ItemStack stack, Level level, LivingEntity entity, int timeLeft, CallbackInfo ci) {
        COBBLEMONMMOSKILLS_SHOOTER.set(entity);
    }

    @Inject(method = "releaseUsing", at = @At("RETURN"))
    private void cobblemonmmoskills$forgetShooter(ItemStack stack, Level level, LivingEntity entity, int timeLeft, CallbackInfo ci) {
        COBBLEMONMMOSKILLS_SHOOTER.remove();
    }

    @ModifyArg(
        method = "releaseUsing",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/BowItem;getPowerForTime(I)F"),
        require = 0
    )
    private int cobblemonmmoskills$quickDraw(int charge) {
        if (!(COBBLEMONMMOSKILLS_SHOOTER.get() instanceof ServerPlayer player)) {
            return charge;
        }
        SkillManager manager = SkillManager.getInstance();
        if (!manager.isPassiveEquipped(player, PassiveType.QUICK_DRAW)) {
            return charge;
        }
        int archery = manager.getProfile(player).getProgress(SkillType.ARCHERY).level();
        return (int) Math.round(charge * SkillTables.quickDrawMultiplier(archery));
    }
}
