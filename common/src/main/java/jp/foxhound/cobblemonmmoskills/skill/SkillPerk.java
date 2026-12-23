package jp.foxhound.cobblemonmmoskills.skill;

/** Something a prestige can unlock: a passive or an active ability. */
public sealed interface SkillPerk permits PassiveType, AbilityType {
    SkillType skillType();

    String displayName();

    boolean isBase();

    String name();
}
