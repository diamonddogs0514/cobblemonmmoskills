package jp.foxhound.cobblemonmmoskills.skill;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.network.chat.Component;

/**
 * How each skill's selected ability is activated in the world. The single source of the "Activate: ..." line shown
 * for every ability in the GUIs and in /mmoskills stats; keep it in step with SkillManager's use handlers.
 */
public final class AbilityActivation {
    /** Skills with no in-world trigger: only the skill menu's "Activate ability" button. */
    private static final Set<SkillType> MENU_ONLY = EnumSet.of(SkillType.BREEDING, SkillType.RIDING);

    private AbilityActivation() {
    }

    public static Component howTo(SkillType skillType) {
        return Component.translatable("gui.cobblemonmmoskills.activation." + skillType.name().toLowerCase(Locale.ROOT));
    }

    public static boolean menuOnly(SkillType skillType) {
        return MENU_ONLY.contains(skillType);
    }

    /** The "Activate: ..." line, plus a reminder that the skill menu works too. */
    public static Component line(SkillType skillType) {
        Component how = howTo(skillType);
        return menuOnly(skillType)
            ? how
            : how.copy().append(" ").append(Component.translatable("gui.cobblemonmmoskills.activation.menu_too"));
    }
}
