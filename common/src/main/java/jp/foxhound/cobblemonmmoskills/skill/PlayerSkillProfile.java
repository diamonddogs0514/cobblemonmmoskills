package jp.foxhound.cobblemonmmoskills.skill;

import java.util.EnumMap;
import net.minecraft.nbt.CompoundTag;

public final class PlayerSkillProfile {
    private final EnumMap<SkillType, SkillProgress> progressBySkill = new EnumMap<>(SkillType.class);
    private final EnumMap<SkillType, AbilityType> selectedAbilities = new EnumMap<>(SkillType.class);
    private final EnumMap<SkillType, PassiveType> selectedPassives = new EnumMap<>(SkillType.class);

    public PlayerSkillProfile() {
        for (SkillType skillType : SkillType.values()) {
            progressBySkill.put(skillType, new SkillProgress());
        }
    }

    public SkillProgress getProgress(SkillType skillType) {
        return progressBySkill.get(skillType);
    }

    public AbilityType getSelectedAbility(SkillType skillType) {
        return selectedAbilities.get(skillType);
    }

    public void setSelectedAbility(AbilityType ability) {
        selectedAbilities.put(ability.skillType(), ability);
    }

    public void clearSelectedAbility(SkillType skillType) {
        selectedAbilities.remove(skillType);
    }

    public PassiveType getSelectedPassive(SkillType skillType) {
        return selectedPassives.get(skillType);
    }

    public void setSelectedPassive(PassiveType passive) {
        selectedPassives.put(passive.skillType(), passive);
    }

    public void clearSelectedPassive(SkillType skillType) {
        selectedPassives.remove(skillType);
    }

    public CompoundTag toNbt() {
        CompoundTag root = new CompoundTag();

        for (SkillType skillType : SkillType.values()) {
            root.put(skillType.name(), progressBySkill.get(skillType).toNbt());
        }

        CompoundTag selected = new CompoundTag();
        selectedAbilities.forEach((skillType, ability) -> selected.putString(skillType.name(), ability.name()));
        root.put("selectedAbilities", selected);

        CompoundTag selectedPassiveTags = new CompoundTag();
        selectedPassives.forEach((skillType, passive) -> selectedPassiveTags.putString(skillType.name(), passive.name()));
        root.put("selectedPassives", selectedPassiveTags);

        return root;
    }

    public static PlayerSkillProfile fromNbt(CompoundTag root) {
        PlayerSkillProfile profile = new PlayerSkillProfile();

        for (SkillType skillType : SkillType.values()) {
            if (root.contains(skillType.name())) {
                profile.progressBySkill.put(skillType, SkillProgress.fromNbt(root.getCompound(skillType.name())));
            }
        }

        if (root.contains("selectedAbilities")) {
            CompoundTag selected = root.getCompound("selectedAbilities");
            for (SkillType skillType : SkillType.values()) {
                if (!selected.contains(skillType.name())) {
                    continue;
                }
                try {
                    AbilityType ability = AbilityType.valueOf(selected.getString(skillType.name()));
                    if (ability.skillType() == skillType) {
                        profile.selectedAbilities.put(skillType, ability);
                    }
                } catch (IllegalArgumentException ignored) {
                }
            }
        }

        if (root.contains("selectedPassives")) {
            CompoundTag selected = root.getCompound("selectedPassives");
            for (SkillType skillType : SkillType.values()) {
                if (!selected.contains(skillType.name())) {
                    continue;
                }
                try {
                    PassiveType passive = PassiveType.valueOf(selected.getString(skillType.name()));
                    if (passive.skillType() == skillType) {
                        profile.selectedPassives.put(skillType, passive);
                    }
                } catch (IllegalArgumentException ignored) {
                }
            }
        }

        return profile;
    }
}
