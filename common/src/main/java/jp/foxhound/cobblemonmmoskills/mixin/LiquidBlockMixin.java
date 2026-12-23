package jp.foxhound.cobblemonmmoskills.mixin;

import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lava next to water or blue ice turns into cobblestone or basalt. The loaders do this in different places, so look at the result. */
@Mixin(LiquidBlock.class)
public class LiquidBlockMixin {
    @Inject(method = "onPlace", at = @At("RETURN"))
    private void cobblemonmmoskills$markFormedOnPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved, CallbackInfo ci) {
        cobblemonmmoskills$markFormed(level, pos);
    }

    @Inject(method = "neighborChanged", at = @At("RETURN"))
    private void cobblemonmmoskills$markFormedOnUpdate(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos, boolean moved, CallbackInfo ci) {
        cobblemonmmoskills$markFormed(level, pos);
    }

    @Unique
    private static void cobblemonmmoskills$markFormed(Level level, BlockPos pos) {
        if (level instanceof ServerLevel world) {
            BlockState now = world.getBlockState(pos);
            if (now.getFluidState().isEmpty()) {
                SkillManager.getInstance().onFluidFormedBlock(world, pos, now);
            }
        }
    }
}
