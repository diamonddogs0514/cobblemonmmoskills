package jp.foxhound.cobblemonmmoskills.gametest;

import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.activate;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.equip;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.manager;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.player;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.setLevel;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.totalXp;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.battles.BattleBuilder;
import com.cobblemon.mod.common.battles.BattleFormat;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.DefaultActionResponse;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import java.util.List;
import jp.foxhound.cobblemonmmoskills.skill.AbilityType;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.SkillTables;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Training, through real battles: Cobblemon's Showdown engine runs them to the end, with the players choosing their
 * default move every turn.
 */
public class BattleGameTests {
    /** The test server ticks as fast as it can while Showdown answers in real time, so allow plenty of ticks. */
    private static final int BATTLE_TICKS = 12000;
    private static final int SPAWN_TICKS = 5;
    private static final int STRONG_LEVEL = 60;
    private static final int WEAK_LEVEL = 5;

    private static Pokemon giveStrong(GameTestHelper helper, ServerPlayer player) {
        return give(helper, player, "garchomp level=" + STRONG_LEVEL + " moves=dragonclaw");
    }

    private static Pokemon give(GameTestHelper helper, ServerPlayer player, String properties) {
        Pokemon pokemon = PokemonProperties.Companion.parse(properties).create(player);
        helper.assertTrue(Cobblemon.INSTANCE.getStorage().getParty(player).add(pokemon), "could not add " + properties);
        return pokemon;
    }

    private static void fightWild(GameTestHelper helper, ServerPlayer player) {
        TestSupport.floor(helper);
        PokemonEntity wild = PokemonProperties.Companion.parse("magikarp level=" + WEAK_LEVEL + " moves=splash").createEntity(helper.getLevel());
        Vec3 pos = helper.absoluteVec(new Vec3(5.5, 1.0, 5.5));
        wild.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        wild.setPersistenceRequired();
        helper.getLevel().addFreshEntity(wild);
        // Cobblemon only counts the wild Pokemon as on the field once its entity has ticked; before that it never acts.
        helper.runAfterDelay(SPAWN_TICKS, () -> {
            BattleBuilder.INSTANCE.pve(player, wild, null, BattleFormat.Companion.getGEN_9_SINGLES(), false, false,
                Cobblemon.INSTANCE.getConfig().getDefaultFleeDistance(), Cobblemon.INSTANCE.getStorage().getParty(player));
            assertInBattle(helper, player);
        });
        helper.onEachTick(() -> chooseMove(player));
    }

    private static void assertInBattle(GameTestHelper helper, ServerPlayer player) {
        helper.assertTrue(BattleRegistry.getBattleByParticipatingPlayer(player) != null, "the battle did not start");
    }

    private static void chooseMove(ServerPlayer player) {
        PokemonBattle battle = BattleRegistry.getBattleByParticipatingPlayer(player);
        // While the battle is being set up the player can already look ready to choose; answering then jams the first turn.
        if (battle == null || !battle.getStarted() || battle.getTurn() < 1) {
            return;
        }
        BattleActor actor = battle.getActor(player);
        if (actor != null && actor.getMustChoose() && actor.getRequest() != null) {
            actor.setActionResponses(List.of(new DefaultActionResponse()));
        }
    }

    private static void assertXp(GameTestHelper helper, double gained, double expected) {
        helper.assertTrue(gained > 0.0, "no Training XP yet");
        helper.assertTrue(Math.abs(gained - expected) < 0.01, "gained " + gained + " Training XP, expected " + expected);
    }

    @GameTest(template = TestSupport.EMPTY, timeoutTicks = BATTLE_TICKS)
    public void winningAWildBattleGivesTrainingXp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        giveStrong(helper, player);
        fightWild(helper, player);
        double expected = SkillTables.trainingVictoryXp(SkillTables.BattleKind.WILD, WEAK_LEVEL, 1, STRONG_LEVEL);
        helper.succeedWhen(() -> assertXp(helper, totalXp(player, SkillType.TRAINING), expected));
    }

    @GameTest(template = TestSupport.EMPTY, timeoutTicks = BATTLE_TICKS)
    public void intensiveTrainingDoublesOneBattle(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        giveStrong(helper, player);
        activate(helper, player, AbilityType.INTENSIVE_TRAINING);
        fightWild(helper, player);
        helper.runAfterDelay(SPAWN_TICKS + 1, () -> helper.assertTrue(
            manager().getActiveAbilities().isBattleAbilityActive(player, AbilityType.INTENSIVE_TRAINING), "not active in the battle"));
        double expected = 2.0 * SkillTables.trainingVictoryXp(SkillTables.BattleKind.WILD, WEAK_LEVEL, 1, STRONG_LEVEL);
        helper.succeedWhen(() -> {
            assertXp(helper, totalXp(player, SkillType.TRAINING), expected);
            helper.assertTrue(!manager().getActiveAbilities().isBattleAbilityActive(player, AbilityType.INTENSIVE_TRAINING), "still active after the battle");
        });
    }

    @GameTest(template = TestSupport.EMPTY, timeoutTicks = BATTLE_TICKS)
    public void battleBondRaisesFriendship(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.TRAINING, 300);
        Pokemon pokemon = giveStrong(helper, player);
        equip(helper, player, PassiveType.BATTLE_BOND);
        int before = pokemon.getFriendship();
        fightWild(helper, player);
        int bonus = SkillTables.trainingBattleBondFriendshipBonus(300);
        helper.succeedWhen(() -> helper.assertTrue(pokemon.getFriendship() >= before + bonus,
            "friendship went from " + before + " to " + pokemon.getFriendship() + ", expected at least +" + bonus));
    }

    @GameTest(template = TestSupport.EMPTY, timeoutTicks = BATTLE_TICKS)
    public void winningAPlayerBattleGivesMoreXpAndTheLoserNone(GameTestHelper helper) {
        TestSupport.floor(helper);
        ServerPlayer winner = player(helper, 1.5, 1.0, 1.5, 0.0F, 0.0F);
        ServerPlayer loser = player(helper, 5.5, 1.0, 5.5, 180.0F, 0.0F);
        giveStrong(helper, winner);
        give(helper, loser, "magikarp level=" + WEAK_LEVEL + " moves=splash");
        BattleBuilder.INSTANCE.pvp1v1(winner, loser);
        assertInBattle(helper, winner);
        helper.onEachTick(() -> {
            chooseMove(winner);
            chooseMove(loser);
        });
        double expected = SkillTables.trainingVictoryXp(SkillTables.BattleKind.PVP, WEAK_LEVEL, 1, STRONG_LEVEL);
        helper.succeedWhen(() -> {
            assertXp(helper, totalXp(winner, SkillType.TRAINING), expected);
            helper.assertTrue(totalXp(loser, SkillType.TRAINING) == 0.0, "the loser got Training XP");
        });
    }
}
