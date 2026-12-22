package jp.foxhound.cobblemonmmoskills.integration;

import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.battles.model.actor.EntityBackedBattleActor;
import java.lang.reflect.Method;
import java.util.UUID;
import java.util.function.Consumer;
import jp.foxhound.cobblemonmmoskills.Cobblemonmmoskills;
import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import jp.foxhound.cobblemonmmoskills.skill.SkillTables;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Optional link to Cobblemon Battle Plus, through reflection so the mod is not needed at runtime. Facility battles
 * (Battle Factory / Tower / Rogue) give no Training XP, Trainer NPC wins give bonus XP, and Facility Ace may add
 * Battle Points.
 */
public final class BattlePlusCompat {
    private static final String API = "jp.foxhound.cobblemonbattleplus.api.BattlePlusApi";
    private static final String NPC_API = "jp.foxhound.cobblemonbattleplus.api.TrainerNpcApi";

    private static boolean available;
    private static Method isBattlePlusBattle;
    private static Method isTrainerNpc;
    private static Method addBattlePoints;
    private static Method resultPlayerId;
    private static Method resultPlayerWon;
    private static MinecraftServer server;

    private BattlePlusCompat() {
    }

    public static void init() {
        try {
            Class<?> api = Class.forName(API);
            Class<?> npcApi = Class.forName(NPC_API);
            Class<?> result = Class.forName("jp.foxhound.cobblemonbattleplus.api.TrainerNpcBattleResult");
            isBattlePlusBattle = api.getMethod("isBattlePlusBattle", UUID.class);
            addBattlePoints = api.getMethod("addBattlePoints", MinecraftServer.class, UUID.class, int.class, String.class);
            isTrainerNpc = npcApi.getMethod("isTrainerNpc", Entity.class);
            resultPlayerId = result.getMethod("playerId");
            resultPlayerWon = result.getMethod("playerWon");
            Consumer<Object> listener = BattlePlusCompat::onTrainerBattleEnd;
            npcApi.getMethod("onBattleEnd", Consumer.class).invoke(null, listener);
            available = true;
            Cobblemonmmoskills.LOGGER.info("Cobblemon Battle Plus found: facility and Trainer NPC battles are linked to Training");
        } catch (ClassNotFoundException absent) {
            available = false;
        } catch (Throwable error) {
            available = false;
            Cobblemonmmoskills.LOGGER.warn("Cobblemon Battle Plus is present but its API could not be linked", error);
        }
    }

    public static boolean isAvailable() {
        return available;
    }

    /** Remembers the server so Trainer NPC results (which carry only player ids) can find the player. */
    public static void setServer(MinecraftServer current) {
        server = current;
    }

    /** A Battle Plus battle against no Trainer NPC: Battle Factory, Tower or Rogue. */
    public static boolean isFacilityBattle(PokemonBattle battle) {
        if (!available) {
            return false;
        }
        try {
            if (!(boolean) isBattlePlusBattle.invoke(null, battle.getBattleId())) {
                return false;
            }
            return !hasTrainerNpc(battle);
        } catch (Throwable error) {
            return false;
        }
    }

    /** Whether an opponent is a Battle Plus Trainer NPC. */
    public static boolean hasTrainerNpc(PokemonBattle battle) {
        if (!available) {
            return false;
        }
        try {
            for (BattleActor actor : battle.getActors()) {
                if (actor instanceof EntityBackedBattleActor<?> backed
                    && backed.getEntity() != null
                    && (boolean) isTrainerNpc.invoke(null, backed.getEntity())) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
            return false;
        }
        return false;
    }

    public static void addBattlePoints(ServerPlayer player, int amount) {
        if (!available || amount <= 0) {
            return;
        }
        try {
            addBattlePoints.invoke(null, player.getServer(), player.getUUID(), amount, "cobblemonmmoskills:facility_ace");
        } catch (Throwable error) {
            Cobblemonmmoskills.LOGGER.warn("Could not add Battle Points", error);
        }
    }

    private static void onTrainerBattleEnd(Object result) {
        try {
            if (server == null || !(boolean) resultPlayerWon.invoke(result)) {
                return;
            }
            ServerPlayer player = server.getPlayerList().getPlayer((UUID) resultPlayerId.invoke(result));
            if (player != null) {
                SkillManager.getInstance().awardSkillXp(player, SkillType.TRAINING, SkillTables.trainingTrainerNpcBonusXp());
            }
        } catch (Throwable error) {
            Cobblemonmmoskills.LOGGER.warn("Could not read a Trainer NPC battle result", error);
        }
    }
}
