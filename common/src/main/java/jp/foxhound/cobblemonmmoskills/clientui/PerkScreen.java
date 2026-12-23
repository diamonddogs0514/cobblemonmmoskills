package jp.foxhound.cobblemonmmoskills.clientui;

import com.cobblemon.mod.common.CobblemonSounds;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.Action;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.Perk;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.ShowTree;
import jp.foxhound.cobblemonmmoskills.skill.PerkCatalog;
import jp.foxhound.cobblemonmmoskills.skill.SkillPerk;
import jp.foxhound.cobblemonmmoskills.skill.SkillProgress;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** One perk like a Pokedex entry: picture and description on the left, its strength at every fifth level on the right. */
public final class PerkScreen extends PokedexScreen {
    private static final int LEVEL_STEP = 5;
    private static final int ROW_HEIGHT = 15;
    private static final int LEFT_WIDTH = 124;

    private Perk perk;
    /** The first level row shown. */
    private int scroll;
    private boolean draggingBar;

    PerkScreen(ShowTree data, Perk perk) {
        super(Component.translatable("gui.cobblemonmmoskills.title.perk", perk.name()), data);
        this.perk = perk;
        // Start with the current level near the top.
        this.scroll = selected().level() / LEVEL_STEP - 2;
    }

    @Override
    protected void refreshed() {
        for (Perk updated : data.perks()) {
            if (updated.id().equals(perk.id())) {
                perk = updated;
            }
        }
    }

    @Override
    protected void init() {
        super.init();
        scrollTo(scroll);
        addBackButton(0, 2);
        if (perk.unlocked()) {
            addButton(1, 2, Component.translatable(perk.equipped() ? "gui.cobblemonmmoskills.perk.unequip" : "gui.cobblemonmmoskills.perk.equip"),
                perk.equipped() ? BUTTON_ORANGE : BUTTON_GREEN, true, null, this::toggle);
        } else {
            addButton(1, 2, Component.translatable("gui.cobblemonmmoskills.perk.to_lottery"), BUTTON_GREEN, true, null,
                () -> Minecraft.getInstance().setScreen(new LotteryScreen(data)));
        }
    }

    private void toggle() {
        if (SkillTreeScreen.needsSwap(data, perk)) {
            Minecraft.getInstance().setScreen(new SkillTreeScreen(data, perk));
            return;
        }
        sound(perk.equipped() ? CobblemonSounds.PC_GRAB : CobblemonSounds.PC_DROP, 1.0F);
        send(Action.TOGGLE, perk.id(), "");
    }

    // ---- The list: level 0, 5, 10, ... ----

    private static int rowCount() {
        return SkillProgress.MAX_LEVEL / LEVEL_STEP + 1;
    }

    private int visibleRows() {
        return (listBottom() - listTop()) / ROW_HEIGHT;
    }

    private void scrollTo(int row) {
        scroll = Mth.clamp(row, 0, Math.max(0, rowCount() - visibleRows()));
    }

    private int listLeft() {
        return displayLeft() + LEFT_WIDTH + 8;
    }

    private int listRight() {
        return displayRight() - 10;
    }

    private int listTop() {
        return displayTop() + 18;
    }

    private int listBottom() {
        return displayBottom() - 3;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        drawEntry(graphics);

        SkillPerk type = perkType(perk);
        int level = selected().level();
        graphics.drawString(font, Component.translatable("gui.cobblemonmmoskills.perk.by_level"), listLeft(), displayTop() + 6, GOLD);
        if (PerkCatalog.levelValue(type, 0) == null) {
            paragraph(graphics, Component.translatable("gui.cobblemonmmoskills.perk.same_at_every_level"), listLeft(), listTop() + 4,
                listRight() - listLeft(), TEXT_DIM);
            return;
        }
        for (int i = 0; i < visibleRows() && scroll + i < rowCount(); i++) {
            int rowLevel = (scroll + i) * LEVEL_STEP;
            boolean reached = level >= rowLevel;
            boolean current = reached && level < rowLevel + LEVEL_STEP;
            int y = listTop() + i * ROW_HEIGHT;
            card(graphics, listLeft(), y, listRight() - listLeft(), ROW_HEIGHT - 1, current ? GOLD : CARD_EDGE,
                current ? shade(typeColor(data.selected()), 0.7F) : reached ? 0xFF24504A : CARD);
            graphics.drawString(font, "Lv." + rowLevel, listLeft() + 4, y + 3, current ? GOLD : reached ? GREEN : TEXT_DIM);
            int valueX = listLeft() + 48;
            text(graphics, PerkCatalog.levelValue(type, rowLevel), valueX, y + 3, listRight() - valueX - 3, reached ? WHITE : TEXT_DIM);
        }

        int trackHeight = listBottom() - listTop();
        graphics.fill(listRight() + 3, listTop(), listRight() + 7, listBottom(), OUTLINE);
        int knob = Math.max(12, trackHeight * visibleRows() / rowCount());
        int knobY = listTop() + (trackHeight - knob) * scroll / Math.max(1, rowCount() - visibleRows());
        graphics.fill(listRight() + 3, knobY, listRight() + 7, knobY + knob, BALL_RED);
        graphics.fill(listRight() + 3, knobY, listRight() + 4, knobY + knob, 0xFFFF8A8C);

        if (inside(mouseX, mouseY, listLeft(), listTop(), listRight() - listLeft(), visibleRows() * ROW_HEIGHT)) {
            int rowLevel = (scroll + (mouseY - listTop()) / ROW_HEIGHT) * LEVEL_STEP;
            Component value = PerkCatalog.levelValue(type, rowLevel);
            if (rowLevel <= SkillProgress.MAX_LEVEL && font.width(value) > listRight() - listLeft() - 51) {
                tooltip(graphics, java.util.List.of(Component.literal("Lv." + rowLevel), value), mouseX, mouseY);
            }
        }
    }

    private void drawEntry(GuiGraphics graphics) {
        int x = displayLeft() + 4;
        int y = displayTop() + 4;
        int type = typeColor(data.selected());
        card(graphics, x, y, LEFT_WIDTH, displayBottom() - displayTop() - 8, shade(type, 1.2F), 0xFF1D2A4A);

        // The picture, on a stage in the skill's type colour.
        graphics.fillGradient(x + 1, y + 1, x + LEFT_WIDTH - 1, y + 50, shade(type, 0.9F), shade(type, 0.45F));
        int centerX = x + LEFT_WIDTH / 2;
        circle(graphics, centerX, y + 26, 21, 0x40FFFFFF);
        circle(graphics, centerX, y + 26, 17, 0x60101830);
        bigItem(graphics, new net.minecraft.world.item.ItemStack(perk.unlocked()
            ? PerkCatalog.icon(perkType(perk)) : BuiltInRegistries.ITEM.get(perk.icon())), centerX, y + 26, 2.0F);

        text(graphics, perk.name().copy().withStyle(ChatFormatting.BOLD), x + 5, y + 54, LEFT_WIDTH - 10, perk.unlocked() ? GOLD : TEXT_DIM);
        int lineY = y + 66;
        int bottom = displayBottom() - 6;
        for (Component line : perk.details()) {
            if (lineY + 9 > bottom) {
                break;
            }
            graphics.enableScissor(x, y, x + LEFT_WIDTH, bottom);
            lineY = paragraph(graphics, line, x + 5, lineY, LEFT_WIDTH - 10, WHITE) + 1;
            graphics.disableScissor();
        }
    }

    // ---- Input ----

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scrollTo(scroll - (int) Math.signum(scrollY) * 3);
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && inside(mouseX, mouseY, listRight() + 1, listTop(), 9, listBottom() - listTop())) {
            draggingBar = true;
            dragBar(mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingBar) {
            dragBar(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingBar = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void dragBar(double mouseY) {
        double position = (mouseY - listTop()) / (listBottom() - listTop());
        scrollTo((int) Math.round(position * (rowCount() - visibleRows())));
    }
}
