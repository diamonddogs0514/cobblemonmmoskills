package jp.foxhound.cobblemonmmoskills.mixin;

import jp.foxhound.cobblemonmmoskills.skill.PistonMoveTracker;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PistonStructureResolver.class)
public class PistonStructureResolverMixin {
    @Inject(method = "resolve", at = @At("RETURN"))
    private void cobblemonmmoskills$captureResolved(CallbackInfoReturnable<Boolean> cir) {
        PistonMoveTracker.onResolved((PistonStructureResolver) (Object) this, cir.getReturnValueZ());
    }
}
