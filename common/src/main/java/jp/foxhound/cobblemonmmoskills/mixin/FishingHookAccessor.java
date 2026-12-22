package jp.foxhound.cobblemonmmoskills.mixin;

import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(FishingHook.class)
public interface FishingHookAccessor {
    @Accessor("timeUntilLured")
    int cobblemonmmoskills$getTimeUntilLured();

    @Accessor("timeUntilLured")
    void cobblemonmmoskills$setTimeUntilLured(int ticks);
}
