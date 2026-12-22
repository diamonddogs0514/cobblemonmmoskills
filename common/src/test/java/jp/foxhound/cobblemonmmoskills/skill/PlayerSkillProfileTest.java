package jp.foxhound.cobblemonmmoskills.skill;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Save data: the 2.x migration, the round trip and the prestige rules. */
class PlayerSkillProfileTest {
    @BeforeAll
    static void bootstrap() {
        McBootstrap.init();
    }

    private static CompoundTag legacyProfile(SkillType skill, int level) {
        CompoundTag root = new CompoundTag();
        CompoundTag progress = new CompoundTag();
        progress.putInt("level", level);
        progress.putDouble("xpIntoLevel", 123.0);
        root.put(skill.name(), progress);
        return root;
    }

    @Test
    void legacyDataKeepsLevelsAndEverythingAlreadyUnlocked() {
        CompoundTag root = legacyProfile(SkillType.UNARMED, 500);
        PlayerSkillProfile profile = PlayerSkillProfile.fromNbt(root);

        assertEquals(500, profile.getProgress(SkillType.UNARMED).level(), "levels are kept");
        assertEquals(123.0, profile.getProgress(SkillType.UNARMED).xpIntoLevel(), 1e-9);
        assertEquals(0, profile.getPrestige(SkillType.UNARMED), "no automatic stars");
        for (PassiveType passive : PassiveType.values()) {
            if (passive.skillType() == SkillType.UNARMED && !passive.isBase()) {
                assertEquals(500 >= passive.legacyUnlockLevel(), profile.isUnlocked(passive), passive.name());
            }
        }
        for (AbilityType ability : AbilityType.values()) {
            if (ability.skillType() == SkillType.UNARMED && !ability.isBase()) {
                assertEquals(500 >= ability.legacyUnlockLevel(), profile.isUnlocked(ability), ability.name());
            }
        }
        assertTrue(profile.isUnlocked(AbilityType.BLACK_FLASH), "2.x Lv.25 ability stays unlocked");
        assertTrue(profile.isUnlocked(AbilityType.IRON_GUARD), "2.x Lv.50 ability stays unlocked");
        assertFalse(profile.isUnlocked(AbilityType.COUNTER_STANCE), "3.0.0 ability needs a prestige");
    }

    @Test
    void lowLevelLegacyDataUnlocksNothingExtra() {
        PlayerSkillProfile profile = PlayerSkillProfile.fromNbt(legacyProfile(SkillType.UNARMED, 10));
        assertFalse(profile.isUnlocked(AbilityType.BLACK_FLASH));
        assertTrue(profile.isUnlocked(AbilityType.BERSERK), "base ability is always unlocked");
    }

    @Test
    void legacySinglePassiveSelectionMigrates() {
        CompoundTag root = legacyProfile(SkillType.MINING, 50);
        CompoundTag legacySelected = new CompoundTag();
        legacySelected.putString(SkillType.MINING.name(), PassiveType.MINING_DOUBLE_DROPS.name());
        root.put("selectedPassives", legacySelected);
        PlayerSkillProfile profile = PlayerSkillProfile.fromNbt(root);
        assertEquals(List.of(PassiveType.MINING_DOUBLE_DROPS), profile.getSelectedPassives(SkillType.MINING));
    }

    @Test
    void migratedDataIsNotMigratedTwice() {
        PlayerSkillProfile migrated = PlayerSkillProfile.fromNbt(legacyProfile(SkillType.UNARMED, 500));
        CompoundTag saved = migrated.toNbt();
        assertEquals(PlayerSkillProfile.DATA_VERSION, saved.getInt("dataVersion"));
        saved.getCompound(SkillType.UNARMED.name()).putInt("level", 0);
        saved.put("unlockedAbilities", new net.minecraft.nbt.ListTag());
        PlayerSkillProfile reloaded = PlayerSkillProfile.fromNbt(saved);
        assertFalse(reloaded.isUnlocked(AbilityType.BLACK_FLASH), "3.x data must not re-run the level unlocks");
    }

    @Test
    void roundTripKeepsEverything() {
        PlayerSkillProfile profile = new PlayerSkillProfile();
        profile.getProgress(SkillType.ENCHANTING).setLevel(77);
        profile.setPrestige(SkillType.ENCHANTING, 4);
        profile.unlock(PassiveType.BOOKWORM);
        profile.unlock(AbilityType.ENDLESS_RIDE);
        profile.setSelectedPassive(PassiveType.ARCANE_DISCOUNT);
        profile.setSelectedPassive(PassiveType.BOOKWORM);
        profile.setSelectedAbility(AbilityType.INSIGHT);
        profile.setTypeSpecialist("fire");
        profile.setTickets(SkillType.RIDING, 2);

        PlayerSkillProfile copy = PlayerSkillProfile.fromNbt(profile.toNbt());
        assertEquals(77, copy.getProgress(SkillType.ENCHANTING).level());
        assertEquals(4, copy.getPrestige(SkillType.ENCHANTING));
        assertTrue(copy.isUnlocked(PassiveType.BOOKWORM));
        assertTrue(copy.isUnlocked(AbilityType.ENDLESS_RIDE));
        assertEquals(List.of(PassiveType.ARCANE_DISCOUNT, PassiveType.BOOKWORM), copy.getSelectedPassives(SkillType.ENCHANTING));
        assertEquals(AbilityType.INSIGHT, copy.getSelectedAbility(SkillType.ENCHANTING));
        assertEquals("fire", copy.getTypeSpecialist());
        assertEquals(2, copy.getTickets(SkillType.RIDING));
        assertEquals(0, copy.getTickets(SkillType.MINING));
    }

    @Test
    void unknownNamesInSaveDataAreIgnored() {
        CompoundTag root = new PlayerSkillProfile().toNbt();
        net.minecraft.nbt.ListTag unlocked = new net.minecraft.nbt.ListTag();
        unlocked.add(net.minecraft.nbt.StringTag.valueOf("REMOVED_PERK"));
        root.put("unlockedPassives", unlocked);
        PlayerSkillProfile profile = PlayerSkillProfile.fromNbt(root);
        assertNull(profile.getSelectedAbility(SkillType.MINING));
    }

    @Test
    void prestigeRules() {
        PlayerSkillProfile profile = new PlayerSkillProfile();
        profile.getProgress(SkillType.MINING).setLevel(99);
        assertFalse(profile.canPrestige(SkillType.MINING), "needs Lv.100");
        profile.getProgress(SkillType.MINING).setLevel(100);
        assertTrue(profile.canPrestige(SkillType.MINING));

        assertEquals(1, profile.passiveSlots(SkillType.MINING));
        profile.setPrestige(SkillType.MINING, 2);
        assertEquals(1, profile.passiveSlots(SkillType.MINING));
        profile.setPrestige(SkillType.MINING, 3);
        assertEquals(2, profile.passiveSlots(SkillType.MINING), "second slot at 3 stars");
        assertEquals(1.03, profile.xpMultiplier(SkillType.MINING), 1e-9, "+1% XP per star");

        profile.setPrestige(SkillType.MINING, 99);
        assertEquals(PlayerSkillProfile.MAX_PRESTIGE, profile.getPrestige(SkillType.MINING), "stars are capped");
        assertFalse(profile.canPrestige(SkillType.MINING), "no prestige past the cap");
    }

    @Test
    void equippingPastTheSlotCountReplacesTheOldest() {
        PlayerSkillProfile profile = new PlayerSkillProfile();
        profile.setSelectedPassive(PassiveType.MINING_DOUBLE_DROPS);
        profile.setSelectedPassive(PassiveType.DEEP_MINER);
        assertEquals(List.of(PassiveType.DEEP_MINER), profile.getSelectedPassives(SkillType.MINING));

        profile.setPrestige(SkillType.MINING, 3);
        profile.setSelectedPassive(PassiveType.STONE_COLLECTOR);
        assertEquals(List.of(PassiveType.DEEP_MINER, PassiveType.STONE_COLLECTOR), profile.getSelectedPassives(SkillType.MINING));
    }

    @Test
    void prestigePoolShrinksAsPerksUnlock() {
        PlayerSkillProfile profile = new PlayerSkillProfile();
        List<SkillPerk> pool = profile.lockedPerks(SkillType.RIDING);
        int before = pool.size();
        profile.unlock(pool.get(0));
        assertEquals(before - 1, profile.lockedPerks(SkillType.RIDING).size());
        assertFalse(profile.lockedPerks(SkillType.RIDING).contains(pool.get(0)));
    }
}
