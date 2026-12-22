package jp.foxhound.cobblemonmmoskills.skill;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Loads every class this mod patches and checks the patch is in it. With -Dmixin.debug.countInjections=true (set by
 * the gametest run) a hook whose injection point found nothing fails the class load, so this also catches hooks
 * marked require = 0 that would otherwise be skipped without a word.
 */
public class MixinGameTests {
    private static final String[] TARGETS = {
        "net.minecraft.world.entity.projectile.AbstractArrow",
        "net.minecraft.world.inventory.AnvilMenu",
        "net.minecraft.world.item.BlockItem",
        "net.minecraft.world.item.BowItem",
        "net.minecraft.world.level.block.entity.BrewingStandBlockEntity",
        "net.minecraft.world.level.block.BrewingStandBlock",
        "net.minecraft.world.inventory.BrewingStandMenu",
        "net.minecraft.world.inventory.BrewingStandMenu$PotionSlot",
        "net.minecraft.world.inventory.EnchantmentMenu",
        "net.minecraft.world.entity.projectile.FishingHook",
        "net.minecraft.world.inventory.FurnaceResultSlot",
        "net.minecraft.world.inventory.GrindstoneMenu",
        "net.minecraft.world.inventory.GrindstoneMenu$4",
        "net.minecraft.world.item.ItemStack",
        "net.minecraft.world.entity.LivingEntity",
        "net.minecraft.world.level.block.piston.PistonBaseBlock",
        "net.minecraft.world.level.block.piston.PistonStructureResolver",
        "net.minecraft.world.entity.player.Player",
        "net.minecraft.world.item.ProjectileWeaponItem",
        "net.minecraft.world.inventory.ResultSlot",
        "net.minecraft.world.entity.projectile.ThrownPotion",
    };

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void everyPatchedClassCarriesItsPatch(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        for (String target : TARGETS) {
            try {
                Class<?> type = Class.forName(target, true, MixinGameTests.class.getClassLoader());
                boolean patched = false;
                for (Method method : type.getDeclaredMethods()) {
                    if (method.getName().contains("cobblemonmmoskills$")) {
                        patched = true;
                        break;
                    }
                }
                if (!patched) {
                    problems.add(target + ": no cobblemonmmoskills hook found");
                }
            } catch (Throwable error) {
                problems.add(target + ": " + error);
            }
        }
        helper.assertTrue(problems.isEmpty(), String.join("\n", problems));
        helper.succeed();
    }
}
