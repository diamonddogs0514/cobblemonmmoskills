package jp.foxhound.cobblemonmmoskills.gui;

import java.util.ArrayList;
import java.util.List;
import jp.foxhound.cobblemonmmoskills.skill.AbilityActivation;
import jp.foxhound.cobblemonmmoskills.skill.AbilityActivationMode;
import jp.foxhound.cobblemonmmoskills.skill.AbilityType;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.PerkCatalog;
import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import jp.foxhound.cobblemonmmoskills.skill.SkillPerk;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** How one perk looks to one player: name, icon, state and description lines. Shared by every loadout layout. */
public record PerkView(SkillPerk perk, boolean unlocked, boolean equipped, Item icon, Component name, List<Component> details) {

    public boolean passive() {
        return perk instanceof PassiveType;
    }

    public static PerkView of(ServerPlayer player, SkillPerk perk) {
        SkillManager manager = SkillManager.getInstance();
        int level = manager.getProfile(player).getProgress(perk.skillType()).level();
        boolean unlocked = manager.isUnlocked(player, perk);
        boolean equipped = perk instanceof PassiveType passive
            ? manager.isPassiveEquipped(player, passive)
            : manager.getSelectedAbility(player, perk.skillType()) == perk;

        Component name = equipped
            ? Component.literal("✔ ").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                .append(Component.literal(perk.displayName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
            : Component.literal(perk.displayName()).withStyle(unlocked ? (perk instanceof PassiveType ? ChatFormatting.GREEN : ChatFormatting.RED) : ChatFormatting.DARK_GRAY);

        List<Component> details = new ArrayList<>();
        details.add(kindTag(perk));
        if (equipped) {
            details.add(t("loadout.equipped_tag").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
        }
        details.add(PerkCatalog.description(perk).copy().withStyle(ChatFormatting.GRAY));
        if (perk instanceof PassiveType passive) {
            Component value = PerkCatalog.value(passive, level);
            if (value != null) {
                details.add(value.copy().withStyle(ChatFormatting.AQUA));
            }
        } else if (perk instanceof AbilityType ability) {
            details.add((ability.activationMode() == AbilityActivationMode.TIMED
                ? t("active.duration", ability.durationSeconds(level))
                : ability.activationMode() == AbilityActivationMode.NEXT_BATTLE ? t("active.next_battle") : t("active.instant"))
                .withStyle(ChatFormatting.DARK_GRAY));
            details.add(t("active.cooldown", ability.cooldownSeconds()).withStyle(ChatFormatting.DARK_GRAY));
            details.add(AbilityActivation.line(ability.skillType()).copy().withStyle(ChatFormatting.AQUA));
        }
        if (!unlocked) {
            details.add(t("loadout.locked").withStyle(ChatFormatting.RED));
        }
        return new PerkView(perk, unlocked, equipped, unlocked ? PerkCatalog.icon(perk) : Items.BARRIER, name, details);
    }

    public static List<PerkView> passives(ServerPlayer player, SkillType skillType) {
        List<PerkView> views = new ArrayList<>();
        for (PassiveType passive : PerkCatalog.passives(skillType)) {
            views.add(of(player, passive));
        }
        return views;
    }

    public static List<PerkView> actives(ServerPlayer player, SkillType skillType) {
        List<PerkView> views = new ArrayList<>();
        for (AbilityType ability : PerkCatalog.abilities(skillType)) {
            views.add(of(player, ability));
        }
        return views;
    }

    /** What clicking the perk does, as a lore line. */
    public Component clickHint() {
        if (!unlocked) {
            return t("loadout.locked").withStyle(ChatFormatting.RED);
        }
        if (equipped) {
            return t(passive() ? "passive.click_unequip" : "active.click_unequip").withStyle(ChatFormatting.YELLOW);
        }
        return t(passive() ? "passive.click_equip" : "active.click_select").withStyle(ChatFormatting.GREEN);
    }

    /** Equips or unequips the perk (nothing for a locked perk). */
    public static void toggle(ServerPlayer player, SkillPerk perk) {
        SkillManager manager = SkillManager.getInstance();
        if (!manager.isUnlocked(player, perk)) {
            return;
        }
        if (perk instanceof PassiveType passive) {
            if (manager.isPassiveEquipped(player, passive)) {
                manager.unequipPassive(player, passive);
            } else {
                manager.selectPassiveAbility(player, passive);
            }
        } else if (perk instanceof AbilityType ability) {
            if (manager.getSelectedAbility(player, ability.skillType()) == ability) {
                manager.clearActiveAbility(player, ability.skillType());
            } else {
                manager.selectActiveAbility(player, ability);
            }
        }
    }

    public ItemStack stack(boolean withHint) {
        List<Component> lore = new ArrayList<>(details);
        if (withHint && unlocked) {
            lore.add(Component.empty());
            lore.add(clickHint());
        }
        ItemStack stack = ActionMenu.item(icon, name, lore);
        return equipped ? ActionMenu.glow(stack) : stack;
    }

    public static MutableComponent kindTag(SkillPerk perk) {
        return perk instanceof PassiveType
            ? t("lottery.kind.passive").withStyle(ChatFormatting.GREEN)
            : t("lottery.kind.active").withStyle(ChatFormatting.RED);
    }

    static MutableComponent t(String key, Object... args) {
        return Component.translatable("gui.cobblemonmmoskills." + key, args);
    }
}
