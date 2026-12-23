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
import com.cobblemon.mod.common.api.npc.NPCClasses;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.storage.party.NPCPartyStore;
import com.cobblemon.mod.common.battles.BattleBuilder;
import com.cobblemon.mod.common.battles.BattleFormat;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.DefaultActionResponse;
import com.cobblemon.mod.common.entity.npc.NPCEntity;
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
    static final int BATTLE_TICKS = 12000;
    static final int SPAWN_TICKS = 5;
    static final int STRONG_LEVEL = 60;
    static final int WEAK_LEVEL = 5;
    static final String WEAK_POKEMON = "magikarp level=" + WEAK_LEVEL + " moves=splash";

    static Pokemon giveStrong(GameTestHelper helper, ServerPlayer player) {
        return give(helper, player, "garchomp level=" + STRONG_LEVEL + " moves=dragonclaw");
    }

    private static Pokemon give(GameTestHelper helper, ServerPlayer player, String properties) {
        Pokemon pokemon = PokemonProperties.Companion.parse(properties).create(player);
        helper.assertTrue(Cobblemon.INSTANCE.getStorage().getParty(player).add(pokemon), "could not add " + properties);
        return pokemon;
    }

    static void fightWild(GameTestHelper helper, ServerPlayer player) {
        TestSupport.floor(helper);
        PokemonEntity wild = PokemonProperties.Companion.parse(WEAK_POKEMON).createEntity(helper.getLevel());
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

    /** A plain Cobblemon NPC (no partner mod) with one Pokemon, standing across from the player. */
    static NPCEntity npc(GameTestHelper helper, String properties) {
        NPCEntity npc = new NPCEntity(helper.getLevel());
        npc.setNpc(NPCClasses.INSTANCE.getByName("standard"));
        npc.initialize(1);
        NPCPartyStore party = new NPCPartyStore(npc);
        party.add(PokemonProperties.Companion.parse(properties).create(null));
        npc.setParty(party);
        Vec3 pos = helper.absoluteVec(new Vec3(5.5, 1.0, 5.5));
        npc.moveTo(pos.x, pos.y, pos.z, 180.0F, 0.0F);
        helper.getLevel().addFreshEntity(npc);
        return npc;
    }

    static PokemonBattle fightNpc(GameTestHelper helper, ServerPlayer player, NPCEntity npc) {
        BattleBuilder.INSTANCE.pvn(player, npc, null, BattleFormat.Companion.getGEN_9_SINGLES(), false, false,
            Cobblemon.INSTANCE.getStorage().getParty(player));
        assertInBattle(helper, player);
        helper.onEachTick(() -> chooseMove(player));
        return BattleRegistry.getBattleByParticipatingPlayer(player);
    }

    static double npcXp() {
        return SkillTables.trainingVictoryXp(SkillTables.BattleKind.NPC, WEAK_LEVEL, 1, STRONG_LEVEL);
    }

    static void assertInBattle(GameTestHelper helper, ServerPlayer player) {
        helper.assertTrue(BattleRegistry.getBattleByParticipatingPlayer(player) != null, "the battle did not start");
    }

    static void chooseMove(ServerPlayer player) {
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

    static void assertXp(GameTestHelper helper, double gained, double expected) {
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
        give(helper, loser, WEAK_POKEMON);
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

    @GameTest(template = TestSupport.EMPTY, timeoutTicks = BATTLE_TICKS)
    public void winningAnNpcBattleGivesNpcXp(GameTestHelper helper) {
        TestSupport.floor(helper);
        ServerPlayer player = player(helper);
        giveStrong(helper, player);
        fightNpc(helper, player, npc(helper, WEAK_POKEMON));
        helper.assertTrue(npcXp() > SkillTables.trainingVictoryXp(SkillTables.BattleKind.WILD, WEAK_LEVEL, 1, STRONG_LEVEL),
            "an NPC battle should be worth more than a wild one");
        helper.succeedWhen(() -> assertXp(helper, totalXp(player, SkillType.TRAINING), npcXp()));
    }

    @GameTest(template = TestSupport.EMPTY, timeoutTicks = BATTLE_TICKS)
    public void rivalSpiritRaisesNpcBattleXp(GameTestHelper helper) {
        TestSupport.floor(helper);
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.TRAINING, 300);
        equip(helper, player, PassiveType.RIVAL_SPIRIT);
        giveStrong(helper, player);
        double before = totalXp(player, SkillType.TRAINING);
        fightNpc(helper, player, npc(helper, WEAK_POKEMON));
        double expected = npcXp() * (1.0 + SkillTables.rivalSpiritBonusPercent(300) / 100.0);
        helper.succeedWhen(() -> assertXp(helper, totalXp(player, SkillType.TRAINING) - before, expected));
    }

    @GameTest(template = TestSupport.EMPTY, timeoutTicks = BATTLE_TICKS)
    public void losingAnNpcBattleGivesNothing(GameTestHelper helper) {
        TestSupport.floor(helper);
        ServerPlayer player = player(helper);
        give(helper, player, WEAK_POKEMON);
        PokemonBattle battle = fightNpc(helper, player, npc(helper, "garchomp level=" + STRONG_LEVEL + " moves=dragonclaw"));
        helper.succeedWhen(() -> {
            helper.assertTrue(battle.getEnded(), "the battle is still going");
            helper.assertTrue(battle.getWinners().stream().noneMatch(actor -> actor.isForPlayer(player)), "the player won");
            helper.assertTrue(totalXp(player, SkillType.TRAINING) == 0.0, "the loser got Training XP");
        });
    }
}
