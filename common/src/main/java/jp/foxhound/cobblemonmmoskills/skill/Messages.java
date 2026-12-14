package jp.foxhound.cobblemonmmoskills.skill;

import net.minecraft.network.chat.Component;

/** Translatable player-facing messages under the {@code message.cobblemonmmoskills.} lang prefix. */
public final class Messages {
    private Messages() {
    }

    public static Component of(String key, Object... args) {
        return Component.translatable("message.cobblemonmmoskills." + key, args);
    }

    public static Component skill(SkillType skillType) {
        return Component.translatable(skillType.translationKey());
    }
}
