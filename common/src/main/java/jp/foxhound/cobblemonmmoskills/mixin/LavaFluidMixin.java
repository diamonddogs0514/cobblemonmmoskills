package jp.foxhound.cobblemonmmoskills.mixin;

import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.LavaFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lava flowing down into water makes stone. */
@Mixin(LavaFluid.class)
public class LavaFluidMixin {
    @Inject(method = "spreadTo", at = @At("RETURN"))
    private void cobblemonmmoskills$markFormedStone(LevelAccessor level, BlockPos pos, BlockState replaced, Direction direction, FluidState fluid, CallbackInfo ci) {
        if (level instanceof ServerLevel world) {
            BlockState now = world.getBlockState(pos);
            if (now != replaced && now.getFluidState().isEmpty()) {
                SkillManager.getInstance().onFluidFormedBlock(world, pos, now);
            }
        }
    }
}
