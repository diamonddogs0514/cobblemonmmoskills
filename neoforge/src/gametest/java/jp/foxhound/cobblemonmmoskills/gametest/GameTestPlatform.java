package jp.foxhound.cobblemonmmoskills.gametest;

import java.util.function.Consumer;
import jp.foxhound.cobblemonmmoskills.neoforge.gui.NeoForgeSkillGuiFactory;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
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
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ServerTickEvent.Post event) -> listener.accept(event.getServer()));
    }

    /** Makes the connection count as a client that has the mods. */
    static void configureConnection(Connection connection) {
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
    }

    static void openMain(ServerPlayer player) {
        NeoForgeSkillGuiFactory.openMain(player);
    }

    static void openLeaderboard(ServerPlayer player, int tab) {
        NeoForgeSkillGuiFactory.openLeaderboard(player, tab);
    }

    static void openDetail(ServerPlayer player, SkillType skill) {
        NeoForgeSkillGuiFactory.openDetail(player, skill);
    }

    static void openPrestigeConfirm(ServerPlayer player, SkillType skill) {
        NeoForgeSkillGuiFactory.openPrestigeConfirm(player, skill);
    }

    static void openLoadout(ServerPlayer player, SkillType skill) {
        NeoForgeSkillGuiFactory.openLoadout(player, skill);
    }

    static void openPassiveRoadmap(ServerPlayer player, SkillType skill, int page) {
        NeoForgeSkillGuiFactory.openPassiveRoadmap(player, skill, page);
    }

    static void openPassiveRoadmap(ServerPlayer player, PassiveType passive, int page) {
        NeoForgeSkillGuiFactory.openPassiveRoadmap(player, passive, page);
    }

    static void openActiveRoadmap(ServerPlayer player, SkillType skill, int page) {
        NeoForgeSkillGuiFactory.openActiveRoadmap(player, skill, page);
    }

    static void openActiveRoadmap(ServerPlayer player, AbilityType ability, int page) {
        NeoForgeSkillGuiFactory.openActiveRoadmap(player, ability, page);
    }
}
