package jp.foxhound.cobblemonmmoskills.skill;

/**
 * Active abilities. Each skill starts with its base ability; every other ability is unlocked only by prestige.
 * {@code legacyUnlockLevel} is the 2.x unlock level, kept only to migrate old save data.
 */
public enum AbilityType implements SkillPerk {
    SUPER_BREAKER(SkillType.MINING, "Super Breaker", true, 5, 240, AbilityActivationMode.TIMED),
    VEIN_SENSE(SkillType.MINING, "Vein Sense", 180, AbilityActivationMode.TIMED),
    WIDE_BREAKER(SkillType.MINING, "Wide Breaker", 240, AbilityActivationMode.TIMED),
    TREE_FELLER(SkillType.WOODCUTTING, "Tree Feller", true, 5, 240, AbilityActivationMode.TIMED),
    GIGA_DRILL_BREAKER(SkillType.EXCAVATION, "Giga Drill Breaker", true, 5, 240, AbilityActivationMode.TIMED),
    EARTHMOVER(SkillType.EXCAVATION, "Earthmover", 240, AbilityActivationMode.TIMED),
    LEAP(SkillType.ACROBATICS, "Leap", true, Integer.MAX_VALUE, 120, AbilityActivationMode.TIMED),
    FEEDING_FRENZY(SkillType.FISHING, "Feeding Frenzy", true, Integer.MAX_VALUE, 300, AbilityActivationMode.TIMED),
    SERRATED_STRIKES(SkillType.SWORDS, "Serrated Strikes", true, 5, 240, AbilityActivationMode.TIMED),
    BLADE_DANCE(SkillType.SWORDS, "Blade Dance", 240, AbilityActivationMode.TIMED),
    SKULL_SPLITTER(SkillType.AXES, "Skull Splitter", true, 5, 240, AbilityActivationMode.TIMED),
    WHIRLWIND(SkillType.AXES, "Whirlwind", 60, AbilityActivationMode.INSTANT),
    BERSERK(SkillType.UNARMED, "Berserk", true, 5, 240, AbilityActivationMode.TIMED),
    BLACK_FLASH(SkillType.UNARMED, "Black Flash", false, 25, 240, AbilityActivationMode.TIMED),
    IRON_GUARD(SkillType.UNARMED, "Iron Guard", false, 50, 300, AbilityActivationMode.TIMED),
    COUNTER_STANCE(SkillType.UNARMED, "Counter Stance", 240, AbilityActivationMode.TIMED),
    VOLLEY(SkillType.ARCHERY, "Volley", true, Integer.MAX_VALUE, 240, AbilityActivationMode.TIMED),
    GROWTH_PULSE(SkillType.HERBALISM, "Growth Pulse", true, 50, 240, AbilityActivationMode.INSTANT),
    GREEN_TERRA(SkillType.HERBALISM, "Green Terra", false, 300, 240, AbilityActivationMode.TIMED),
    RAPID_BREW(SkillType.ALCHEMY, "Rapid Brew", true, Integer.MAX_VALUE, 300, AbilityActivationMode.TIMED),
    FIELD_REPAIR(SkillType.REPAIR, "Field Repair", true, Integer.MAX_VALUE, 600, AbilityActivationMode.INSTANT),
    FLUX_MINING(SkillType.SMELTING, "Flux Mining", true, Integer.MAX_VALUE, 300, AbilityActivationMode.TIMED),
    COACHS_FOCUS(SkillType.TRAINING, "Coach's Focus", true, 50, 600, AbilityActivationMode.NEXT_BATTLE),
    INTENSIVE_TRAINING(SkillType.TRAINING, "Intensive Training", false, 300, 600, AbilityActivationMode.NEXT_BATTLE),
    FOCUS_THROW(SkillType.CAPTURE, "Focus Throw", true, Integer.MAX_VALUE, 300, AbilityActivationMode.TIMED),
    INCUBATE(SkillType.BREEDING, "Incubate", true, Integer.MAX_VALUE, 600, AbilityActivationMode.TIMED),
    INSIGHT(SkillType.ENCHANTING, "Insight", true, Integer.MAX_VALUE, 300, AbilityActivationMode.INSTANT),
    ENDLESS_RIDE(SkillType.RIDING, "Endless Ride", true, Integer.MAX_VALUE, 300, AbilityActivationMode.TIMED);

    private final SkillType skillType;
    private final String displayName;
    private final boolean base;
    private final int legacyUnlockLevel;
    private final int cooldownSeconds;
    private final AbilityActivationMode activationMode;

    AbilityType(SkillType skillType, String displayName, int cooldownSeconds, AbilityActivationMode activationMode) {
        this(skillType, displayName, false, Integer.MAX_VALUE, cooldownSeconds, activationMode);
    }

    AbilityType(SkillType skillType, String displayName, boolean base, int legacyUnlockLevel, int cooldownSeconds,
                AbilityActivationMode activationMode) {
        this.skillType = skillType;
        this.displayName = displayName;
        this.base = base;
        this.legacyUnlockLevel = legacyUnlockLevel;
        this.cooldownSeconds = cooldownSeconds;
        this.activationMode = activationMode;
    }

    public SkillType skillType() {
        return skillType;
    }

    public String displayName() {
        return displayName;
    }

    /** Whether every player has this ability from the start. */
    public boolean isBase() {
        return base;
    }

    /** The level that unlocked this ability in 2.x. Only used to migrate old save data. */
    public int legacyUnlockLevel() {
        return legacyUnlockLevel;
    }

    public int cooldownSeconds() {
        return cooldownSeconds;
    }

    public AbilityActivationMode activationMode() {
        return activationMode;
    }

    /** Durations keep growing past Lv.300 (only chances and multipliers level off there). */
    public int durationSeconds(int skillLevel) {
        int level = Math.max(0, skillLevel);
        if (activationMode == AbilityActivationMode.NEXT_BATTLE) {
            return 60;
        }
        if (activationMode == AbilityActivationMode.INSTANT) {
            return 0;
        }
        if (this == BLACK_FLASH) {
            return 15;
        }
        if (this == GREEN_TERRA) {
            return Math.min(15, 5 + level / 60);
        }
        if (this == IRON_GUARD) {
            return Math.min(12, 6 + level / 50);
        }
        return switch (this) {
            case VEIN_SENSE -> Math.min(60, 10 + level / 20);
            case FEEDING_FRENZY, LEAP, RAPID_BREW -> Math.min(60, 15 + level / 10);
            case COUNTER_STANCE -> Math.min(15, 5 + level / 50);
            case FOCUS_THROW -> Math.min(40, 20 + level / 25);
            case INCUBATE -> Math.min(300, 60 + level / 2);
            case ENDLESS_RIDE -> Math.min(90, 15 + level / 10);
            default -> defaultDuration(level);
        };
    }

    private static int defaultDuration(int level) {
        return Math.min(30, 4 + level / 20);
    }
}
