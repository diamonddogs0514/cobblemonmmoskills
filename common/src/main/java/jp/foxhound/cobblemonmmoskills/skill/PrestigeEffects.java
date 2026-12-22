package jp.foxhound.cobblemonmmoskills.skill;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;

/** The title, sounds, fireworks and messages shown when a skill is prestiged. */
final class PrestigeEffects {
    private PrestigeEffects() {
    }

    static void play(ServerPlayer player, SkillManager.PrestigeResult result) {
        int stars = result.stars();
        PrestigeStyle style = PrestigeStyle.of(stars);
        Component skill = Messages.skill(result.skillType());

        MutableComponent title = Component.literal("PRESTIGE ").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)
            .append(PrestigeStyle.badge(stars));
        Component subtitle = result.ticketGranted()
            ? Messages.of("prestige.subtitle.ticket", skill)
            : Messages.of("prestige.subtitle.complete", skill);
        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
        player.connection.send(new ClientboundSetTitleTextPacket(title));
        player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));

        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
        if (stars >= 10) {
            player.playNotifySound(SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.2F);
        }
        if (stars >= PlayerSkillProfile.MAX_PRESTIGE) {
            player.playNotifySound(SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 0.6F, 1.4F);
        }

        launchFireworks(player, style, stars >= PlayerSkillProfile.MAX_PRESTIGE ? 5 : stars >= 10 ? 3 : 1);

        player.sendSystemMessage(Messages.of("prestige.done", skill, PrestigeStyle.badgeWithTitle(stars)));
        if (result.ticketGranted()) {
            String command = "/mmoskills lottery " + result.skillType().name().toLowerCase();
            player.sendSystemMessage(Messages.of("prestige.ticket", skill, result.ticketsHeld()).copy().withStyle(s -> s
                .withColor(ChatFormatting.GOLD)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(command)))));
        } else {
            player.sendSystemMessage(Messages.of("prestige.all_unlocked", skill));
        }

        MinecraftServer server = player.getServer();
        if (server != null && PrestigeStyle.isMilestone(stars)) {
            server.getPlayerList().broadcastSystemMessage(
                Messages.of("prestige.broadcast", player.getDisplayName(), skill, PrestigeStyle.badgeWithTitle(stars)),
                false
            );
        }
    }

    /** The reveal after a lottery draw: title, sounds and a firework. */
    static void playLotteryWin(ServerPlayer player, SkillPerk perk) {
        Component skill = Messages.skill(perk.skillType());
        player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 50, 15));
        player.connection.send(new ClientboundSetTitleTextPacket(perkName(perk)));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Messages.of("lottery.subtitle", skill, perkKind(perk))));
        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.2F);
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.0F);
        launchFireworks(player, PrestigeStyle.of(Math.max(1, SkillManager.getInstance().getProfile(player).getPrestige(perk.skillType()))), 1);
        player.sendSystemMessage(Messages.of("lottery.won", perkName(perk), perkKind(perk), skill));
    }

    static Component perkName(SkillPerk perk) {
        return Component.literal(perk.displayName()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD);
    }

    static Component perkKind(SkillPerk perk) {
        return Messages.of(perk instanceof PassiveType ? "perk.passive" : "perk.active");
    }

    private static void launchFireworks(ServerPlayer player, PrestigeStyle style, int count) {
        IntList colors = new IntArrayList(style.colors());
        for (int i = 0; i < count; i++) {
            FireworkExplosion.Shape shape = i == 0 ? FireworkExplosion.Shape.STAR : FireworkExplosion.Shape.LARGE_BALL;
            ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
            rocket.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(
                new FireworkExplosion(shape, colors, new IntArrayList(new int[] {0xFFFFFF}), true, true)
            )));
            double offsetX = count == 1 ? 0.0 : (player.getRandom().nextDouble() - 0.5) * 4.0;
            double offsetZ = count == 1 ? 0.0 : (player.getRandom().nextDouble() - 0.5) * 4.0;
            player.serverLevel().addFreshEntity(new FireworkRocketEntity(
                player.serverLevel(), player.getX() + offsetX, player.getY() + 0.5, player.getZ() + offsetZ, rocket
            ));
        }
    }
}
