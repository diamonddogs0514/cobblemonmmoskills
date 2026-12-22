package jp.foxhound.cobblemonmmoskills.gametest;

import jp.foxhound.cobblemonmmoskills.skill.*;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Shared setup for the GameTests: a survival mock player and perk helpers. */
final class TestSupport {
    /** An empty 8x8x8 structure, shipped with the tests so both loaders use the same one. */
    static final String EMPTY = "cobblemonmmoskills_gametest:empty";

    private TestSupport() {
    }

    static SkillManager manager() {
        return SkillManager.getInstance();
    }

    /**
     * Joins a player the way a real login does, over an in-memory connection. Not makeMockServerPlayerInLevel(): that
     * player always claims to be in creative mode, and NeoForge refuses to send it mod packets.
     */
    private static ServerPlayer connect(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-player"), false);
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        GameTestPlatform.configureConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }

    /** A survival mock player standing at a position relative to the test, looking along yaw/pitch. */
    static ServerPlayer player(GameTestHelper helper, double x, double y, double z, float yaw, float pitch) {
        ServerPlayer player = connect(helper);
        player.setGameMode(GameType.SURVIVAL);
        Vec3 pos = helper.absoluteVec(new Vec3(x, y, z));
        player.moveTo(pos.x, pos.y, pos.z, yaw, pitch);
        player.setYHeadRot(yaw);
        return player;
    }

    static ServerPlayer player(GameTestHelper helper) {
        return player(helper, 1.5, 1.0, 1.5, 0.0F, 0.0F);
    }

    static PlayerSkillProfile profile(ServerPlayer player) {
        return manager().getProfile(player);
    }

    static void setLevel(ServerPlayer player, SkillType skill, int level) {
        profile(player).getProgress(skill).setLevel(level);
    }

    /** Unlocks the perk (as a prestige would) and equips or selects it. */
    static void equip(GameTestHelper helper, ServerPlayer player, SkillPerk perk) {
        profile(player).unlock(perk);
        boolean ok = perk instanceof PassiveType passive
            ? manager().selectPassiveAbility(player, passive)
            : manager().selectActiveAbility(player, (AbilityType) perk);
        helper.assertTrue(ok, "could not equip " + perk);
    }

    /** Equips and activates an ability through the normal activation path. */
    static void activate(GameTestHelper helper, ServerPlayer player, AbilityType ability) {
        equip(helper, player, ability);
        helper.assertTrue(manager().activateSelectedAbility(player, ability.skillType()), ability + " did not activate");
    }

    static void floor(GameTestHelper helper) {
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
            }
        }
    }

    static double totalXp(ServerPlayer player, SkillType skill) {
        return profile(player).getProgress(skill).totalXp();
    }

    static List<ItemEntity> itemsNear(GameTestHelper helper, BlockPos relative, double radius) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(relative)).inflate(radius));
    }

    static int countItems(GameTestHelper helper, BlockPos relative, double radius, Item item) {
        return itemsNear(helper, relative, radius).stream()
            .filter(entity -> entity.getItem().is(item))
            .mapToInt(entity -> entity.getItem().getCount())
            .sum();
    }

    static int countInInventory(ServerPlayer player, Item item) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(item)) {
                count += player.getInventory().getItem(slot).getCount();
            }
        }
        return count;
    }
}
