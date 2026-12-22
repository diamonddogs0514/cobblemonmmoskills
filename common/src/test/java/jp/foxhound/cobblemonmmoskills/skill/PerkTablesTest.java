package jp.foxhound.cobblemonmmoskills.skill;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The shape of the perk tables: base perks, unlock pools, values and durations. */
class PerkTablesTest {
    @BeforeAll
    static void bootstrap() {
        McBootstrap.init();
    }

    @Test
    void everySkillHasExactlyOneBasePassiveAndOneBaseActive() {
        for (SkillType skill : SkillType.values()) {
            long basePassives = PerkCatalog.passives(skill).stream().filter(PassiveType::isBase).count();
            long baseActives = PerkCatalog.abilities(skill).stream().filter(AbilityType::isBase).count();
            assertEquals(1, basePassives, skill + " base passives");
            assertEquals(1, baseActives, skill + " base actives");
        }
    }

    @Test
    void everySkillHasSomethingToUnlockByPrestige() {
        for (SkillType skill : SkillType.values()) {
            PlayerSkillProfile profile = new PlayerSkillProfile();
            List<SkillPerk> pool = profile.lockedPerks(skill);
            assertTrue(!pool.isEmpty(), skill + " has nothing to unlock by prestige");
            System.out.println("[prestige pool] " + skill + ": " + pool.size() + " " + pool);
            assertTrue(pool.stream().noneMatch(SkillPerk::isBase), skill + " pool must not contain base perks");
        }
    }

    @Test
    void displayNamesAreUniqueWithinASkill() {
        for (SkillType skill : SkillType.values()) {
            Set<String> names = new HashSet<>();
            for (PassiveType passive : PerkCatalog.passives(skill)) {
                assertTrue(names.add(passive.displayName()), skill + ": duplicate name " + passive.displayName());
            }
            for (AbilityType ability : PerkCatalog.abilities(skill)) {
                assertTrue(names.add(ability.displayName()), skill + ": duplicate name " + ability.displayName());
            }
        }
    }

    @Test
    void timedAbilitiesHaveSaneDurationsAndCooldowns() {
        for (AbilityType ability : AbilityType.values()) {
            assertTrue(ability.cooldownSeconds() > 0, ability + " cooldown");
            if (ability.activationMode() != AbilityActivationMode.TIMED) {
                continue;
            }
            int previous = 0;
            for (int level = 0; level <= 1000; level += 10) {
                int duration = ability.durationSeconds(level);
                assertTrue(duration > 0, ability + " lasts 0s at Lv." + level);
                assertTrue(duration >= previous, ability + " got shorter at Lv." + level);
                assertTrue(duration <= 300, ability + " lasts " + duration + "s at Lv." + level);
                previous = duration;
            }
        }
    }

    /** 3.0.0 perks never unlock from level; only 2.x perks keep a legacy unlock level. */
    @Test
    void newPerksDoNotUnlockByLevel() {
        for (PassiveType passive : PassiveType.values()) {
            if (PerkCatalog.isNew(passive)) {
                assertEquals(Integer.MAX_VALUE, passive.legacyUnlockLevel(), passive + " must not unlock by level");
            }
        }
        for (AbilityType ability : AbilityType.values()) {
            if (PerkCatalog.hasCatalogDescription(ability)) {
                assertEquals(Integer.MAX_VALUE, ability.legacyUnlockLevel(), ability + " must not unlock by level");
            }
        }
    }

    @Test
    void everyNewPassiveShowsAValue() {
        for (PassiveType passive : PassiveType.values()) {
            if (!PerkCatalog.isNew(passive)) {
                continue;
            }
            for (int level : new int[] {0, 1, 100, 300, 1000}) {
                assertNotNull(PerkCatalog.value(passive, level), passive + " value at Lv." + level);
            }
        }
    }

    @Test
    void everyPerkHasAnIcon() {
        for (PassiveType passive : PassiveType.values()) {
            assertNotNull(PerkCatalog.icon(passive), passive + " icon");
        }
        for (AbilityType ability : AbilityType.values()) {
            assertNotNull(PerkCatalog.icon(ability), ability + " icon");
        }
        for (SkillType skill : SkillType.values()) {
            assertTrue(PerkCatalog.passives(skill).stream().allMatch(p -> p.skillType() == skill));
            assertTrue(PerkCatalog.abilities(skill).stream().allMatch(a -> a.skillType() == skill));
        }
    }
}
