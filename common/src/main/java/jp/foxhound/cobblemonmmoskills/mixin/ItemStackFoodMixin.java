package jp.foxhound.cobblemonmmoskills.mixin;

import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.SkillTables;
import jp.foxhound.cobblemonmmoskills.skill.SkillTags;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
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
        SkillManager manager = SkillManager.getInstance();
        int bonusNutrition = 0;
        if (consumed.is(SkillTags.PLANT_FOODS) && manager.isPassiveEquipped(player, PassiveType.FARMERS_DIET)) {
            int herbalismLevel = manager.getProfile(player).getProgress(SkillType.HERBALISM).level();
            bonusNutrition = SkillTables.herbalismFarmersDietBonusNutrition(herbalismLevel);
        } else if (consumed.is(ItemTags.FISHES) && manager.isPassiveEquipped(player, PassiveType.FISHERMANS_DIET)) {
            int fishingLevel = manager.getProfile(player).getProgress(SkillType.FISHING).level();
            bonusNutrition = SkillTables.fishermansDietBonusNutrition(fishingLevel);
        }
        if (bonusNutrition > 0) {
            player.getFoodData().eat(bonusNutrition, 0.3F);
        }
    }
}
