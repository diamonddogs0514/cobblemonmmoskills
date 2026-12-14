package jp.foxhound.cobblemonmmoskills.skill;

public enum AbilityType {
    SUPER_BREAKER(SkillType.MINING, "Super Breaker", 5, 240, AbilityActivationMode.TIMED),
    TREE_FELLER(SkillType.WOODCUTTING, "Tree Feller", 5, 240, AbilityActivationMode.TIMED),
    GIGA_DRILL_BREAKER(SkillType.EXCAVATION, "Giga Drill Breaker", 5, 240, AbilityActivationMode.TIMED),
    SERRATED_STRIKES(SkillType.SWORDS, "Serrated Strikes", 5, 240, AbilityActivationMode.TIMED),
    SKULL_SPLITTER(SkillType.AXES, "Skull Splitter", 5, 240, AbilityActivationMode.TIMED),
    BERSERK(SkillType.UNARMED, "Berserk", 5, 240, AbilityActivationMode.TIMED),
    BLACK_FLASH(SkillType.UNARMED, "Black Flash", 25, 240, AbilityActivationMode.TIMED),
    IRON_GUARD(SkillType.UNARMED, "Iron Guard", 50, 300, AbilityActivationMode.TIMED),
    GROWTH_PULSE(SkillType.HERBALISM, "Growth Pulse", 50, 240, AbilityActivationMode.INSTANT),
    GREEN_TERRA(SkillType.HERBALISM, "Green Terra", 300, 240, AbilityActivationMode.TIMED),
    COACHS_FOCUS(SkillType.TRAINING, "Coach's Focus", 50, 600, AbilityActivationMode.NEXT_BATTLE),
    INTENSIVE_TRAINING(SkillType.TRAINING, "Intensive Training", 300, 600, AbilityActivationMode.NEXT_BATTLE);

    private final SkillType skillType;
    private final String displayName;
    private final int unlockLevel;
    private final int cooldownSeconds;
    private final AbilityActivationMode activationMode;

    AbilityType(SkillType skillType, String displayName, int unlockLevel, int cooldownSeconds, AbilityActivationMode activationMode) {
        this.skillType = skillType;
        this.displayName = displayName;
        this.unlockLevel = unlockLevel;
        this.cooldownSeconds = cooldownSeconds;
        this.activationMode = activationMode;
    }

    public SkillType skillType() {
        return skillType;
    }

    public String displayName() {
        return displayName;
    }

    public int unlockLevel() {
        return unlockLevel;
    }

    public int cooldownSeconds() {
        return cooldownSeconds;
    }

    public AbilityActivationMode activationMode() {
        return activationMode;
    }

    public int durationSeconds(int skillLevel) {
        if (activationMode == AbilityActivationMode.NEXT_BATTLE) {
            return 60;
        }
        if (activationMode == AbilityActivationMode.INSTANT) {
            return 0;
        }
        if (this == GREEN_TERRA) {
            return Math.min(15, 5 + Math.max(0, skillLevel - unlockLevel) / 100);
        }
        if (this == BLACK_FLASH) {
            return 15;
        }
        if (this == IRON_GUARD) {
            return Math.min(12, 6 + Math.max(0, skillLevel - unlockLevel) / 25);
        }
        return 2 + (Math.min(50, skillLevel) / 5);
    }

    public static AbilityType defaultFor(SkillType skillType, int level) {
        for (AbilityType ability : values()) {
            if (ability.skillType == skillType && level >= ability.unlockLevel) {
                return ability;
            }
        }
        return null;
    }
}
