package jp.foxhound.cobblemonmmoskills.gametest;

import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.activate;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.equip;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.player;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.profile;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.setLevel;
import static jp.foxhound.cobblemonmmoskills.gametest.TestSupport.totalXp;

import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.pokemon.CollectEggEvent;
import com.cobblemon.mod.common.api.events.pokemon.HatchEggEvent;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.pokemon.stats.Stat;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.pokemon.IVs;
import com.cobblemon.mod.common.pokemon.Pokemon;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import jp.foxhound.cobblemonmmoskills.skill.AbilityType;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.SkillTables;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;

/**
 * Breeding. Cobblemon 1.8 has no breeding of its own: it only offers the egg events for breeding addons to fire. So
 * these fire the same events an addon would.
 */
public class BreedingGameTests {
    private static Pokemon baby() {
        Pokemon baby = PokemonProperties.Companion.parse("eevee level=1 shiny=no").create();
        for (Stat stat : Stats.Companion.getPERMANENT()) {
            baby.setIV(stat, 5);
        }
        return baby;
    }

    private static Pokemon hatch(ServerPlayer player) {
        return hatch(player, baby());
    }

    private static Pokemon hatch(ServerPlayer player, Pokemon baby) {
        CobblemonEvents.HATCH_EGG_POST.emit(new HatchEggEvent.Post(player, baby));
        return baby;
    }

    private static int level(ServerPlayer player) {
        return profile(player).getProgress(SkillType.BREEDING).level();
    }

    private static void assertXp(GameTestHelper helper, double gained, double expected, String what) {
        helper.assertTrue(Math.abs(gained - expected) < 0.01, what + " gave " + gained + " XP, expected " + expected);
    }

    @GameTest(template = TestSupport.EMPTY)
    public void collectingAndHatchingGiveXpOnce(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        CobblemonEvents.COLLECT_EGG.emit(new CollectEggEvent(PokemonProperties.Companion.parse("eevee"), baby(), baby(), player));
        double collected = totalXp(player, SkillType.BREEDING);
        assertXp(helper, collected, SkillTables.breedingSkillXpFromEggCollected(), "collecting an egg");

        Pokemon baby = hatch(player);
        double hatched = totalXp(player, SkillType.BREEDING) - collected;
        assertXp(helper, hatched, SkillTables.breedingSkillXpFromEggHatched(baby.getSpecies().getEggCycles()), "hatching");

        CobblemonEvents.HATCH_EGG_POST.emit(new HatchEggEvent.Post(player, baby));
        assertXp(helper, totalXp(player, SkillType.BREEDING), collected + hatched, "hatching the same Pokemon twice");
        helper.succeed();
    }

    @GameTest(template = TestSupport.EMPTY)
    public void incubateDoublesXpAndRaisesIvs(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        activate(helper, player, AbilityType.INCUBATE);
        Pokemon baby = hatch(player);
        assertXp(helper, totalXp(player, SkillType.BREEDING), 2.0 * SkillTables.breedingSkillXpFromEggHatched(baby.getSpecies().getEggCycles()), "Incubate");
        int expected = 5 + SkillTables.incubateIvBonus(level(player));
        for (Map.Entry<Stat, Integer> iv : ivs(baby).entrySet()) {
            helper.assertTrue(iv.getValue() == expected, iv.getKey() + " IV is " + iv.getValue() + ", expected " + expected);
        }
        helper.succeed();
    }

    @GameTest(template = TestSupport.EMPTY)
    public void luckyEggAndNurturingImproveTheBaby(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.BREEDING, 300);
        equip(helper, player, PassiveType.LUCKY_EGG);
        int level = hatch(player).getLevel();
        helper.assertTrue(level == 1 + SkillTables.luckyEggLevels(300), "Lucky Egg hatched a Lv." + level);

        jp.foxhound.cobblemonmmoskills.skill.SkillManager.getInstance().unequipPassive(player, PassiveType.LUCKY_EGG);
        Pokemon baby = baby();
        int plain = baby.getFriendship();
        equip(helper, player, PassiveType.NURTURING);
        int friendship = hatch(player, baby).getFriendship();
        helper.assertTrue(friendship == plain + SkillTables.breedingEggFriendshipBonus(300), "Nurturing: friendship " + plain + " -> " + friendship);
        helper.succeed();
    }

    /** These two are a matter of luck, so hatch up to 500 eggs: at Lv.1000 missing every time is practically impossible. */
    @GameTest(template = TestSupport.EMPTY)
    public void hiddenTalentAndPerfectPotentialHappen(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        setLevel(player, SkillType.BREEDING, 1000);
        equip(helper, player, PassiveType.HIDDEN_TALENT);
        helper.assertTrue(hatchUntil(player, baby -> baby.getAbility().getName().equals("anticipation")), "no hidden ability in 500 eggs");

        jp.foxhound.cobblemonmmoskills.skill.SkillManager.getInstance().unequipPassive(player, PassiveType.HIDDEN_TALENT);
        equip(helper, player, PassiveType.PERFECT_POTENTIAL);
        helper.assertTrue(hatchUntil(player, baby -> ivs(baby).containsValue(IVs.MAX_VALUE)), "no perfect IV in 500 eggs");
        helper.succeed();
    }

    private static boolean hatchUntil(ServerPlayer player, Predicate<Pokemon> wanted) {
        for (int egg = 0; egg < 500; egg++) {
            if (wanted.test(hatch(player))) {
                return true;
            }
        }
        return false;
    }

    private static Map<Stat, Integer> ivs(Pokemon pokemon) {
        Map<Stat, Integer> ivs = new HashMap<>();
        for (Stat stat : Stats.Companion.getPERMANENT()) {
            ivs.put(stat, pokemon.getIvs().get(stat));
        }
        return ivs;
    }
}
