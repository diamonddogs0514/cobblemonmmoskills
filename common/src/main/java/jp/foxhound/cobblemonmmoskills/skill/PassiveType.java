package jp.foxhound.cobblemonmmoskills.skill;

public enum PassiveType {
    MINING_DOUBLE_DROPS(SkillType.MINING, "Double Drops", 1),
    HARVEST_LUMBER(SkillType.WOODCUTTING, "Harvest Lumber", 1),
    ARCHAEOLOGY(SkillType.EXCAVATION, "Archaeology", 1),
    ROLL(SkillType.ACROBATICS, "Roll", 1),
    TREASURE_HUNTER(SkillType.FISHING, "Treasure Hunter", 1),
    BLEED(SkillType.SWORDS, "Bleed", 1),
    ARMOR_IMPACT(SkillType.AXES, "Armor Impact", 1),

    GREEN_THUMB(SkillType.HERBALISM, "Green Thumb", 1),
    DOUBLE_DROPS(SkillType.HERBALISM, "Double Drops", 100),
    FARMERS_DIET(SkillType.HERBALISM, "Farmer's Diet", 250),

    ALCHEMISTS_BOUNTY(SkillType.ALCHEMY, "Alchemist's Bounty", 1),
    REPAIR_MASTERY(SkillType.REPAIR, "Repair Mastery", 1),
    SECOND_SMELT(SkillType.SMELTING, "Second Smelt", 1),

    MENTOR(SkillType.TRAINING, "Mentor", 1),
    BATTLE_BOND(SkillType.TRAINING, "Battle Bond", 100),
    SECOND_WIND(SkillType.TRAINING, "Second Wind", 250),

    STEADY_HAND(SkillType.CAPTURE, "Steady Hand", 1),
    BALL_SALVAGE(SkillType.CAPTURE, "Ball Salvage", 100),
    CRITICAL_EYE(SkillType.CAPTURE, "Critical Eye", 250),

    IRON_ARM(SkillType.UNARMED, "Iron Arm Style", 5),
    HEAVY_HANDS(SkillType.UNARMED, "Heavy Hands", 5),
    FLASH_INSIGHT(SkillType.UNARMED, "Flash Insight", 25),

    DAZE(SkillType.ARCHERY, "Daze", 1),

    WARM_NEST(SkillType.BREEDING, "Warm Nest", 1),
    NURTURING(SkillType.BREEDING, "Nurturing", 100),
    PERFECT_POTENTIAL(SkillType.BREEDING, "Perfect Potential", 300);

    private final SkillType skillType;
    private final String displayName;
    private final int unlockLevel;

    PassiveType(SkillType skillType, String displayName, int unlockLevel) {
        this.skillType = skillType;
        this.displayName = displayName;
        this.unlockLevel = unlockLevel;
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

    public boolean isUnlocked(int level) {
        return level >= unlockLevel;
    }
}
