package jp.foxhound.cobblemonmmoskills.clientui;

import dev.architectury.networking.NetworkManager;
import java.util.ArrayList;
import java.util.List;
import jp.foxhound.cobblemonmmoskills.network.LoadoutNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/**
 * Prototype of a custom loadout screen: perk cards in two sections, the equipped ones framed in green, details in the
 * tooltip. Everything it shows comes from the server; a click only asks the server to equip or unequip.
 */
public final class LoadoutScreen extends Screen {
    private static final int PANEL_WIDTH = 360;
    private static final int PANEL_HEIGHT = 232;
    private static final int COLUMNS = 4;
    private static final int CARD_WIDTH = 82;
    private static final int CARD_HEIGHT = 26;
    private static final int GAP = 4;

    private LoadoutNetwork.OpenLoadout data;
    private final List<Card> cards = new ArrayList<>();
    private int left;
    private int top;

    private LoadoutScreen(LoadoutNetwork.OpenLoadout data) {
        super(Component.translatable("gui.cobblemonmmoskills.title.loadout", data.title()));
        this.data = data;
    }

    /** Opens the screen, or refreshes it when it is already open for the same skill. */
    static void show(LoadoutNetwork.OpenLoadout payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof LoadoutScreen open && open.data.skill().equals(payload.skill())) {
            open.data = payload;
            open.layout();
            return;
        }
        minecraft.setScreen(new LoadoutScreen(payload));
    }

    @Override
    protected void init() {
        left = (width - PANEL_WIDTH) / 2;
        top = (height - PANEL_HEIGHT) / 2;
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
            .bounds(left + PANEL_WIDTH / 2 - 50, top + PANEL_HEIGHT - 26, 100, 20)
            .build());
        layout();
    }

    private record Card(LoadoutNetwork.Entry entry, int x, int y) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + CARD_WIDTH && mouseY >= y && mouseY < y + CARD_HEIGHT;
        }
    }

    private int passiveTop() {
        return top + 48;
    }

    private int activeTop() {
        int passiveRows = Math.max(1, (count(true) + COLUMNS - 1) / COLUMNS);
        return passiveTop() + 12 + passiveRows * (CARD_HEIGHT + GAP) + 8;
    }

    private int count(boolean passive) {
        int count = 0;
        for (LoadoutNetwork.Entry entry : data.entries()) {
            if (entry.passive() == passive) {
                count++;
            }
        }
        return count;
    }

    private void layout() {
        cards.clear();
        int gridLeft = left + (PANEL_WIDTH - (COLUMNS * CARD_WIDTH + (COLUMNS - 1) * GAP)) / 2;
        int passiveIndex = 0;
        int activeIndex = 0;
        for (LoadoutNetwork.Entry entry : data.entries()) {
            int index = entry.passive() ? passiveIndex++ : activeIndex++;
            int sectionTop = (entry.passive() ? passiveTop() : activeTop()) + 12;
            int x = gridLeft + (index % COLUMNS) * (CARD_WIDTH + GAP);
            int y = sectionTop + (index / COLUMNS) * (CARD_HEIGHT + GAP);
            cards.add(new Card(entry, x, y));
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xE0101418);
        graphics.renderOutline(left, top, PANEL_WIDTH, PANEL_HEIGHT, 0xFF5A6070);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title.copy().withStyle(ChatFormatting.BOLD), left + PANEL_WIDTH / 2, top + 8, 0xFFE8C468);

        // Equipped summary.
        List<String> passives = new ArrayList<>();
        String active = null;
        for (LoadoutNetwork.Entry entry : data.entries()) {
            if (entry.equipped()) {
                if (entry.passive()) {
                    passives.add(entry.name().getString().replace("✔ ", ""));
                } else {
                    active = entry.name().getString().replace("✔ ", "");
                }
            }
        }
        Component summary = Component.translatable("gui.cobblemonmmoskills.proto.custom_summary",
            passives.size(), data.passiveSlots(),
            passives.isEmpty() ? "-" : String.join(" / ", passives),
            active == null ? "-" : active);
        graphics.drawCenteredString(font, summary, left + PANEL_WIDTH / 2, top + 24, 0xFFB0FFB0);

        graphics.drawString(font, Component.translatable("gui.cobblemonmmoskills.section.passive").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
            left + 12, passiveTop(), 0xFFFFFFFF);
        graphics.drawString(font, Component.translatable("gui.cobblemonmmoskills.section.active").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
            left + 12, activeTop(), 0xFFFFFFFF);

        Card hovered = null;
        for (Card card : cards) {
            boolean hover = card.contains(mouseX, mouseY);
            if (hover) {
                hovered = card;
            }
            drawCard(graphics, card, hover);
        }

        graphics.drawCenteredString(font, Component.translatable("gui.cobblemonmmoskills.proto.custom_hint"),
            left + PANEL_WIDTH / 2, top + PANEL_HEIGHT - 40, 0xFF8890A0);

        if (hovered != null) {
            List<Component> lines = new ArrayList<>();
            lines.add(hovered.entry().name());
            lines.addAll(hovered.entry().details());
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    private void drawCard(GuiGraphics graphics, Card card, boolean hover) {
        LoadoutNetwork.Entry entry = card.entry();
        int background = !entry.unlocked() ? 0xFF2A1A1A : entry.equipped() ? 0xFF1E3A22 : hover ? 0xFF2E3440 : 0xFF22262E;
        int border = !entry.unlocked() ? 0xFF6A2A2A : entry.equipped() ? 0xFF55FF55 : hover ? 0xFFAAB4C8 : 0xFF3A404C;
        graphics.fill(card.x(), card.y(), card.x() + CARD_WIDTH, card.y() + CARD_HEIGHT, background);
        graphics.renderOutline(card.x(), card.y(), CARD_WIDTH, CARD_HEIGHT, border);
        if (entry.equipped()) {
            graphics.renderOutline(card.x() + 1, card.y() + 1, CARD_WIDTH - 2, CARD_HEIGHT - 2, border);
        }

        ItemStack icon = new ItemStack(BuiltInRegistries.ITEM.get(entry.icon()));
        graphics.renderItem(icon, card.x() + 4, card.y() + 5);

        int textX = card.x() + 24;
        int textWidth = CARD_WIDTH - 28;
        String plainName = entry.name().getString().replace("✔ ", "");
        int nameColor = !entry.unlocked() ? 0xFF808080 : entry.equipped() ? 0xFFFFD75E : entry.passive() ? 0xFF8CFF8C : 0xFFFF9C7A;
        graphics.drawString(font, Language.getInstance().getVisualOrder(font.substrByWidth(Component.literal(plainName), textWidth)),
            textX, card.y() + 4, nameColor, false);
        Component state = !entry.unlocked()
            ? Component.translatable("gui.cobblemonmmoskills.proto.status.locked")
            : entry.equipped()
                ? Component.translatable("gui.cobblemonmmoskills.proto.status.equipped")
                : Component.translatable("gui.cobblemonmmoskills.proto.status.available");
        int stateColor = !entry.unlocked() ? 0xFFFF6060 : entry.equipped() ? 0xFF55FF55 : 0xFFA0A8B8;
        graphics.drawString(font, Language.getInstance().getVisualOrder(font.substrByWidth(state, textWidth)),
            textX, card.y() + 15, stateColor, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (Card card : cards) {
            if (card.contains(mouseX, mouseY) && card.entry().unlocked()) {
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                NetworkManager.sendToServer(new LoadoutNetwork.TogglePerk(data.skill(), card.entry().perk()));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
