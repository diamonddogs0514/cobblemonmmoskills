package jp.foxhound.cobblemonmmoskills.skill;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class ActiveAbilityTracker {
    private static final int NEXT_BATTLE_READY_SECONDS = 60;

    private final Map<UUID, EnumMap<AbilityType, AbilityState>> statesByPlayer = new HashMap<>();
    private final Map<UUID, EnumMap<SkillType, Long>> cooldownsByPlayer = new HashMap<>();
    private final Map<UUID, EnumMap<SkillType, AbilityType>> selectedByPlayer = new HashMap<>();
    private final Map<UUID, AbilityType> battleAbilityByPlayer = new HashMap<>();

    public boolean activate(ServerPlayer player, AbilityType ability, int skillLevel) {
        if (skillLevel < ability.unlockLevel()) {
            player.sendSystemMessage(Component.literal(
                ability.displayName() + " unlocks at level " + ability.unlockLevel() + "."
            ));
            return false;
        }

        long tick = currentTick(player.getServer());
        AbilityState state = stateFor(player.getUUID(), ability);
        if (state.lastActivationTick == tick) {
            return false;
        }

        long cooldownUntil = cooldownUntil(player.getUUID(), ability.skillType());
        if (cooldownUntil > tick) {
            long remainingSeconds = (cooldownUntil - tick + 19L) / 20L;
            player.sendSystemMessage(Component.literal(
                ability.skillType().displayName() + " ability cooldown: " + remainingSeconds + "s"
            ));
            return false;
        }

        if (ability.activationMode() == AbilityActivationMode.NEXT_BATTLE) {
            if (state.activeUntilTick > tick) {
                player.sendSystemMessage(Component.literal(ability.displayName() + " is already prepared."));
                return false;
            }
            clearPreparedAbilities(player.getUUID(), ability.skillType());
            state.activeUntilTick = tick + NEXT_BATTLE_READY_SECONDS * 20L;
            state.lastActivationTick = tick;
            player.sendSystemMessage(Component.literal(
                ability.displayName() + " prepared. Start a battle within " + NEXT_BATTLE_READY_SECONDS + "s."
            ));
            return true;
        }

        if (ability.activationMode() == AbilityActivationMode.TIMED && state.activeUntilTick > tick) {
            player.sendSystemMessage(Component.literal(ability.displayName() + " is already active."));
            return false;
        }

        int durationSeconds = ability.durationSeconds(skillLevel);
        state.activeUntilTick = ability.activationMode() == AbilityActivationMode.TIMED
            ? tick + durationSeconds * 20L
            : tick;
        state.lastActivationTick = tick;
        startCooldown(player.getUUID(), ability, tick);

        if (ability.activationMode() == AbilityActivationMode.INSTANT) {
            player.sendSystemMessage(Component.literal(ability.displayName() + " activated."));
        } else {
            player.sendSystemMessage(Component.literal(
                ability.displayName() + " activated for " + durationSeconds + "s."
            ));
        }
        return true;
    }

    public boolean activateSelected(ServerPlayer player, SkillType skillType, int skillLevel) {
        AbilityType selected = selectedAbility(player, skillType, skillLevel);
        return selected != null && activate(player, selected, skillLevel);
    }

    public boolean forceActivate(ServerPlayer player, AbilityType ability, int skillLevel) {
        if (ability.activationMode() != AbilityActivationMode.TIMED) {
            return false;
        }

        long tick = currentTick(player.getServer());
        AbilityState state = stateFor(player.getUUID(), ability);
        state.activeUntilTick = tick + ability.durationSeconds(skillLevel) * 20L;
        state.lastActivationTick = tick;
        return true;
    }

    public boolean selectAbility(ServerPlayer player, AbilityType ability, int skillLevel) {
        if (skillLevel < ability.unlockLevel()) {
            player.sendSystemMessage(Component.literal(
                ability.displayName() + " unlocks at level " + ability.unlockLevel() + "."
            ));
            return false;
        }

        selectedFor(player.getUUID()).put(ability.skillType(), ability);
        player.sendSystemMessage(Component.literal(ability.displayName() + " selected."));
        return true;
    }

    public void setSelectedAbility(UUID playerId, AbilityType ability) {
        selectedFor(playerId).put(ability.skillType(), ability);
    }

    public void clearSelectedAbility(UUID playerId, SkillType skillType) {
        selectedFor(playerId).remove(skillType);
    }

    public AbilityType selectedAbility(ServerPlayer player, SkillType skillType, int skillLevel) {
        AbilityType selected = selectedFor(player.getUUID()).get(skillType);
        if (selected != null && selected.skillType() == skillType && skillLevel >= selected.unlockLevel()) {
            return selected;
        }

        return null;
    }

    public boolean isActive(ServerPlayer player, AbilityType ability) {
        if (ability.activationMode() != AbilityActivationMode.TIMED) {
            return false;
        }
        return stateFor(player.getUUID(), ability).activeUntilTick > currentTick(player.getServer());
    }

    public boolean consumeActive(ServerPlayer player, AbilityType ability) {
        if (!isActive(player, ability)) {
            return false;
        }
        stateFor(player.getUUID(), ability).activeUntilTick = 0L;
        return true;
    }

    public boolean isPrepared(ServerPlayer player, AbilityType ability) {
        return ability.activationMode() == AbilityActivationMode.NEXT_BATTLE
            && stateFor(player.getUUID(), ability).activeUntilTick > currentTick(player.getServer());
    }

    public AbilityType beginBattle(ServerPlayer player) {
        long tick = currentTick(player.getServer());
        AbilityType prepared = null;
        for (AbilityType ability : AbilityType.values()) {
            if (ability.skillType() != SkillType.TRAINING || ability.activationMode() != AbilityActivationMode.NEXT_BATTLE) {
                continue;
            }
            AbilityState state = stateFor(player.getUUID(), ability);
            if (state.activeUntilTick > tick) {
                prepared = ability;
                state.activeUntilTick = 0L;
                startCooldown(player.getUUID(), ability, tick);
                break;
            }
        }

        if (prepared == null) {
            battleAbilityByPlayer.remove(player.getUUID());
        } else {
            battleAbilityByPlayer.put(player.getUUID(), prepared);
            player.sendSystemMessage(Component.literal(prepared.displayName() + " applied to this battle."));
        }
        return prepared;
    }

    public boolean isBattleAbilityActive(ServerPlayer player, AbilityType ability) {
        return battleAbilityByPlayer.get(player.getUUID()) == ability;
    }

    public void endBattle(UUID playerId) {
        battleAbilityByPlayer.remove(playerId);
    }

    public void cleanupBattleAbilities(Predicate<UUID> isPlayerInBattle) {
        battleAbilityByPlayer.keySet().removeIf(playerId -> !isPlayerInBattle.test(playerId));
    }

    public long remainingActiveSeconds(ServerPlayer player, AbilityType ability) {
        AbilityState state = stateFor(player.getUUID(), ability);
        long remainingTicks = state.activeUntilTick - currentTick(player.getServer());
        return remainingTicks <= 0 ? 0L : (remainingTicks + 19L) / 20L;
    }

    public long remainingCooldownSeconds(ServerPlayer player, AbilityType ability) {
        long remainingTicks = cooldownUntil(player.getUUID(), ability.skillType()) - currentTick(player.getServer());
        return remainingTicks <= 0 ? 0L : (remainingTicks + 19L) / 20L;
    }

    public void tick(MinecraftServer server) {
        long tick = currentTick(server);
        Iterator<Map.Entry<UUID, EnumMap<AbilityType, AbilityState>>> iterator = statesByPlayer.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, EnumMap<AbilityType, AbilityState>> entry = iterator.next();
            entry.getValue().values().removeIf(state -> state.activeUntilTick <= tick && state.lastActivationTick < tick);
            if (entry.getValue().isEmpty()) {
                iterator.remove();
            }
        }

        cooldownsByPlayer.values().forEach(map -> map.entrySet().removeIf(entry -> entry.getValue() <= tick));
        cooldownsByPlayer.entrySet().removeIf(entry -> entry.getValue().isEmpty());
    }

    private void startCooldown(UUID playerId, AbilityType ability, long tick) {
        cooldownFor(playerId).put(ability.skillType(), tick + ability.cooldownSeconds() * 20L);
    }

    private void clearPreparedAbilities(UUID playerId, SkillType skillType) {
        EnumMap<AbilityType, AbilityState> states = statesByPlayer.get(playerId);
        if (states == null) {
            return;
        }
        states.forEach((ability, state) -> {
            if (ability.skillType() == skillType && ability.activationMode() == AbilityActivationMode.NEXT_BATTLE) {
                state.activeUntilTick = 0L;
            }
        });
    }

    private long cooldownUntil(UUID playerId, SkillType skillType) {
        EnumMap<SkillType, Long> cooldowns = cooldownsByPlayer.get(playerId);
        return cooldowns == null ? 0L : cooldowns.getOrDefault(skillType, 0L);
    }

    private EnumMap<SkillType, Long> cooldownFor(UUID playerId) {
        return cooldownsByPlayer.computeIfAbsent(playerId, ignored -> new EnumMap<>(SkillType.class));
    }

    private EnumMap<SkillType, AbilityType> selectedFor(UUID playerId) {
        return selectedByPlayer.computeIfAbsent(playerId, ignored -> new EnumMap<>(SkillType.class));
    }

    private AbilityState stateFor(UUID playerId, AbilityType ability) {
        return statesByPlayer
            .computeIfAbsent(playerId, ignored -> new EnumMap<>(AbilityType.class))
            .computeIfAbsent(ability, ignored -> new AbilityState());
    }

    private long currentTick(MinecraftServer server) {
        return server == null ? 0L : server.getTickCount();
    }

    private static final class AbilityState {
        private long activeUntilTick;
        private long lastActivationTick;
    }
}
