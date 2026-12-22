package jp.foxhound.cobblemonmmoskills.gui;

import jp.foxhound.cobblemonmmoskills.skill.AbilityType;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import net.minecraft.server.level.ServerPlayer;

/** Lets common code open screens that each loader builds itself (main menu, leaderboard, roadmaps). */
public final class SkillGuiBridge {
    @FunctionalInterface
    public interface MainOpener {
        void open(ServerPlayer player);
    }

    @FunctionalInterface
    public interface LeaderboardOpener {
        void open(ServerPlayer player, int tabIndex);
    }

    @FunctionalInterface
    public interface PassiveRoadmapOpener {
        void open(ServerPlayer player, PassiveType passive, int page);
    }

    @FunctionalInterface
    public interface ActiveRoadmapOpener {
        void open(ServerPlayer player, AbilityType ability, int page);
    }

    private static MainOpener mainOpener;
    private static LeaderboardOpener leaderboardOpener;
    private static PassiveRoadmapOpener passiveRoadmapOpener;
    private static ActiveRoadmapOpener activeRoadmapOpener;

    private SkillGuiBridge() {
    }

    public static void register(MainOpener main, LeaderboardOpener leaderboard) {
        mainOpener = main;
        leaderboardOpener = leaderboard;
    }

    public static void registerRoadmaps(PassiveRoadmapOpener passive, ActiveRoadmapOpener active) {
        passiveRoadmapOpener = passive;
        activeRoadmapOpener = active;
    }

    public static boolean openMain(ServerPlayer player) {
        if (mainOpener == null) {
            return false;
        }
        mainOpener.open(player);
        return true;
    }

    public static boolean openLeaderboard(ServerPlayer player, int tabIndex) {
        if (leaderboardOpener == null) {
            return false;
        }
        leaderboardOpener.open(player, tabIndex);
        return true;
    }

    public static boolean openPassiveRoadmap(ServerPlayer player, PassiveType passive) {
        if (passiveRoadmapOpener == null) {
            return false;
        }
        passiveRoadmapOpener.open(player, passive, 0);
        return true;
    }

    public static boolean openActiveRoadmap(ServerPlayer player, AbilityType ability) {
        if (activeRoadmapOpener == null) {
            return false;
        }
        activeRoadmapOpener.open(player, ability, 0);
        return true;
    }
}
