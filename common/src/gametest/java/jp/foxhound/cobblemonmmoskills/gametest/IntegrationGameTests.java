package jp.foxhound.cobblemonmmoskills.gametest;

import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.equip;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.player;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.setLevel;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.totalXp;

import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.entity.npc.NPCEntity;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;
import jp.foxhound.cobblemonmmoskills.integration.BattlePlusCompat;
import jp.foxhound.cobblemonmmoskills.integration.EconomyPlusCompat;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.SkillTables;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * The links to Cobblemon Economy Plus and Cobblemon Battle Plus, with the real mods installed. Only runIntegrationtest
 * has them, so this class is left out of the normal run. Reflection keeps the tests compiling without those mods.
 */
public class IntegrationGameTests {
    private static final int LEVEL = 1000;
    private static final String ECONOMY = "com.diamo.cobblemoneconomyplus.";
    private static final String BATTLE = "jp.foxhound.cobblemonbattleplus.api.";

    static boolean enabled() {
        return Boolean.getBoolean("cobblemonmmoskills.integrationtest");
    }

    @GameTest(template = TestSupport.EMPTY)
    public void bothModsAreLinked(GameTestHelper helper) {
        helper.assertTrue(EconomyPlusCompat.isAvailable(), "Economy Plus is not linked");
        helper.assertTrue(BattlePlusCompat.isAvailable(), "Battle Plus is not linked");
        helper.succeed();
    }

    // ---- Economy Plus ----

    @GameTest(template = TestSupport.EMPTY, timeoutTicks = BattleGameTests.BATTLE_TICKS)
    public void aWildWinPaysTheNormalRewardWithoutPrizeMoney(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.TRAINING, LEVEL);
        BattleGameTests.giveStrong(helper, player);
        long before = coins(player);
        BattleGameTests.fightWild(helper, player);
        helper.succeedWhen(() -> assertPaid(helper, player, before, reward("wildFormula", BattleGameTests.WEAK_LEVEL), 0.0));
    }

    @GameTest(template = TestSupport.EMPTY, timeoutTicks = BattleGameTests.BATTLE_TICKS)
    public void prizeMoneyRaisesTheWildReward(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.TRAINING, LEVEL);
        equip(helper, player, PassiveType.PRIZE_MONEY);
        BattleGameTests.giveStrong(helper, player);
        long before = coins(player);
        BattleGameTests.fightWild(helper, player);
        helper.succeedWhen(() -> assertPaid(helper, player, before, reward("wildFormula", BattleGameTests.WEAK_LEVEL),
            SkillTables.prizeMoneyBonusPercent(LEVEL)));
    }

    @GameTest(template = TestSupport.EMPTY, timeoutTicks = BattleGameTests.BATTLE_TICKS)
    public void prizeMoneyRaisesTheNpcReward(GameTestHelper helper) {
        TestSupport.floor(helper);
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.TRAINING, LEVEL);
        equip(helper, player, PassiveType.PRIZE_MONEY);
        BattleGameTests.giveStrong(helper, player);
        long before = coins(player);
        BattleGameTests.fightNpc(helper, player, BattleGameTests.npc(helper, BattleGameTests.WEAK_POKEMON));
        helper.succeedWhen(() -> assertPaid(helper, player, before, reward("trainerBattle", BattleGameTests.WEAK_LEVEL),
            SkillTables.prizeMoneyBonusPercent(LEVEL)));
    }

    @GameTest(template = TestSupport.EMPTY, timeoutTicks = 1500)
    public void bountyHunterRaisesTheCaptureReward(GameTestHelper helper) {
        TestSupport.floor(helper);
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.CAPTURE, LEVEL);
        equip(helper, player, PassiveType.BOUNTY_HUNTER);
        long before = coins(player);
        CaptureGameTests.catchOne(helper, player);
        helper.succeedWhen(() -> assertPaid(helper, player, before, reward("captureFormula", CaptureGameTests.LEVEL),
            SkillTables.bountyHunterBonusPercent(LEVEL)));
    }

    private static void assertPaid(GameTestHelper helper, ServerPlayer player, long before, long base, double bonusPercent) {
        long paid = coins(player) - before;
        long bonus = Math.round(base * bonusPercent / 100.0);
        helper.assertTrue(paid > 0, "nothing was paid yet");
        helper.assertTrue(bonusPercent == 0.0 || bonus > 0, "the base reward " + base + " is too small to show a bonus");
        helper.assertTrue(paid == base + bonus, "paid " + paid + " coins, expected " + base + " + " + bonus);
    }

    private static long coins(ServerPlayer player) {
        return (long) call(ECONOMY + "api.CobblemonEconomyApi", "getBalance", new Class<?>[] {MinecraftServer.class, UUID.class},
            player.server, player.getUUID());
    }

    /** What Economy Plus's own settings pay at a level. */
    private static long reward(String formula, int level) {
        try {
            Object config = call(ECONOMY + "reward.RewardManager", "config", new Class<?>[0]);
            Object found = formula.equals("trainerBattle") ? config.getClass().getMethod(formula).invoke(config)
                : config.getClass().getMethod(formula, boolean.class).invoke(config, false);
            return (long) found.getClass().getMethod("amount", int.class).invoke(found, level);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }
    }

    // ---- Battle Plus ----

    /** A real Trainer NPC, spawned from a preset and fought through Battle Plus. */
    @GameTest(template = TestSupport.EMPTY, timeoutTicks = BattleGameTests.BATTLE_TICKS)
    public void beatingATrainerNpcGivesNpcXpAndABonus(GameTestHelper helper) {
        TestSupport.floor(helper);
        ServerPlayer player = player(helper);
        BattleGameTests.giveStrong(helper, player);
        Vec3 pos = helper.absoluteVec(new Vec3(4.5, 1.0, 4.5));
        Optional<?> npc = (Optional<?>) call(BATTLE + "TrainerNpcApi", "spawnTrainerNpc",
            new Class<?>[] {ServerLevel.class, Vec3.class, float.class, ResourceLocation.class, ServerPlayer.class},
            helper.getLevel(), pos, 180.0F, ResourceLocation.fromNamespaceAndPath("cobblemonmmoskills_gametest", "weak"), player);
        helper.assertTrue(npc.isPresent(), "the Trainer NPC was not spawned");
        helper.runAfterDelay(BattleGameTests.SPAWN_TICKS, () -> {
            Optional<?> battle = (Optional<?>) call(BATTLE + "TrainerNpcApi", "startBattle",
                new Class<?>[] {ServerPlayer.class, NPCEntity.class}, player, npc.get());
            helper.assertTrue(battle.isPresent(), "the Trainer NPC battle did not start");
        });
        helper.onEachTick(() -> BattleGameTests.chooseMove(player));
        // The bonus comes about two seconds after the battle, when Battle Plus reports the result.
        double expected = BattleGameTests.npcXp() + SkillTables.trainingTrainerNpcBonusXp();
        helper.succeedWhen(() -> BattleGameTests.assertXp(helper, totalXp(player, SkillType.TRAINING), expected));
    }

    /** Battle Factory, Tower and Rogue start an NPC battle and register it like this. */
    @GameTest(template = TestSupport.EMPTY, timeoutTicks = BattleGameTests.BATTLE_TICKS)
    public void aFacilityWinGivesBattlePointsButNoXp(GameTestHelper helper) {
        TestSupport.floor(helper);
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.TRAINING, LEVEL);
        equip(helper, player, PassiveType.FACILITY_ACE);
        alwaysLucky(player);
        BattleGameTests.giveStrong(helper, player);
        double xp = totalXp(player, SkillType.TRAINING);
        int points = battlePoints(player);
        PokemonBattle battle = BattleGameTests.fightNpc(helper, player, BattleGameTests.npc(helper, BattleGameTests.WEAK_POKEMON));
        call("jp.foxhound.ohlib.battle.ManagedBattles", "register", new Class<?>[] {PokemonBattle.class}, battle);
        helper.succeedWhen(() -> {
            helper.assertTrue(battle.getEnded(), "the battle is still going");
            helper.assertTrue(battlePoints(player) == points + 1, "Battle Points went from " + points + " to " + battlePoints(player));
            helper.assertTrue(totalXp(player, SkillType.TRAINING) == xp, "a facility battle gave Training XP");
        });
    }

    private static int battlePoints(ServerPlayer player) {
        return (int) call(BATTLE + "BattlePlusApi", "getBattlePoints", new Class<?>[] {MinecraftServer.class, UUID.class},
            player.server, player.getUUID());
    }

    /** Makes every percentage roll of this player succeed. */
    private static void alwaysLucky(ServerPlayer player) {
        try {
            Field random = Entity.class.getDeclaredField("random");
            random.setAccessible(true);
            random.set(player, new LegacyRandomSource(1L) {
                @Override
                public double nextDouble() {
                    return 0.0;
                }

                @Override
                public double nextGaussian() {
                    return 0.0; // the normal one would loop forever on zeros
                }
            });
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }
    }

    private static Object call(String type, String name, Class<?>[] parameters, Object... arguments) {
        try {
            Method method = Class.forName(type).getMethod(name, parameters);
            return method.invoke(null, arguments);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(type + "." + name, error);
        }
    }
}
