package jp.foxhound.cobblemonmmoskills.skill;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SkillTablesTest {
    @BeforeAll
    static void bootstrap() {
        McBootstrap.init();
    }

    @Test
    void curveHitsItsAnchors() {
        assertEquals(0.0, SkillTables.curve(0, 50.0), 1e-9);
        assertEquals(50.0, SkillTables.curve(300, 50.0), 1e-9);
        assertEquals(60.0, SkillTables.curve(1000, 50.0), 1e-9);
        assertEquals(60.0, SkillTables.curve(5000, 50.0), 1e-9, "levels above the cap behave like Lv.1000");
        assertTrue(SkillTables.curve(1, 50.0) > 0.0, "Lv.1 already gives something");
    }

    @Test
    void curveNeverGoesDown() {
        double previous = -1.0;
        for (int level = 0; level <= 1000; level++) {
            double value = SkillTables.curve(level, 100.0);
            assertTrue(value >= previous, "curve dropped at Lv." + level);
            previous = value;
        }
    }

    @Test
    void curveIntStaysInRange() {
        for (int level = 0; level <= 1000; level++) {
            int value = SkillTables.curveInt(level, 2, 8);
            assertTrue(value >= 2 && value <= 9, "curveInt out of range at Lv." + level + ": " + value);
        }
        assertEquals(2, SkillTables.curveInt(0, 2, 8));
        assertEquals(8, SkillTables.curveInt(300, 2, 8));
    }

    /** Every xxxChance(int) is a percentage: 0..100 and never lower at a higher level. */
    @Test
    void everyChanceIsAPercentageThatGrows() throws Exception {
        List<String> checked = new ArrayList<>();
        for (Method method : SkillTables.class.getDeclaredMethods()) {
            if (!Modifier.isStatic(method.getModifiers()) || !Modifier.isPublic(method.getModifiers())
                || !method.getName().endsWith("Chance") || method.getParameterCount() != 1
                || method.getParameterTypes()[0] != int.class) {
                continue;
            }
            double previous = -1.0;
            for (int level = 0; level <= 1000; level += 5) {
                double value = ((Number) method.invoke(null, level)).doubleValue();
                assertTrue(value >= 0.0 && value <= 100.0, method.getName() + " out of 0..100 at Lv." + level + ": " + value);
                assertTrue(value >= previous - 1e-9, method.getName() + " dropped at Lv." + level);
                previous = value;
            }
            checked.add(method.getName());
        }
        assertTrue(checked.size() >= 30, "expected many chance tables, found " + checked);
    }

    /** Every xxxPercent(int) bonus is non-negative and grows with level. */
    @Test
    void everyPercentBonusGrows() throws Exception {
        for (Method method : SkillTables.class.getDeclaredMethods()) {
            if (!Modifier.isStatic(method.getModifiers()) || !Modifier.isPublic(method.getModifiers())
                || !method.getName().endsWith("Percent") || method.getParameterCount() != 1
                || method.getParameterTypes()[0] != int.class) {
                continue;
            }
            double previous = -1.0;
            for (int level = 0; level <= 1000; level += 5) {
                double value = ((Number) method.invoke(null, level)).doubleValue();
                assertTrue(value >= 0.0, method.getName() + " negative at Lv." + level);
                assertTrue(value >= previous - 1e-9, method.getName() + " dropped at Lv." + level);
                previous = value;
            }
        }
    }

    @Test
    void trainingXpRanksBattleKinds() {
        double wild = SkillTables.trainingVictoryXp(SkillTables.BattleKind.WILD, 30, 1, 30);
        double npc = SkillTables.trainingVictoryXp(SkillTables.BattleKind.NPC, 30, 1, 30);
        double pvp = SkillTables.trainingVictoryXp(SkillTables.BattleKind.PVP, 30, 1, 30);
        assertTrue(wild < npc && npc < pvp, "wild < NPC < PvP");
        assertEquals(150.0 + 4.0 * 30, wild, 1e-9);
    }

    @Test
    void trainingXpScalesWithTheLevelGapWithinLimits() {
        double even = SkillTables.trainingVictoryXp(SkillTables.BattleKind.WILD, 50, 1, 50);
        double muchStronger = SkillTables.trainingVictoryXp(SkillTables.BattleKind.WILD, 50, 1, 5);
        double muchWeaker = SkillTables.trainingVictoryXp(SkillTables.BattleKind.WILD, 50, 1, 500);
        assertEquals(even * 1.5, muchStronger, 1e-9, "capped at 1.5x");
        assertEquals(even * 0.5, muchWeaker, 1e-9, "floored at 0.5x");
        double six = SkillTables.trainingVictoryXp(SkillTables.BattleKind.NPC, 50, 6, 50);
        double ten = SkillTables.trainingVictoryXp(SkillTables.BattleKind.NPC, 50, 10, 50);
        assertEquals(six, ten, 1e-9, "only six opponents count");
    }

    @Test
    void captureXpBonusesMultiply() {
        double base = SkillTables.captureSkillXp(20, false, false, false);
        assertEquals(150.0 + 5.0 * 20, base, 1e-9);
        assertEquals(base * 1.5, SkillTables.captureSkillXp(20, true, false, false), 1e-9);
        assertEquals(base * 2.0, SkillTables.captureSkillXp(20, false, true, false), 1e-9);
        assertEquals(base * 2.0, SkillTables.captureSkillXp(20, false, false, true), 1e-9);
        assertEquals(base * 6.0, SkillTables.captureSkillXp(20, true, true, true), 1e-9);
        assertEquals(base, SkillTables.captureSkillXp(20, false), 1e-9, "the 2-arg overload matches");
    }

    @Test
    void hatchXpGrowsWithEggCycles() {
        assertEquals(150.0, SkillTables.breedingSkillXpFromEggHatched(0), 1e-9);
        assertEquals(350.0, SkillTables.breedingSkillXpFromEggHatched(20), 1e-9);
        assertEquals(150.0, SkillTables.breedingSkillXpFromEggHatched(-5), 1e-9);
    }

    @Test
    void xpCurveIsConsistent() {
        SkillProgress progress = new SkillProgress();
        double total = 0.0;
        for (int level = 0; level < 100; level++) {
            total += SkillProgress.xpRequiredForNextLevel(level);
        }
        progress.addXp(total);
        assertEquals(100, progress.level());
        assertEquals(total, progress.totalXp(), 1e-6);
    }

    /** The current mcMMO defaults, where this mod once had older or its own values. */
    @Test
    void xpMatchesMcmmo() {
        assertEquals(500, SkillTables.miningSkillXp(net.minecraft.world.level.block.Blocks.COPPER_ORE));
        assertEquals(750, SkillTables.miningSkillXp(net.minecraft.world.level.block.Blocks.DEEPSLATE_COPPER_ORE));
        assertEquals(200, SkillTables.miningSkillXp(net.minecraft.world.level.block.Blocks.CALCITE));
        assertEquals(3.0, SkillTables.herbalismSkillXp(net.minecraft.world.level.block.Blocks.KELP));
        assertEquals(250.0, SkillTables.smeltingSkillXp(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 10)));
        assertEquals(0.0, SkillTables.smeltingSkillXp(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COOKED_BEEF, 64)));
        assertEquals(0.0, SkillTables.smeltingSkillXp(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GLASS, 64)));
    }
}
