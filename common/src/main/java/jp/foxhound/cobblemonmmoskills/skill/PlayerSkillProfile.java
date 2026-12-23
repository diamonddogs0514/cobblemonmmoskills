package jp.foxhound.cobblemonmmoskills.skill;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

public final class PlayerSkillProfile {
    /** 1 = 2.x (abilities unlocked by level), 2 = 3.0.0 (abilities unlocked by prestige). */
    public static final int DATA_VERSION = 2;
    public static final int PRESTIGE_LEVEL = 100;
    public static final int MAX_PRESTIGE = 20;
    /** Prestige needed for a second passive slot. */
    public static final int SECOND_PASSIVE_SLOT_PRESTIGE = 3;

    private final EnumMap<SkillType, SkillProgress> progressBySkill = new EnumMap<>(SkillType.class);
    private final EnumMap<SkillType, Integer> prestigeBySkill = new EnumMap<>(SkillType.class);
    /** Unused lottery tickets per skill, one earned per prestige. */
    private final EnumMap<SkillType, Integer> lotteryTickets = new EnumMap<>(SkillType.class);
    private final EnumSet<PassiveType> unlockedPassives = EnumSet.noneOf(PassiveType.class);
    private final EnumSet<AbilityType> unlockedAbilities = EnumSet.noneOf(AbilityType.class);
    private final EnumMap<SkillType, AbilityType> selectedAbilities = new EnumMap<>(SkillType.class);
    /** Equipped passives per skill, oldest first. */
    private final EnumMap<SkillType, List<PassiveType>> selectedPassives = new EnumMap<>(SkillType.class);
    /** The untouched 2.x data, kept after migration so it can be restored by hand if needed. */
    private CompoundTag legacyBackup;
    /** The Pokémon type chosen for Type Specialist (a Showdown id such as "fire"), or null. */
    private String typeSpecialist;
    /** Personal setting: the big title in the middle of the screen on a level-up. */
    private boolean levelUpTitle = true;

    public PlayerSkillProfile() {
        for (SkillType skillType : SkillType.values()) {
            progressBySkill.put(skillType, new SkillProgress());
        }
    }

    public SkillProgress getProgress(SkillType skillType) {
        return progressBySkill.get(skillType);
    }

    // ---- Prestige ----

    public int getPrestige(SkillType skillType) {
        return prestigeBySkill.getOrDefault(skillType, 0);
    }

    public void setPrestige(SkillType skillType, int prestige) {
        int clamped = Math.max(0, Math.min(MAX_PRESTIGE, prestige));
        if (clamped == 0) {
            prestigeBySkill.remove(skillType);
        } else {
            prestigeBySkill.put(skillType, clamped);
        }
    }

    // ---- Lottery tickets ----

    public int getTickets(SkillType skillType) {
        return lotteryTickets.getOrDefault(skillType, 0);
    }

    public void setTickets(SkillType skillType, int tickets) {
        if (tickets <= 0) {
            lotteryTickets.remove(skillType);
        } else {
            lotteryTickets.put(skillType, tickets);
        }
    }

    public int totalTickets() {
        return lotteryTickets.values().stream().mapToInt(Integer::intValue).sum();
    }

    public boolean canPrestige(SkillType skillType) {
        return getProgress(skillType).level() >= PRESTIGE_LEVEL && getPrestige(skillType) < MAX_PRESTIGE;
    }

    /** Skill XP multiplier from prestige: +1% per star. */
    public double xpMultiplier(SkillType skillType) {
        return 1.0 + getPrestige(skillType) * 0.01;
    }

    public int passiveSlots(SkillType skillType) {
        return getPrestige(skillType) >= SECOND_PASSIVE_SLOT_PRESTIGE ? 2 : 1;
    }

    // ---- Unlocks ----

    public boolean isUnlocked(SkillPerk perk) {
        if (perk.isBase()) {
            return true;
        }
        return perk instanceof PassiveType passive
            ? unlockedPassives.contains(passive)
            : unlockedAbilities.contains((AbilityType) perk);
    }

    public void unlock(SkillPerk perk) {
        if (perk instanceof PassiveType passive) {
            unlockedPassives.add(passive);
        } else {
            unlockedAbilities.add((AbilityType) perk);
        }
    }

    /** Non-base passives and abilities of the skill that are still locked: what a prestige can draw from. */
    public List<SkillPerk> lockedPerks(SkillType skillType) {
        List<SkillPerk> locked = new ArrayList<>();
        for (PassiveType passive : PassiveType.values()) {
            if (passive.skillType() == skillType && !isUnlocked(passive)) {
                locked.add(passive);
            }
        }
        for (AbilityType ability : AbilityType.values()) {
            if (ability.skillType() == skillType && !isUnlocked(ability)) {
                locked.add(ability);
            }
        }
        return locked;
    }

    // ---- Selection ----

    public AbilityType getSelectedAbility(SkillType skillType) {
        return selectedAbilities.get(skillType);
    }

    public void setSelectedAbility(AbilityType ability) {
        selectedAbilities.put(ability.skillType(), ability);
    }

    public void clearSelectedAbility(SkillType skillType) {
        selectedAbilities.remove(skillType);
    }

    /** Equipped passives of the skill, oldest first, limited to the current slot count. */
    public List<PassiveType> getSelectedPassives(SkillType skillType) {
        List<PassiveType> selected = selectedPassives.get(skillType);
        if (selected == null || selected.isEmpty()) {
            return List.of();
        }
        int slots = passiveSlots(skillType);
        return Collections.unmodifiableList(selected.size() <= slots ? selected : selected.subList(0, slots));
    }

    /** The first equipped passive, or null. */
    public PassiveType getSelectedPassive(SkillType skillType) {
        List<PassiveType> selected = getSelectedPassives(skillType);
        return selected.isEmpty() ? null : selected.get(0);
    }

    public boolean isPassiveSelected(PassiveType passive) {
        return getSelectedPassives(passive.skillType()).contains(passive);
    }

    /** Equips the passive; when every slot is taken the oldest one is replaced. */
    public void setSelectedPassive(PassiveType passive) {
        List<PassiveType> selected = selectedPassives.computeIfAbsent(passive.skillType(), ignored -> new ArrayList<>());
        if (selected.contains(passive)) {
            return;
        }
        selected.add(passive);
        int slots = passiveSlots(passive.skillType());
        while (selected.size() > slots) {
            selected.remove(0);
        }
    }

    public void unselectPassive(PassiveType passive) {
        List<PassiveType> selected = selectedPassives.get(passive.skillType());
        if (selected != null) {
            selected.remove(passive);
        }
    }

    public void clearSelectedPassive(SkillType skillType) {
        selectedPassives.remove(skillType);
    }

    public String getTypeSpecialist() {
        return typeSpecialist;
    }

    public void setTypeSpecialist(String type) {
        typeSpecialist = type == null || type.isBlank() ? null : type;
    }

    public boolean showsLevelUpTitle() {
        return levelUpTitle;
    }

    public void setLevelUpTitle(boolean shown) {
        levelUpTitle = shown;
    }

    // ---- NBT ----

    public CompoundTag toNbt() {
        CompoundTag root = new CompoundTag();
        root.putInt("dataVersion", DATA_VERSION);

        for (SkillType skillType : SkillType.values()) {
            root.put(skillType.name(), progressBySkill.get(skillType).toNbt());
        }

        CompoundTag prestige = new CompoundTag();
        prestigeBySkill.forEach((skillType, value) -> prestige.putInt(skillType.name(), value));
        root.put("prestige", prestige);

        CompoundTag tickets = new CompoundTag();
        lotteryTickets.forEach((skillType, value) -> tickets.putInt(skillType.name(), value));
        root.put("lotteryTickets", tickets);

        root.put("unlockedPassives", namesTag(unlockedPassives));
        root.put("unlockedAbilities", namesTag(unlockedAbilities));

        CompoundTag selected = new CompoundTag();
        selectedAbilities.forEach((skillType, ability) -> selected.putString(skillType.name(), ability.name()));
        root.put("selectedAbilities", selected);

        CompoundTag equipped = new CompoundTag();
        selectedPassives.forEach((skillType, passives) -> {
            if (!passives.isEmpty()) {
                equipped.put(skillType.name(), namesTag(passives));
            }
        });
        root.put("equippedPassives", equipped);

        if (typeSpecialist != null) {
            root.putString("typeSpecialist", typeSpecialist);
        }
        root.putBoolean("levelUpTitle", levelUpTitle);
        if (legacyBackup != null) {
            root.put("legacyBackup", legacyBackup);
        }
        return root;
    }

    public static PlayerSkillProfile fromNbt(CompoundTag root) {
        PlayerSkillProfile profile = new PlayerSkillProfile();

        for (SkillType skillType : SkillType.values()) {
            if (root.contains(skillType.name())) {
                profile.progressBySkill.put(skillType, SkillProgress.fromNbt(root.getCompound(skillType.name())));
            }
        }

        CompoundTag prestige = root.getCompound("prestige");
        for (SkillType skillType : SkillType.values()) {
            if (prestige.contains(skillType.name())) {
                profile.setPrestige(skillType, prestige.getInt(skillType.name()));
            }
        }

        CompoundTag tickets = root.getCompound("lotteryTickets");
        for (SkillType skillType : SkillType.values()) {
            if (tickets.contains(skillType.name())) {
                profile.setTickets(skillType, tickets.getInt(skillType.name()));
            }
        }

        for (String name : names(root, "unlockedPassives")) {
            PassiveType passive = parse(PassiveType.class, name);
            if (passive != null) {
                profile.unlockedPassives.add(passive);
            }
        }
        for (String name : names(root, "unlockedAbilities")) {
            AbilityType ability = parse(AbilityType.class, name);
            if (ability != null) {
                profile.unlockedAbilities.add(ability);
            }
        }

        CompoundTag selected = root.getCompound("selectedAbilities");
        for (SkillType skillType : SkillType.values()) {
            AbilityType ability = parse(AbilityType.class, selected.getString(skillType.name()));
            if (ability != null && ability.skillType() == skillType) {
                profile.selectedAbilities.put(skillType, ability);
            }
        }

        if (root.contains("equippedPassives")) {
            CompoundTag equipped = root.getCompound("equippedPassives");
            for (SkillType skillType : SkillType.values()) {
                for (String name : names(equipped, skillType.name())) {
                    PassiveType passive = parse(PassiveType.class, name);
                    if (passive != null && passive.skillType() == skillType) {
                        profile.selectedPassives.computeIfAbsent(skillType, ignored -> new ArrayList<>()).add(passive);
                    }
                }
            }
        } else {
            // 2.x stored one passive per skill as a plain string.
            CompoundTag legacySelected = root.getCompound("selectedPassives");
            for (SkillType skillType : SkillType.values()) {
                PassiveType passive = parse(PassiveType.class, legacySelected.getString(skillType.name()));
                if (passive != null && passive.skillType() == skillType) {
                    profile.selectedPassives.computeIfAbsent(skillType, ignored -> new ArrayList<>()).add(passive);
                }
            }
        }

        if (root.contains("typeSpecialist")) {
            profile.setTypeSpecialist(root.getString("typeSpecialist"));
        }
        if (root.contains("levelUpTitle")) {
            profile.levelUpTitle = root.getBoolean("levelUpTitle");
        }
        if (root.contains("legacyBackup")) {
            profile.legacyBackup = root.getCompound("legacyBackup");
        }

        if (root.getInt("dataVersion") < 2) {
            profile.migrateFromLegacy(root);
        }
        return profile;
    }

    /**
     * 2.x unlocked passives and abilities by level. Everything a player had unlocked then stays unlocked;
     * levels are kept as they are (no conversion to prestige).
     */
    private void migrateFromLegacy(CompoundTag legacyRoot) {
        legacyBackup = legacyRoot.copy();
        for (PassiveType passive : PassiveType.values()) {
            if (!passive.isBase() && getProgress(passive.skillType()).level() >= passive.legacyUnlockLevel()) {
                unlockedPassives.add(passive);
            }
        }
        for (AbilityType ability : AbilityType.values()) {
            if (!ability.isBase() && getProgress(ability.skillType()).level() >= ability.legacyUnlockLevel()) {
                unlockedAbilities.add(ability);
            }
        }
    }

    private static ListTag namesTag(Iterable<? extends Enum<?>> values) {
        ListTag list = new ListTag();
        for (Enum<?> value : values) {
            list.add(StringTag.valueOf(value.name()));
        }
        return list;
    }

    private static List<String> names(CompoundTag parent, String key) {
        List<String> names = new ArrayList<>();
        for (Tag tag : parent.getList(key, Tag.TAG_STRING)) {
            names.add(tag.getAsString());
        }
        return names;
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
