package jp.foxhound.cobblemonmmoskills.integration;

import java.lang.reflect.Method;
import java.util.function.Consumer;
import jp.foxhound.cobblemonmmoskills.Cobblemonmmoskills;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import jp.foxhound.cobblemonmmoskills.skill.SkillTables;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.server.level.ServerPlayer;

/**
 * Optional link to Cobblemon Economy Plus (API 2+), through reflection so the mod is not needed at runtime.
 * Prize Money raises battle rewards and Bounty Hunter raises capture rewards.
 */
public final class EconomyPlusCompat {
    private static final String API = "com.diamo.cobblemoneconomyplus.api.CobblemonEconomyApi";

    private static boolean available;
    private static Method type;
    private static Method player;
    private static Method amount;
    private static Method setAmount;

    private EconomyPlusCompat() {
    }

    public static void init() {
        try {
            Class<?> api = Class.forName(API);
            Class<?> event = Class.forName("com.diamo.cobblemoneconomyplus.api.RewardEvent");
            type = event.getMethod("type");
            player = event.getMethod("player");
            amount = event.getMethod("amount");
            setAmount = event.getMethod("setAmount", long.class);
            Consumer<Object> listener = EconomyPlusCompat::onReward;
            api.getMethod("onReward", Consumer.class).invoke(null, listener);
            available = true;
            Cobblemonmmoskills.LOGGER.info("Cobblemon Economy Plus found: Prize Money and Bounty Hunter are active");
        } catch (ClassNotFoundException | NoSuchMethodException absent) {
            available = false;
        } catch (Throwable error) {
            available = false;
            Cobblemonmmoskills.LOGGER.warn("Cobblemon Economy Plus is present but its API could not be linked", error);
        }
    }

    public static boolean isAvailable() {
        return available;
    }

    private static void onReward(Object event) {
        try {
            if (!(player.invoke(event) instanceof ServerPlayer rewarded)) {
                return;
            }
            String rewardType = String.valueOf(type.invoke(event));
            SkillManager manager = SkillManager.getInstance();
            double bonusPercent = switch (rewardType) {
                case "WILD_BATTLE", "TRAINER_BATTLE" -> manager.isPassiveEquipped(rewarded, PassiveType.PRIZE_MONEY)
                    ? SkillTables.prizeMoneyBonusPercent(level(manager, rewarded, SkillType.TRAINING))
                    : 0.0;
                case "CAPTURE" -> manager.isPassiveEquipped(rewarded, PassiveType.BOUNTY_HUNTER)
                    ? SkillTables.bountyHunterBonusPercent(level(manager, rewarded, SkillType.CAPTURE))
                    : 0.0;
                default -> 0.0;
            };
            if (bonusPercent <= 0.0) {
                return;
            }
            long base = (long) amount.invoke(event);
            long bonus = Math.round(base * bonusPercent / 100.0);
            if (bonus > 0) {
                setAmount.invoke(event, base + bonus);
            }
        } catch (Throwable error) {
            Cobblemonmmoskills.LOGGER.warn("Could not apply a skill bonus to an Economy Plus reward", error);
        }
    }

    private static int level(SkillManager manager, ServerPlayer player, SkillType skill) {
        return manager.getProfile(player).getProgress(skill).level();
    }
}
