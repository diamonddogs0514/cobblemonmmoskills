package jp.foxhound.cobblemonmmoskills.mixin;

import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import jp.foxhound.cobblemonmmoskills.skill.SkillTables;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.ThrownPotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Splash Specialist: wider splash and lingering clouds for potions the player threw. */
@Mixin(ThrownPotion.class)
public abstract class ThrownPotionMixin {
    @Unique
    private double cobblemonmmoskills$radiusMultiplier() {
        if (!(((ThrownPotion) (Object) this).getOwner() instanceof ServerPlayer player)) {
            return 1.0;
        }
        SkillManager manager = SkillManager.getInstance();
        if (!manager.isPassiveEquipped(player, PassiveType.SPLASH_SPECIALIST)) {
            return 1.0;
        }
        return SkillTables.splashRadiusMultiplier(manager.getProfile(player).getProgress(SkillType.ALCHEMY).level());
    }

    @ModifyConstant(method = "applySplash", constant = {@Constant(doubleValue = 4.0), @Constant(doubleValue = 2.0)}, require = 0)
    private double cobblemonmmoskills$splashRange(double original) {
        return original * cobblemonmmoskills$radiusMultiplier();
    }

    @ModifyConstant(method = "applySplash", constant = @Constant(doubleValue = 16.0), require = 0)
    private double cobblemonmmoskills$splashRangeSquared(double original) {
        double multiplier = cobblemonmmoskills$radiusMultiplier();
        return original * multiplier * multiplier;
    }

    @ModifyArg(
        method = "makeAreaOfEffectCloud",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/AreaEffectCloud;setRadius(F)V"),
        require = 0
    )
    private float cobblemonmmoskills$cloudRadius(float radius) {
        return radius * (float) cobblemonmmoskills$radiusMultiplier();
    }
}
