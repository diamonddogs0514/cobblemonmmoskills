package jp.foxhound.cobblemonmmoskills.mixin;

import jp.foxhound.cobblemonmmoskills.skill.PistonMoveTracker;
import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PistonBaseBlock.class)
public class PistonBaseBlockMixin {
    @Inject(method = "moveBlocks", at = @At("HEAD"))
    private void cobblemonmmoskills$beginMoveCapture(Level level, BlockPos pos, Direction facing, boolean extending, CallbackInfoReturnable<Boolean> cir) {
        PistonMoveTracker.begin();
    }

    @Inject(method = "moveBlocks", at = @At("RETURN"))
    private void cobblemonmmoskills$moveSkillMarkers(Level level, BlockPos pos, Direction facing, boolean extending, CallbackInfoReturnable<Boolean> cir) {
        PistonStructureResolver resolver = PistonMoveTracker.end();
        if (resolver != null && cir.getReturnValueZ()) {
            SkillManager.getInstance().onPistonBlocksMoved(level, resolver.getToPush(), resolver.getPushDirection());
        }
    }
}
