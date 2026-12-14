package jp.foxhound.cobblemonmmoskills.mixin;

import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.SkillTables;
import jp.foxhound.cobblemonmmoskills.skill.SkillTags;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class ItemStackFoodMixin {
    // HEAD, not RETURN: eating the last item shrinks this stack to empty, which would no longer match the tag.
    @Inject(method = "finishUsingItem", at = @At("HEAD"))
    private void cobblemonmmoskills$applyFarmersDiet(Level level, LivingEntity entity, CallbackInfoReturnable<ItemStack> cir) {
        if (!(entity instanceof ServerPlayer player)) {
            return;
        }

        ItemStack consumed = (ItemStack) (Object) this;
        if (!consumed.is(SkillTags.PLANT_FOODS)) {
            return;
        }

        SkillManager manager = SkillManager.getInstance();
        if (!manager.isPassiveEquipped(player, PassiveType.FARMERS_DIET)) {
            return;
        }

        int herbalismLevel = manager
            .getProfile(player)
            .getProgress(SkillType.HERBALISM)
            .level();
        int bonusNutrition = SkillTables.herbalismFarmersDietBonusNutrition(herbalismLevel);
        if (bonusNutrition > 0) {
            player.getFoodData().eat(bonusNutrition, 0.3F);
        }
    }
}
