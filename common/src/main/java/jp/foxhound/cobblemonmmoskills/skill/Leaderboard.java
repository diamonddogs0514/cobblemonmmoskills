package jp.foxhound.cobblemonmmoskills.skill;

import jp.foxhound.cobblemonmmoskills.config.SkillConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Leaderboard tabs and ordering shared by the Fabric and NeoForge GUIs.
 * <ul>
 *   <li>Tab 0: overall, by total level, then total XP.</li>
 *   <li>Tabs 1..N: one per skill, by stars, then level, then total XP.</li>
 *   <li>Tab N+1: total stars, then total level, then total XP.</li>
 * </ul>
 */
public final class Leaderboard {
    public static final int OVERALL_TAB = 0;
    public static final int STARS_TAB = SkillType.values().length + 1;
    public static final int TAB_COUNT = STARS_TAB + 1;

    private Leaderboard() {
    }

    /** The skill a tab ranks, or null for the overall and total-star tabs. */
    public static SkillType skillForTab(int tabIndex) {
        return tabIndex >= 1 && tabIndex < STARS_TAB ? SkillType.values()[tabIndex - 1] : null;
    }

    public static int tabForSkill(SkillType skillType) {
        return skillType.ordinal() + 1;
    }

    public static int previousTab(int current) {
        return current <= 0 ? TAB_COUNT - 1 : current - 1;
    }

    public static int nextTab(int current) {
        return current >= TAB_COUNT - 1 ? 0 : current + 1;
    }

    /** Best first. */
    public static Comparator<PlayerSkillProfile> bestFirst(int tabIndex) {
        SkillType skillType = skillForTab(tabIndex);
        Comparator<PlayerSkillProfile> byLevel = Comparator
            .comparingInt((PlayerSkillProfile profile) -> level(profile, skillType))
            .thenComparingDouble(profile -> totalXp(profile, skillType));
        if (tabIndex == OVERALL_TAB) {
            return byLevel.reversed();
        }
        return Comparator
            .comparingInt((PlayerSkillProfile profile) -> stars(profile, skillType))
            .thenComparing(byLevel)
            .reversed();
    }

    /** The name of a player who may be offline. */
    public static String playerName(net.minecraft.server.MinecraftServer server, java.util.UUID playerId) {
        var online = server.getPlayerList().getPlayer(playerId);
        if (online != null) {
            return online.getGameProfile().getName();
        }
        var cache = server.getProfileCache();
        return cache == null ? playerId.toString().substring(0, 8)
            : cache.get(playerId).map(com.mojang.authlib.GameProfile::getName).orElse(playerId.toString().substring(0, 8));
    }

    /** "1. ✪11 Name": the skill's badge on a skill tab, nothing on the others (their stars are in the lore). */
    public static Component entryName(int rank, String playerName, PlayerSkillProfile profile, int tabIndex) {
        MutableComponent name = Component.literal(rank + ". ").withStyle(ChatFormatting.GOLD);
        SkillType skillType = skillForTab(tabIndex);
        if (skillType != null && profile.getPrestige(skillType) > 0) {
            name.append(PrestigeStyle.badge(profile.getPrestige(skillType))).append(" ");
        }
        return name.append(Component.literal(playerName).withStyle(ChatFormatting.GOLD));
    }

    /** Lore lines for one ranked player: stars, level and XP, in the order that tab ranks them. */
    public static List<Component> entryLore(PlayerSkillProfile profile, int tabIndex) {
        SkillType skillType = skillForTab(tabIndex);
        List<Component> lore = new ArrayList<>();
        int stars = stars(profile, skillType);
        Component starLine = Component.translatable("gui.cobblemonmmoskills.leaderboard.stars", stars)
            .withStyle(stars > 0 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_GRAY);
        Component levelLine = Component.translatable(
            skillType == null ? "gui.cobblemonmmoskills.leaderboard.total_level" : "gui.cobblemonmmoskills.common.level",
            level(profile, skillType)
        ).withStyle(ChatFormatting.YELLOW);
        if (tabIndex == OVERALL_TAB) {
            lore.add(levelLine);
            lore.add(starLine);
        } else {
            lore.add(starLine);
            lore.add(levelLine);
        }
        if (skillType == null) {
            lore.add(Component.literal(String.format("Total XP %.0f", totalXp(profile, null))).withStyle(ChatFormatting.GRAY));
        } else {
            SkillProgress progress = profile.getProgress(skillType);
            int nextLevelXp = SkillProgress.xpRequiredForNextLevel(progress.level());
            String xp = nextLevelXp <= 0 ? "XP MAX" : String.format("XP %.0f/%d", progress.xpIntoLevel(), nextLevelXp);
            lore.add(Component.literal(xp).withStyle(ChatFormatting.GRAY));
        }
        return lore;
    }

    /** Stars in one skill, or the total over all enabled skills when {@code skillType} is null. */
    public static int stars(PlayerSkillProfile profile, SkillType skillType) {
        if (skillType != null) {
            return profile.getPrestige(skillType);
        }
        int total = 0;
        for (SkillType type : SkillConfig.enabledSkills()) {
            total += profile.getPrestige(type);
        }
        return total;
    }

    public static int level(PlayerSkillProfile profile, SkillType skillType) {
        if (skillType != null) {
            return profile.getProgress(skillType).level();
        }
        int total = 0;
        for (SkillType type : SkillConfig.enabledSkills()) {
            total += profile.getProgress(type).level();
        }
        return total;
    }

    public static double totalXp(PlayerSkillProfile profile, SkillType skillType) {
        if (skillType != null) {
            return profile.getProgress(skillType).totalXp();
        }
        double total = 0.0;
        for (SkillType type : SkillConfig.enabledSkills()) {
            total += profile.getProgress(type).totalXp();
        }
        return total;
    }
}
