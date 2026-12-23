package jp.foxhound.cobblemonmmoskills.mixin;

import java.util.List;
import jp.foxhound.cobblemonmmoskills.skill.AbilityType;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import jp.foxhound.cobblemonmmoskills.skill.SkillTables;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Piercing Shot (each arrow made) and Volley (two extra arrows per shot). */
@Mixin(ProjectileWeaponItem.class)
public abstract class ProjectileWeaponItemMixin {
    @Inject(method = "createProjectile", at = @At("RETURN"))
    private void cobblemonmmoskills$piercingShot(Level level, LivingEntity shooter, ItemStack weapon, ItemStack ammo, boolean crit,
                                                  CallbackInfoReturnable<Projectile> cir) {
        if (!(shooter instanceof ServerPlayer player) || !(cir.getReturnValue() instanceof AbstractArrow arrow)) {
            return;
        }
        SkillManager manager = SkillManager.getInstance();
        if (!manager.isPassiveEquipped(player, PassiveType.PIERCING_SHOT)) {
            return;
        }
        int archery = manager.getProfile(player).getProgress(SkillType.ARCHERY).level();
        if (player.getRandom().nextDouble() * 100.0 < SkillTables.piercingShotChance(archery)) {
            byte pierce = (byte) Math.max(arrow.getPierceLevel(), archery >= 300 ? 2 : 1);
            ((AbstractArrowAccessor) arrow).cobblemonmmoskills$setPierceLevel(pierce);
        }
    }

    @Inject(method = "shoot", at = @At("TAIL"))
    private void cobblemonmmoskills$volley(ServerLevel level, LivingEntity shooter, InteractionHand hand, ItemStack weapon,
                                           List<ItemStack> projectiles, float velocity, float inaccuracy, boolean crit,
                                           LivingEntity target, CallbackInfo ci) {
        if (!(shooter instanceof ServerPlayer player) || projectiles.isEmpty()
            || !SkillManager.getInstance().getActiveAbilities().isActive(player, AbilityType.VOLLEY)) {
            return;
        }
        for (float spread : new float[] {-10.0F, 10.0F}) {
            Arrow arrow = new Arrow(level, player, new ItemStack(Items.ARROW), weapon);
            arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            arrow.setCritArrow(crit);
            arrow.shootFromRotation(player, player.getXRot(), player.getYRot() + spread, 0.0F, velocity, inaccuracy);
            level.addFreshEntity(arrow);
        }
    }
}
