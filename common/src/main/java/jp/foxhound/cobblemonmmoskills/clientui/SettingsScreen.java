package jp.foxhound.cobblemonmmoskills.clientui;

import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.Action;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.ShowTree;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** The player's own settings. They are saved with their skill data, so they follow them to any computer. */
public final class SettingsScreen extends PokedexScreen {
    private static final int ROW_HEIGHT = 58;
    private static final int SWITCH_WIDTH = 30;

    SettingsScreen(ShowTree data) {
        super(Component.translatable("gui.cobblemonmmoskills.title.settings"), data);
    }

    @Override
    protected void init() {
        super.init();
        addBackButton(0, 1);
    }

    private int rowX() {
        return displayLeft() + 8;
    }

    private int rowY() {
        return displayTop() + 10;
    }

    private int rowWidth() {
        return displayRight() - displayLeft() - 16;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        boolean on = data.levelUpTitle();
        boolean hover = inside(mouseX, mouseY, rowX(), rowY(), rowWidth(), ROW_HEIGHT);
        card(graphics, rowX(), rowY(), rowWidth(), ROW_HEIGHT, hover ? WHITE : CARD_EDGE, hover ? CARD_HOVER : CARD);

        int switchX = rowX() + rowWidth() - SWITCH_WIDTH - 8;
        Component state = Component.translatable(on ? "gui.cobblemonmmoskills.settings.on" : "gui.cobblemonmmoskills.settings.off");
        int stateX = switchX - 6 - font.width(state);
        text(graphics, Component.translatable("gui.cobblemonmmoskills.settings.level_up_title"), rowX() + 8, rowY() + 9, stateX - rowX() - 14, WHITE);
        graphics.drawString(font, state, stateX, rowY() + 9, on ? GREEN : TEXT_DIM);
        paragraph(graphics, Component.translatable("gui.cobblemonmmoskills.settings.level_up_title.desc"),
            rowX() + 8, rowY() + 25, rowWidth() - 16, TEXT_DIM);

        // A switch with a Poke Ball as its knob.
        rounded(graphics, switchX, rowY() + 7, SWITCH_WIDTH, 12, 3, OUTLINE);
        rounded(graphics, switchX + 1, rowY() + 8, SWITCH_WIDTH - 2, 10, 3, on ? BUTTON_GREEN : 0xFF4A546B);
        ball(graphics, on ? switchX + SWITCH_WIDTH - 7 : switchX + 6, rowY() + 13, 7, on ? BALL_RED : 0xFF8796B4, BALL_WHITE);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && inside(mouseX, mouseY, rowX(), rowY(), rowWidth(), ROW_HEIGHT)) {
            clickSound();
            send(Action.LEVEL_UP_TITLE, "", String.valueOf(!data.levelUpTitle()));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
