package jp.foxhound.cobblemonmmoskills.gametest;

import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.activate;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.countInInventory;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.equip;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.manager;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.player;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.setLevel;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.totalXp;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.CobblemonEntities;
import com.cobblemon.mod.common.api.pokeball.PokeBalls;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.entity.pokeball.EmptyPokeBallEntity;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokeball.PokeBall;
import jp.foxhound.cobblemonmmoskills.skill.AbilityType;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.SkillTables;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

/** Capture, with real Poke Balls hitting real wild Pokemon. */
public class CaptureGameTests {
    private static final int LEVEL = 10;

    private static PokemonEntity wild(GameTestHelper helper) {
        PokemonEntity wild = PokemonProperties.Companion.parse("eevee level=" + LEVEL + " shiny=no").createEntity(helper.getLevel());
        Vec3 pos = helper.absoluteVec(new Vec3(4.5, 1.0, 4.5));
        wild.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        wild.setNoAi(true);
        wild.setPersistenceRequired();
        helper.getLevel().addFreshEntity(wild);
        return wild;
    }

    private static EmptyPokeBallEntity ball(GameTestHelper helper, ServerPlayer player, PokeBall type) {
        return new EmptyPokeBallEntity(type, helper.getLevel(), player, CobblemonEntities.EMPTY_POKEBALL);
    }

    /** Drops a Master Ball onto a new wild Pokemon. */
    private static void catchOne(GameTestHelper helper, ServerPlayer player) {
        PokemonEntity wild = wild(helper);
        EmptyPokeBallEntity ball = ball(helper, player, PokeBalls.INSTANCE.getMASTER_BALL());
        ball.setPos(wild.getX(), wild.getY() + 2.0, wild.getZ());
        ball.setDeltaMovement(0.0, -0.5, 0.0);
        helper.getLevel().addFreshEntity(ball);
    }

    private static boolean matches(double gained, boolean newSpecies) {
        return Math.abs(gained - SkillTables.captureSkillXp(LEVEL, false, false, newSpecies)) < 0.01
            || Math.abs(gained - SkillTables.captureSkillXp(LEVEL, true, false, newSpecies)) < 0.01;
    }

    @GameTest(template = TestSupport.EMPTY, timeoutTicks = 1500)
    public void catchingGivesXpAndANewSpeciesGivesMore(GameTestHelper helper) {
        TestSupport.floor(helper);
        ServerPlayer player = player(helper);
        equip(helper, player, PassiveType.POKEDEX_HUNTER);
        Item pokeBall = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("cobblemon", "poke_ball"));
        catchOne(helper, player);
        double[] first = {0.0};
        int[] balls = {0};
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(totalXp(player, SkillType.CAPTURE) > 0.0, "the first Pokemon was not caught"))
            .thenExecute(() -> {
                first[0] = totalXp(player, SkillType.CAPTURE);
                balls[0] = countInInventory(player, pokeBall);
                helper.assertTrue(matches(first[0], true), "a new species gave " + first[0] + " XP");
                helper.assertTrue(balls[0] > 0, "Pokedex Hunter gave no Poke Balls");
                catchOne(helper, player);
            })
            .thenWaitUntil(() -> helper.assertTrue(totalXp(player, SkillType.CAPTURE) > first[0], "the second Pokemon was not caught"))
            .thenExecute(() -> {
                double second = totalXp(player, SkillType.CAPTURE) - first[0];
                helper.assertTrue(matches(second, false), "a known species gave " + second + " XP");
                helper.assertTrue(countInInventory(player, pokeBall) == balls[0], "Pokedex Hunter fired for a known species");
            })
            .thenSucceed();
    }

    @GameTest(template = TestSupport.EMPTY)
    public void steadyHandAndFocusThrowRaiseTheCatchRate(GameTestHelper helper) {
        TestSupport.floor(helper);
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.CAPTURE, 300);
        for (PassiveType passive : java.util.List.copyOf(manager().getSelectedPassives(player, SkillType.CAPTURE))) {
            manager().unequipPassive(player, passive);
        }
        PokemonEntity wild = wild(helper);
        EmptyPokeBallEntity ball = ball(helper, player, PokeBalls.INSTANCE.getPOKE_BALL());
        assertRate(helper, player, ball, wild, 1.0, "no perks");

        activate(helper, player, AbilityType.FOCUS_THROW);
        assertRate(helper, player, ball, wild, SkillTables.focusThrowMultiplier(300), "Focus Throw");
        assertRate(helper, player, ball, wild, 1.0, "the throw after Focus Throw");

        equip(helper, player, PassiveType.STEADY_HAND);
        assertRate(helper, player, ball, wild, SkillTables.captureCatchRateBonusMultiplier(300), "Steady Hand");
        helper.succeed();
    }

    private static void assertRate(GameTestHelper helper, ServerPlayer player, EmptyPokeBallEntity ball, PokemonEntity wild, double multiplier, String what) {
        float rate = Cobblemon.INSTANCE.getConfig().getCaptureCalculator().getCatchRate(player, ball, wild, 45.0F);
        helper.assertTrue(Math.abs(rate - 45.0 * multiplier) < 0.01, what + ": catch rate " + rate + ", expected " + 45.0 * multiplier);
    }
}
