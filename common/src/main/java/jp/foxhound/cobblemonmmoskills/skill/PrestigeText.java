package jp.foxhound.cobblemonmmoskills.skill;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;

/** Prestige wording shared by the chat command and both GUIs. */
public final class PrestigeText {
    private PrestigeText() {
    }

    /** A skill name followed by its badge ("Mining ✦2"); just the name at 0 stars. */
    public static MutableComponent withBadge(Component name, int stars) {
        MutableComponent result = name.copy();
        if (stars > 0) {
            result.append(" ").append(PrestigeStyle.badge(stars));
        }
        return result;
    }

    /** "Prestige: ✦2 Iron", or a grey "No prestige yet". */
    public static Component starLine(int stars) {
        if (stars <= 0) {
            return Component.translatable("gui.cobblemonmmoskills.prestige.none").withStyle(ChatFormatting.DARK_GRAY);
        }
        return Component.translatable("gui.cobblemonmmoskills.prestige.current", PrestigeStyle.badgeWithTitle(stars))
            .withStyle(ChatFormatting.GRAY);
    }

    /** Level, XP, prestige and what the skill is about. */
    public static List<Component> skillLines(PlayerSkillProfile profile, SkillType skillType) {
        SkillProgress progress = profile.getProgress(skillType);
        int next = SkillProgress.xpRequiredForNextLevel(progress.level());
        return List.of(
            Component.translatable("gui.cobblemonmmoskills.common.level", progress.level()).withStyle(ChatFormatting.YELLOW),
            Component.literal(next <= 0 ? "XP MAX" : String.format("XP %.0f/%d", progress.xpIntoLevel(), next)).withStyle(ChatFormatting.GRAY),
            starLine(profile.getPrestige(skillType)),
            Component.empty(),
            Component.translatable("gui.cobblemonmmoskills.overview." + skillType.name().toLowerCase()).withStyle(ChatFormatting.GRAY)
        );
    }

    /** Skill icons get the enchantment glint at the highest prestige. */
    public static boolean glows(int stars) {
        return stars >= PlayerSkillProfile.MAX_PRESTIGE;
    }

    /** Why the skill cannot be prestiged now, or null when it can. */
    public static Component blocker(PlayerSkillProfile profile, SkillType skillType) {
        Component skill = Messages.skill(skillType);
        if (profile.getPrestige(skillType) >= PlayerSkillProfile.MAX_PRESTIGE) {
            return Messages.of("prestige.maxed", skill);
        }
        int level = profile.getProgress(skillType).level();
        if (level < PlayerSkillProfile.PRESTIGE_LEVEL) {
            return Messages.of("prestige.too_low", skill, PlayerSkillProfile.PRESTIGE_LEVEL, level);
        }
        return null;
    }

    /** "Prestige Mining → ✦2 Iron". */
    public static Component header(PlayerSkillProfile profile, SkillType skillType) {
        return Messages.of("prestige.preview.header", Messages.skill(skillType),
            PrestigeStyle.badgeWithTitle(profile.getPrestige(skillType) + 1));
    }

    /** What prestiging costs and gives, one line each. */
    public static List<Component> details(PlayerSkillProfile profile, SkillType skillType) {
        int next = profile.getPrestige(skillType) + 1;
        int remaining = profile.lockedPerks(skillType).size();
        List<Component> lines = new ArrayList<>();
        lines.add(Messages.of("prestige.preview.reset", profile.getProgress(skillType).level()).copy().withStyle(ChatFormatting.RED));
        lines.add((remaining > 0
            ? Messages.of("prestige.preview.unlock", remaining)
            : Messages.of("prestige.preview.no_unlock")).copy().withStyle(ChatFormatting.GREEN));
        lines.add(Messages.of("prestige.preview.bonus", next).copy().withStyle(ChatFormatting.AQUA));
        if (next == PlayerSkillProfile.SECOND_PASSIVE_SLOT_PRESTIGE) {
            lines.add(Messages.of("prestige.preview.second_slot").copy().withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        return lines;
    }
}
