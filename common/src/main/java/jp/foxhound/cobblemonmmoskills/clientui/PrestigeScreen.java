package jp.foxhound.cobblemonmmoskills.clientui;

import com.cobblemon.mod.common.CobblemonSounds;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.Action;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.ShowTree;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.Skill;
import jp.foxhound.cobblemonmmoskills.skill.PrestigeStyle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Asks before a prestige, like an evolution: the skill now, an arrow, and what it becomes. */
public final class PrestigeScreen extends PokedexScreen {
    private int age;

    PrestigeScreen(ShowTree data) {
        super(Component.translatable("gui.cobblemonmmoskills.title.prestige",
            data.skills().stream().filter(skill -> skill.id().equals(data.selected())).findFirst().orElseThrow().name()), data);
        sound(CobblemonSounds.EVOLUTION_NOTIFICATION, 1.0F);
    }

    @Override
    protected void init() {
        super.init();
        addBackButton(0, 2);
        addButton(1, 2, Component.translatable("gui.cobblemonmmoskills.prestige.confirm"), BUTTON_ORANGE, selected().canPrestige(),
            Component.translatable("gui.cobblemonmmoskills.prestige.confirm_desc"), () -> {
                send(Action.PRESTIGE, "", "");
                // Close, so the title and fireworks are in view.
                super.onClose();
            });
    }

    @Override
    public void tick() {
        super.tick();
        age++;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        Skill skill = selected();
        int centerX = (displayLeft() + displayRight()) / 2;
        int y = displayTop() + 40;
        int now = centerX - 62;
        int next = centerX + 62;

        circle(graphics, now, y, 25, 0x30FFFFFF);
        bigItem(graphics, icon(skill.icon(), skill.glows()), now, y, 2.0F);
        float pulse = 0.5F + 0.5F * Mth.sin((age + partialTick) * 0.15F);
        circle(graphics, next, y, 27 + Math.round(pulse * 3.0F), 0x30FFE27A);
        circle(graphics, next, y, 25, 0x60FFE27A);
        bigItem(graphics, icon(skill.icon(), true), next, y, 2.0F);
        for (int i = 0; i < 3; i++) {
            boolean lit = age / 5 % 3 == i;
            int x = centerX - 16 + i * 12;
            for (int row = 0; row < 7; row++) {
                int offset = 6 - Math.abs(row - 3) * 2;
                graphics.fill(x + offset, y - 3 + row, x + offset + 3, y - 2 + row, lit ? GOLD : CARD_EDGE);
            }
        }

        int stars = skill.stars();
        Component before = stars <= 0 ? Component.translatable("gui.cobblemonmmoskills.prestige.none") : PrestigeStyle.badgeWithTitle(stars);
        graphics.drawCenteredString(font, before, now, y + 30, TEXT_DIM);
        graphics.drawCenteredString(font, PrestigeStyle.badgeWithTitle(stars + 1), next, y + 30, WHITE);

        int x = displayLeft() + 10;
        int lineY = y + 46;
        card(graphics, x - 4, lineY, displayRight() - displayLeft() - 12, displayBottom() - lineY - 5, CARD_EDGE, CARD);
        lineY += 6;
        for (Component line : data.prestigeInfo()) {
            lineY = paragraph(graphics, line, x + 2, lineY, displayRight() - x - 14, WHITE) + 2;
        }
        paragraph(graphics, Component.translatable("gui.cobblemonmmoskills.prestige.confirm_desc"), x + 2, lineY, displayRight() - x - 14, TEXT_DIM);
    }
}
