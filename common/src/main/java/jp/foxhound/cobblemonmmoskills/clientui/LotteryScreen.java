package jp.foxhound.cobblemonmmoskills.clientui;

import com.mojang.math.Axis;
import java.util.List;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.Action;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.DrawResult;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.Perk;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.ShowTree;
import jp.foxhound.cobblemonmmoskills.skill.PerkCatalog;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * The prestige lottery as a catch: the ball shakes three times and opens. The server has already drawn and saved the
 * perk when the ball starts to shake; it only announces it once the ball is open or the screen is closed.
 */
public final class LotteryScreen extends PokedexScreen {
    private static final int SHAKE_TICKS = 22;
    private static final int SHAKES = 3;
    private static final int OPEN_AT = SHAKE_TICKS * SHAKES + 6;
    private static final int PRIZE_STEP = 20;

    /** What can still be won. Kept as it was during the animation, so the list does not give the result away. */
    private List<Perk> prizes;
    private Perk won;
    /** Ticks since the draw, or -1 before one. */
    private int age = -1;
    private boolean waiting;

    LotteryScreen(ShowTree data) {
        super(Component.translatable("gui.cobblemonmmoskills.title.lottery", nameOf(data)), data);
        prizes = locked();
    }

    private static Component nameOf(ShowTree data) {
        return data.skills().stream().filter(skill -> skill.id().equals(data.selected())).findFirst().orElseThrow().name();
    }

    private List<Perk> locked() {
        return data.perks().stream().filter(perk -> !perk.unlocked()).toList();
    }

    /** The server's answer to a draw. */
    public static void reveal(DrawResult result) {
        if (Minecraft.getInstance().screen instanceof LotteryScreen screen) {
            for (Perk perk : screen.prizes) {
                if (perk.id().equals(result.perk())) {
                    screen.won = perk;
                    screen.age = 0;
                    screen.waiting = false;
                    screen.rebuildWidgets();
                    return;
                }
            }
        }
        // The screen was closed before the answer came.
        sendFor(jp.foxhound.cobblemonmmoskills.skill.SkillType.values()[0].name(), Action.DRAW_SEEN, "", "");
    }

    private boolean shaking() {
        return age >= 0 && age < OPEN_AT;
    }

    @Override
    protected void refreshed() {
        waiting = false;
        if (!shaking()) {
            prizes = locked();
        }
    }

    @Override
    protected void init() {
        super.init();
        addBackButton(0, 2);
        int tickets = selected().tickets();
        boolean empty = locked().isEmpty();
        Component label = shaking() ? Component.translatable("gui.cobblemonmmoskills.lottery.spinning")
            : empty ? Component.translatable("gui.cobblemonmmoskills.lottery.pool_empty")
            : tickets <= 0 ? Component.translatable("gui.cobblemonmmoskills.lottery.no_ticket", plainName(data.selected()))
            : Component.translatable(won == null ? "gui.cobblemonmmoskills.lottery.draw" : "gui.cobblemonmmoskills.lottery.draw_again");
        addButton(1, 2, label, BUTTON_RED, !shaking() && !waiting && !empty && tickets > 0, null, this::draw);
    }

    private void draw() {
        waiting = true;
        prizes = locked();
        send(Action.DRAW, "", "");
        rebuildWidgets();
    }

    @Override
    public void tick() {
        super.tick();
        if (age < 0) {
            return;
        }
        if (shaking() && age % SHAKE_TICKS == 4 && age < SHAKE_TICKS * SHAKES) {
            sound("poke_ball.shake", 1.0F);
        }
        age++;
        if (age == OPEN_AT) {
            sound("poke_ball.capture_succeeded", 1.0F);
            send(Action.DRAW_SEEN, "", "");
            prizes = locked();
            rebuildWidgets();
        }
    }

    @Override
    public void removed() {
        if (shaking()) {
            age = OPEN_AT;
            send(Action.DRAW_SEEN, "", "");
        }
        super.removed();
    }

    // ---- Drawing ----

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int centerX = (displayLeft() + displayRight()) / 2;
        int centerY = displayTop() + 66;
        int type = typeColor(data.selected());

        // The ticket counter, then the stage the ball stands on.
        Component tickets = Component.translatable("gui.cobblemonmmoskills.lottery.ticket_count", plainName(data.selected()), selected().tickets());
        card(graphics, displayLeft() + 5, displayTop() + 5, font.width(tickets) + 10, 14, GOLD, CARD);
        graphics.drawString(font, tickets, displayLeft() + 10, displayTop() + 8, GOLD);
        for (int i = 0; i < 6; i++) {
            int half = 58 - i * 4;
            graphics.fill(centerX - half, centerY + 30 + i, centerX + half, centerY + 31 + i, shade(type, 1.0F - i * 0.12F));
        }

        float time = age < 0 ? 0.0F : age + partialTick;
        if (age >= OPEN_AT) {
            drawPrize(graphics, centerX, centerY, time - OPEN_AT);
        } else {
            drawBall(graphics, centerX, centerY, time);
        }
        drawPrizes(graphics, mouseX, mouseY);
    }

    private void drawBall(GuiGraphics graphics, int centerX, int centerY, float time) {
        float inShake = time % SHAKE_TICKS;
        float angle = 0.0F;
        if (shaking() && time < SHAKE_TICKS * SHAKES && inShake > 3.0F && inShake < 15.0F) {
            angle = Mth.sin((inShake - 3.0F) / 12.0F * Mth.TWO_PI) * 24.0F;
        }
        graphics.pose().pushPose();
        // The ball rolls on its lowest point.
        graphics.pose().translate(centerX + angle * 0.35F, centerY + 32.0F, 0.0F);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(angle));
        ball(graphics, 0, -30, 28, BALL_RED, BALL_WHITE);
        graphics.fill(-15, -50, -9, -47, 0x90FFFFFF);
        graphics.fill(-18, -47, -14, -43, 0x90FFFFFF);
        graphics.pose().popPose();
        if (age < 0) {
            graphics.drawCenteredString(font, Component.translatable("gui.cobblemonmmoskills.lottery.whos_inside"), centerX, centerY + 40, TEXT);
        } else {
            int shake = Math.min(SHAKES, (int) (time / SHAKE_TICKS) + 1);
            graphics.drawCenteredString(font, ". ".repeat(shake).trim(), centerX, centerY + 40, TEXT);
        }
    }

    private void drawPrize(GuiGraphics graphics, int centerX, int centerY, float time) {
        // Rays, a flash that fades, then the perk popping up between the halves of the ball.
        for (int i = 0; i < 12; i++) {
            graphics.pose().pushPose();
            graphics.pose().translate(centerX, centerY, 0.0F);
            graphics.pose().mulPose(Axis.ZP.rotationDegrees(i * 30.0F + time * 1.5F));
            graphics.fill(20, -1, 20 + (int) Math.min(26.0F, time * 4.0F), 1, 0x70FFE680);
            graphics.pose().popPose();
        }
        circle(graphics, centerX, centerY, 22, OUTLINE);
        circle(graphics, centerX, centerY, 21, 0xFFFFF2B8);
        circle(graphics, centerX, centerY, 18, 0xFF2E4170);
        float grow = Math.min(1.0F, time / 6.0F);
        bigItem(graphics, new ItemStack(PerkCatalog.icon(perkType(won))), centerX, centerY, 0.2F + 1.8F * grow);
        int flash = (int) (Math.max(0.0F, 1.0F - time / 10.0F) * 255.0F);
        if (flash > 8) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 300.0F);
            circle(graphics, centerX, centerY, 24 + (int) (time * 3.0F), flash << 24 | 0xFFFFFF);
            graphics.pose().popPose();
        }
        graphics.drawCenteredString(font, Component.translatable("gui.cobblemonmmoskills.lottery.got",
            won.name().copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)), centerX, centerY + 40, WHITE);
        Component description = PerkCatalog.description(perkType(won));
        int y = centerY + 52;
        for (var line : font.split(description, displayRight() - displayLeft() - 20)) {
            graphics.drawCenteredString(font, line, centerX, y, TEXT_DIM);
            y += 10;
        }
    }

    /** Everything that can still come out, as a row along the bottom. */
    private void drawPrizes(GuiGraphics graphics, int mouseX, int mouseY) {
        int y = displayBottom() - 36;
        Component label = prizes.isEmpty() ? Component.translatable("gui.cobblemonmmoskills.lottery.pool_empty")
            : Component.translatable("gui.cobblemonmmoskills.lottery.prizes", prizes.size());
        graphics.drawString(font, label, displayLeft() + 6, y, GOLD);
        for (int i = 0; i < prizes.size(); i++) {
            int x = displayLeft() + 6 + i * PRIZE_STEP;
            card(graphics, x, y + 11, 18, 18, CARD_EDGE, CARD);
            graphics.renderItem(new ItemStack(PerkCatalog.icon(perkType(prizes.get(i)))), x + 1, y + 12);
        }
        for (int i = 0; i < prizes.size(); i++) {
            if (inside(mouseX, mouseY, displayLeft() + 6 + i * PRIZE_STEP, y + 11, 18, 18)) {
                Perk prize = prizes.get(i);
                tooltip(graphics, List.of(prize.name().copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.translatable(prize.passive() ? "gui.cobblemonmmoskills.lottery.kind.passive" : "gui.cobblemonmmoskills.lottery.kind.active")
                        .withStyle(prize.passive() ? ChatFormatting.GREEN : ChatFormatting.RED),
                    PerkCatalog.description(perkType(prize)).copy().withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
            }
        }
    }
}
