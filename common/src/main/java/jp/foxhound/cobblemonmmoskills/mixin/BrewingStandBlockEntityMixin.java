package jp.foxhound.cobblemonmmoskills.mixin;

import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BrewingStandBlockEntity.class)
public class BrewingStandBlockEntityMixin {
    private static final ThreadLocal<ItemStack[]> COBBLEMONMMOSKILLS_BEFORE_BREW = new ThreadLocal<>();

    @Inject(method = "doBrew", at = @At("HEAD"))
    private static void cobblemonmmoskills$captureBeforeBrew(Level level, BlockPos pos, NonNullList<ItemStack> items, CallbackInfo ci) {
        ItemStack[] before = new ItemStack[3];
        for (int slot = 0; slot < before.length; slot++) {
            before[slot] = items.get(slot).copy();
        }
        COBBLEMONMMOSKILLS_BEFORE_BREW.set(before);
    }

    @Inject(method = "doBrew", at = @At("RETURN"))
    private static void cobblemonmmoskills$markBrewResults(Level level, BlockPos pos, NonNullList<ItemStack> items, CallbackInfo ci) {
        ItemStack[] before = COBBLEMONMMOSKILLS_BEFORE_BREW.get();
        COBBLEMONMMOSKILLS_BEFORE_BREW.remove();
        if (before == null) {
            return;
        }

        for (int slot = 0; slot < before.length; slot++) {
            ItemStack after = items.get(slot);
            if (!after.isEmpty() && !ItemStack.isSameItemSameComponents(before[slot], after)) {
                SkillManager.getInstance().markAlchemyBrewResult(level, pos, slot, after);
            }
        }
    }
}
