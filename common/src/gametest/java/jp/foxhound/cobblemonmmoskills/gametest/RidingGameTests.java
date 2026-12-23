package jp.foxhound.cobblemonmmoskills.gametest;

import jp.foxhound.cobblemonmmoskills.skill.*;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.activate;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.equip;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.manager;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.player;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.setLevel;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.totalXp;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.riding.stats.RidingStat;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import kotlin.Unit;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Riding perks on a real Cobblemon mount. Cobblemon drains stamina on the rider's client, so these check the synced
 * values the client reads: RIDE_STAMINA (-1 = held full) and RIDE_BOOSTS (the STAMINA ride stat). Cobblemon rewrites
 * RIDE_BOOSTS while entities tick, and clients are sent the value left at the end of the server tick, so that is
 * where the values are sampled.
 */
public class RidingGameTests {
    private static final String EMPTY = TestSupport.EMPTY;
    private static final int SETTLE_TICKS = 20;

    /** One mounted player, and the riding values clients are sent (sampled at the end of each server tick). */
    private static final class Ride {
        private final GameTestHelper helper;
        private final ServerPlayer player;
        private final PokemonEntity mount;
        private float stamina;
        private float boost;
        private boolean sawRefill;

        private Ride(GameTestHelper helper, ServerPlayer player, PokemonEntity mount) {
            this.helper = helper;
            this.player = player;
            this.mount = mount;
        }

        private void sample() {
            stamina = mount.getEntityData().get(PokemonEntity.getRIDE_STAMINA());
            boost = mount.getEntityData().get(PokemonEntity.getRIDE_BOOSTS()).getOrDefault(RidingStat.STAMINA, 0.0F);
            sawRefill |= stamina == -1.0F;
        }

        private void start() {
            helper.assertTrue(player.startRiding(mount, true), "could not mount");
            assertRiding();
        }

        private void assertRiding() {
            helper.assertTrue(mount.getControllingPassenger() == player,
                "the player is not riding (mount removed: " + mount.getRemovalReason() + ")");
        }

        /** Runs a step after a delay, first checking the player is still riding. */
        private void after(int ticks, Runnable step) {
            helper.runAfterDelay(ticks, () -> {
                assertRiding();
                step.run();
            });
        }
    }

    private static final List<Ride> RIDES = new ArrayList<>();
    private static boolean sampling;

    /**
     * Registered from a running test, not a static block: Fabric Loader shuffles mod initialization order in development,
     * so an earlier registration could run before the mod's own END_SERVER_TICK handler and miss what it sets.
     */
    private static void startSampling() {
        if (!sampling) {
            sampling = true;
            GameTestPlatform.onEndServerTick(server -> RIDES.forEach(Ride::sample));
        }
    }

    /**
     * Sends out a rideable Pokemon from the player's own party (Cobblemon removes owned Pokemon outside it), waits for it
     * to stand on the ground (Cobblemon throws the rider off a land mount that is not on the ground) and mounts it.
     */
    private static void ride(GameTestHelper helper, ServerPlayer player, Consumer<Ride> test) {
        TestSupport.floor(helper);
        Pokemon pokemon = PokemonProperties.Companion.parse("arcanine level=50").create(player);
        helper.assertTrue(Cobblemon.INSTANCE.getStorage().getParty(player).add(pokemon), "could not add the mount to the party");
        PokemonEntity mount = pokemon.sendOut(helper.getLevel(), helper.absoluteVec(new Vec3(3.5, 1.0, 3.5)), null, entity -> Unit.INSTANCE);
        helper.assertTrue(mount != null, "could not send out the mount");
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            helper.assertTrue(mount.onGround(), "the mount never landed");
            Ride ride = new Ride(helper, player, mount);
            startSampling();
            ride.start();
            ride.sample();
            RIDES.add(ride);
            test.accept(ride);
        });
    }

    @GameTest(template = EMPTY)
    public void staminaSaverRaisesTheStaminaStatOnlyWhileEquipped(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.RIDING, 300);
        ride(helper, player, ride -> {
            helper.assertTrue(ride.boost == 0.0F, "boosted without the passive: " + ride.boost);
            equip(helper, player, PassiveType.STAMINA_SAVER);
            ride.after(5, () -> {
                float expected = (float) SkillTables.staminaSaverBoost(300);
                helper.assertTrue(Math.abs(ride.boost - expected) < 0.01F, "boost is " + ride.boost + ", expected " + expected);
                manager().unequipPassive(player, PassiveType.STAMINA_SAVER);
            });
            ride.after(10, () -> {
                helper.assertTrue(ride.boost == 0.0F, "the boost stayed after unequipping: " + ride.boost);
                helper.succeed();
            });
        });
    }

    @GameTest(template = EMPTY)
    public void staminaSaverEndsOnDismount(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ride(helper, player, ride -> {
            equip(helper, player, PassiveType.STAMINA_SAVER);
            ride.after(5, () -> {
                helper.assertTrue(ride.boost > 0.0F, "no boost while riding");
                player.stopRiding();
            });
            helper.runAfterDelay(10, () -> {
                helper.assertTrue(ride.boost == 0.0F, "the boost stayed after dismounting: " + ride.boost);
                helper.succeed();
            });
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 500)
    public void quickRecoveryRefillsAtTheShownInterval(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.RIDING, 1000);
        int interval = (int) Math.round(SkillTables.quickRecoverySeconds(1000) * 20.0);
        ride(helper, player, ride -> {
            equip(helper, player, PassiveType.QUICK_RECOVERY);
            ride.after(interval - 10, () -> helper.assertTrue(!ride.sawRefill, "refilled too early"));
            ride.after(interval + 20, () -> {
                helper.assertTrue(ride.sawRefill, "never refilled");
                helper.assertTrue(ride.stamina != -1.0F, "the refill never ended");
                helper.succeed();
            });
        });
    }

    @GameTest(template = EMPTY)
    public void endlessRideHoldsStaminaFull(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ride(helper, player, ride -> {
            activate(helper, player, AbilityType.ENDLESS_RIDE);
            ride.after(5, () -> {
                helper.assertTrue(ride.stamina == -1.0F, "stamina is not held full: " + ride.stamina);
                manager().getActiveAbilities().consumeActive(player, AbilityType.ENDLESS_RIDE);
            });
            ride.after(10, () -> {
                helper.assertTrue(ride.stamina != -1.0F, "stamina stayed infinite after Endless Ride ended");
                helper.succeed();
            });
        });
    }

    @GameTest(template = EMPTY)
    public void dismountingDuringEndlessRideDoesNotLeaveInfiniteStamina(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ride(helper, player, ride -> {
            activate(helper, player, AbilityType.ENDLESS_RIDE);
            ride.after(5, () -> {
                helper.assertTrue(ride.stamina == -1.0F, "stamina is not held full: " + ride.stamina);
                player.stopRiding();
                manager().getActiveAbilities().consumeActive(player, AbilityType.ENDLESS_RIDE);
            });
            helper.runAfterDelay(10, ride::start);
            ride.after(15, () -> {
                helper.assertTrue(ride.stamina != -1.0F, "the mount kept infinite stamina after remounting");
                helper.succeed();
            });
        });
    }

    /** A server can turn stamina off (infiniteRideStamina, or a RIDE_EVENT_APPLY_STAMINA listener); our perks must not turn it back on. */
    @GameTest(template = EMPTY)
    public void endlessRideKeepsStaminaThatWasAlreadyInfinite(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ride(helper, player, ride -> {
            ride.mount.getEntityData().set(PokemonEntity.getRIDE_STAMINA(), -1.0F);
            ride.after(3, () -> activate(helper, player, AbilityType.ENDLESS_RIDE));
            ride.after(6, () -> manager().getActiveAbilities().consumeActive(player, AbilityType.ENDLESS_RIDE));
            ride.after(10, () -> {
                helper.assertTrue(ride.stamina == -1.0F, "infinite stamina was lost: " + ride.stamina);
                helper.succeed();
            });
        });
    }

    @GameTest(template = EMPTY)
    public void ridingGivesXpForDistance(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ride(helper, player, ride -> {
            double before = totalXp(player, SkillType.RIDING);
            for (int tick = 1; tick <= 20; tick++) {
                double x = tick % 2 == 0 ? 2.5 : 4.5;
                ride.after(tick, () -> ride.mount.setPos(helper.absoluteVec(new Vec3(x, 1.0, 3.5))));
            }
            ride.after(25, () -> {
                helper.assertTrue(totalXp(player, SkillType.RIDING) > before, "no Riding XP");
                helper.succeed();
            });
        });
    }
}
