package jp.foxhound.cobblemonmmoskills.gametest;

import java.util.function.Consumer;
import jp.foxhound.cobblemonmmoskills.gui.SkillGuiFactory;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import jp.foxhound.cobblemonmmoskills.skill.AbilityType;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.network.Connection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** The few loader-specific calls the shared game tests need. Each loader has its own copy with the same methods. */
final class GameTestPlatform {
    private GameTestPlatform() {
    }

    static void onEndServerTick(Consumer<MinecraftServer> listener) {
        ServerTickEvents.END_SERVER_TICK.register(listener::accept);
    }

    /** Makes the connection count as a client that has the mods. */
    static void configureConnection(Connection connection) {
        // Fabric sends mod packets to any connection.
    }

    static void openMain(ServerPlayer player) {
        SkillGuiFactory.openMain(player);
    }

    static void openLeaderboard(ServerPlayer player, int tab) {
        SkillGuiFactory.openLeaderboard(player, tab);
    }

    static void openDetail(ServerPlayer player, SkillType skill) {
        SkillGuiFactory.openDetail(player, skill);
    }

    static void openPrestigeConfirm(ServerPlayer player, SkillType skill) {
        SkillGuiFactory.openPrestigeConfirm(player, skill);
    }

    static void openLoadout(ServerPlayer player, SkillType skill) {
        SkillGuiFactory.openLoadout(player, skill);
    }

    static void openPassiveRoadmap(ServerPlayer player, SkillType skill, int page) {
        SkillGuiFactory.openPassiveRoadmap(player, skill, page);
    }

    static void openPassiveRoadmap(ServerPlayer player, PassiveType passive, int page) {
        SkillGuiFactory.openPassiveRoadmap(player, passive, page);
    }

    static void openActiveRoadmap(ServerPlayer player, SkillType skill, int page) {
        SkillGuiFactory.openActiveRoadmap(player, skill, page);
    }

    static void openActiveRoadmap(ServerPlayer player, AbilityType ability, int page) {
        SkillGuiFactory.openActiveRoadmap(player, ability, page);
    }
}
