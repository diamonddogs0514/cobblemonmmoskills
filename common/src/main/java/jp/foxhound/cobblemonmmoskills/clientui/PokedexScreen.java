package jp.foxhound.cobblemonmmoskills.clientui;

import com.cobblemon.mod.common.CobblemonSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.Action;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.Perk;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.ShowTree;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.Skill;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.View;
import jp.foxhound.cobblemonmmoskills.skill.AbilityType;
import jp.foxhound.cobblemonmmoskills.skill.Messages;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.SkillPerk;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * The look shared by every skill screen: a red handheld with a lens and lamps on top, a dark display, and buttons along
 * the bottom. All of it is drawn here, without textures. Fits the smallest GUI size Minecraft allows (320x240).
 */
public abstract class PokedexScreen extends Screen {
    protected static final int WHITE = 0xFFFFFFFF;
    protected static final int TEXT = 0xFFEAF2FF;
    protected static final int TEXT_DIM = 0xFF93A5C4;
    protected static final int GREEN = 0xFF7CE38B;
    protected static final int GOLD = 0xFFFFD34E;
    protected static final int YELLOW = 0xFFFFE94A;
    protected static final int CARD = 0xFF24345A;
    protected static final int CARD_HOVER = 0xFF33477A;
    protected static final int CARD_EDGE = 0xFF3D5288;
    protected static final int OUTLINE = 0xFF0B1020;
    protected static final int BALL_RED = 0xFFE5383B;
    protected static final int BALL_WHITE = 0xFFF4F6FA;

    protected static final int BUTTON_RED = 0xFFF0544F;
    protected static final int BUTTON_ORANGE = 0xFFF2A33A;
    protected static final int BUTTON_GREEN = 0xFF4DB56A;
    protected static final int BUTTON_BLUE = 0xFF4A8FE0;

    private static final int SHELL = 0xFFD62F3A;
    private static final int SHELL_LIGHT = 0xFFF0606A;
    private static final int SHELL_DARK = 0xFF9C1B28;
    private static final int SHELL_EDGE = 0xFF3A0A12;
    private static final int TOOLTIP_WIDTH = 200;

    /** Set by each loader's client setup. */
    private static Consumer<CustomPacketPayload> sender = payload -> { };

    /** The latest state from the server; null only on a leaderboard opened by command. */
    protected ShowTree data;
    protected int left;
    protected int top;
    protected int panelWidth;
    protected int panelHeight;

    protected PokedexScreen(Component title, ShowTree data) {
        super(title);
        this.data = data;
    }

    public static void setSender(Consumer<CustomPacketPayload> loaderSender) {
        sender = loaderSender;
    }

    /** Opens the screen the server asks for, or updates the open one. */
    public static void show(ShowTree payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (payload.view() == View.REFRESH) {
            if (minecraft.screen instanceof PokedexScreen open) {
                open.data = payload;
                open.refreshed();
                open.rebuildWidgets();
            }
            return;
        }
        if (!(minecraft.screen instanceof PokedexScreen)) {
            sound(CobblemonSounds.POKEDEX_OPEN, 1.0F);
        }
        minecraft.setScreen(payload.view() == View.LOTTERY ? new LotteryScreen(payload) : new SkillTreeScreen(payload));
    }

    /** New data arrived for this screen. */
    protected void refreshed() {
    }

    // ---- Layout ----

    @Override
    protected void init() {
        panelWidth = Math.min(width - 2, 384);
        panelHeight = Math.min(height - 4, 236);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
    }

    protected int displayLeft() {
        return left + 5;
    }

    protected int displayRight() {
        return left + panelWidth - 5;
    }

    protected int displayTop() {
        return top + 21;
    }

    protected int displayBottom() {
        return top + panelHeight - 25;
    }

    /** Adds the button in place {@code index} of {@code count} along the bottom of the shell. */
    protected Button addButton(int index, int count, Component label, int color, boolean active, Component tooltip, Runnable action) {
        int space = panelWidth - 12;
        int buttonWidth = (space - (count - 1) * 4) / count;
        Button button = new ShellButton(left + 6 + index * (buttonWidth + 4), top + panelHeight - 21, buttonWidth, 16, label, color, action);
        button.active = active;
        if (tooltip != null) {
            button.setTooltip(Tooltip.create(tooltip));
        }
        return addRenderableWidget(button);
    }

    /** A small button at the right end of the name plate. */
    protected void addHeaderButton(Component label, Component tooltip, Runnable action) {
        int buttonWidth = font.width(label) + 12;
        Button button = new ShellButton(left + panelWidth - 6 - buttonWidth, top + 3, buttonWidth, 14, label, BUTTON_BLUE, action);
        button.setTooltip(Tooltip.create(tooltip));
        addRenderableWidget(button);
    }

    protected void addBackButton(int index, int count) {
        addButton(index, count, Component.translatable("gui.cobblemonmmoskills.common.back"), BUTTON_BLUE, true, null, this::back);
    }

    protected void back() {
        if (data == null) {
            send(Action.OPEN, "", "");
        } else {
            Minecraft.getInstance().setScreen(new SkillTreeScreen(data));
        }
    }

    // ---- Data ----

    protected Skill selected() {
        for (Skill skill : data.skills()) {
            if (skill.id().equals(data.selected())) {
                return skill;
            }
        }
        return data.skills().get(0);
    }

    /** The skill's name without its prestige badge. */
    protected static Component plainName(String skill) {
        return Messages.skill(SkillType.valueOf(skill));
    }

    protected void send(Action action, String perk, String other) {
        sendFor(data == null ? SkillType.values()[0].name() : data.selected(), action, perk, other);
    }

    protected static void sendFor(String skill, Action action, String perk, String other) {
        sender.accept(new SkillTreeNetwork.Click(action.name(), skill, perk, other));
    }

    protected static SkillPerk perkType(Perk perk) {
        return perk.passive() ? PassiveType.valueOf(perk.id()) : AbilityType.valueOf(perk.id());
    }

    /** Eighteen skills, eighteen Pokemon type colours. */
    protected static int typeColor(String skill) {
        return switch (SkillType.valueOf(skill)) {
            case MINING -> 0xFFAFA060;       // Rock
            case WOODCUTTING -> 0xFF63BC5A;  // Grass
            case EXCAVATION -> 0xFFD97845;   // Ground
            case ACROBATICS -> 0xFF8FA9DE;   // Flying
            case FISHING -> 0xFF4D90D5;      // Water
            case SWORDS -> 0xFF5A8EA2;       // Steel
            case AXES -> 0xFF6A6480;         // Dark
            case UNARMED -> 0xFFCE4069;      // Fighting
            case ARCHERY -> 0xFF73CEC0;      // Ice
            case HERBALISM -> 0xFF91C12F;    // Bug
            case ALCHEMY -> 0xFFAA6BC8;      // Poison
            case REPAIR -> 0xFFE3BF34;       // Electric
            case SMELTING -> 0xFFFF9D55;     // Fire
            case TRAINING -> 0xFF2F73C6;     // Dragon
            case CAPTURE -> 0xFF9199A1;      // Normal
            case BREEDING -> 0xFFEC8FE6;     // Fairy
            case ENCHANTING -> 0xFFF97176;   // Psychic
            case RIDING -> 0xFF5269AD;       // Ghost
        };
    }

    // ---- Drawing ----

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int right = left + panelWidth;
        int bottom = top + panelHeight;
        rounded(graphics, left, top, panelWidth, panelHeight, 3, SHELL_EDGE);
        rounded(graphics, left + 1, top + 1, panelWidth - 2, panelHeight - 2, 3, SHELL);
        graphics.fill(left + 4, top + 1, right - 4, top + 2, SHELL_LIGHT);
        graphics.fill(left + 4, bottom - 3, right - 4, bottom - 1, SHELL_DARK);

        // The lens, three lamps and the name plate.
        circle(graphics, left + 13, top + 10, 8, SHELL_EDGE);
        circle(graphics, left + 13, top + 10, 7, WHITE);
        circle(graphics, left + 13, top + 10, 5, 0xFF1F6FB8);
        circle(graphics, left + 13, top + 10, 4, 0xFF3FB4F0);
        graphics.fill(left + 11, top + 7, left + 13, top + 9, 0xFFD8F4FF);
        int[] lamps = {0xFFFF7A6B, 0xFFFFD84A, 0xFF62D67A};
        for (int i = 0; i < lamps.length; i++) {
            circle(graphics, left + 28 + i * 9, top + 7, 3, SHELL_EDGE);
            circle(graphics, left + 28 + i * 9, top + 7, 2, lamps[i]);
        }
        text(graphics, title, left + 56, top + 7, panelWidth - 64, WHITE);

        // The display, with a faint Poke Ball behind everything.
        int x = displayLeft();
        int y = displayTop();
        graphics.fill(x - 1, y - 1, displayRight() + 1, displayBottom() + 1, SHELL_EDGE);
        graphics.fillGradient(x, y, displayRight(), displayBottom(), 0xFF1B2A4C, 0xFF111A33);
        graphics.enableScissor(x, y, displayRight(), displayBottom());
        int ballX = displayRight() - 52;
        int ballY = displayBottom() - 44;
        circle(graphics, ballX, ballY, 74, 0x0EFFFFFF);
        circle(graphics, ballX, ballY, 24, 0x10FFFFFF);
        graphics.fill(ballX - 74, ballY - 4, ballX - 24, ballY + 4, 0x12FFFFFF);
        graphics.fill(ballX + 24, ballY - 4, ballX + 74, ballY + 4, 0x12FFFFFF);
        graphics.disableScissor();
    }

    /** A filled rectangle with cut corners. */
    protected static void rounded(GuiGraphics graphics, int x, int y, int width, int height, int corner, int color) {
        for (int i = 0; i < corner; i++) {
            int cut = corner - i;
            graphics.fill(x + cut, y + i, x + width - cut, y + i + 1, color);
            graphics.fill(x + cut, y + height - 1 - i, x + width - cut, y + height - i, color);
        }
        graphics.fill(x, y + corner, x + width, y + height - corner, color);
    }

    protected static void card(GuiGraphics graphics, int x, int y, int width, int height, int edge, int fill) {
        rounded(graphics, x, y, width, height, 1, edge);
        rounded(graphics, x + 1, y + 1, width - 2, height - 2, 1, fill);
    }

    protected static void circle(GuiGraphics graphics, int centerX, int centerY, int radius, int color) {
        halfCircle(graphics, centerX, centerY, radius, color, -radius, radius);
    }

    /** The rows {@code from..to} (relative to the centre) of a circle. */
    private static void halfCircle(GuiGraphics graphics, int centerX, int centerY, int radius, int color, int from, int to) {
        for (int dy = from; dy <= to; dy++) {
            int half = (int) Math.sqrt((radius + 0.5) * (radius + 0.5) - dy * dy);
            graphics.fill(centerX - half, centerY + dy, centerX + half + 1, centerY + dy + 1, color);
        }
    }

    /** A Poke Ball: coloured top, light bottom, black band and button. */
    protected static void ball(GuiGraphics graphics, int centerX, int centerY, int radius, int topColor, int bottomColor) {
        int band = Math.max(1, radius / 9);
        circle(graphics, centerX, centerY, radius, OUTLINE);
        halfCircle(graphics, centerX, centerY, radius - 1, topColor, 1 - radius, -1);
        halfCircle(graphics, centerX, centerY, radius - 1, bottomColor, 0, radius - 1);
        graphics.fill(centerX - radius + 1, centerY - band, centerX + radius, centerY + band, OUTLINE);
        int button = Math.max(1, radius / 4);
        circle(graphics, centerX, centerY, button + Math.max(1, radius / 12), OUTLINE);
        circle(graphics, centerX, centerY, button, WHITE);
    }

    /** A perk's slot: a Poke Ball ring around the icon. Red means equipped, grey available, dark locked. */
    protected static void ballSlot(GuiGraphics graphics, int centerX, int centerY, Perk perk, boolean highlight, boolean hover) {
        int topColor = highlight ? YELLOW : perk.equipped() ? BALL_RED : perk.unlocked() ? 0xFF8796B4 : 0xFF3A4358;
        int bottomColor = perk.equipped() || highlight ? BALL_WHITE : perk.unlocked() ? 0xFFC9D3E6 : 0xFF4A546B;
        circle(graphics, centerX, centerY, 12, hover ? WHITE : OUTLINE);
        halfCircle(graphics, centerX, centerY, 11, topColor, -11, -1);
        halfCircle(graphics, centerX, centerY, 11, bottomColor, 0, 11);
        graphics.fill(centerX - 11, centerY - 1, centerX + 12, centerY + 1, OUTLINE);
        circle(graphics, centerX, centerY, 9, OUTLINE);
        circle(graphics, centerX, centerY, 8, perk.unlocked() ? 0xFF2E4170 : 0xFF1A2135);
        graphics.renderItem(icon(perk.icon(), false), centerX - 8, centerY - 8);
    }

    /** The "EXP" bar of a Pokemon battle. */
    protected void expBar(GuiGraphics graphics, int x, int y, int barWidth, Skill skill) {
        rounded(graphics, x, y, barWidth, 7, 1, OUTLINE);
        graphics.pose().pushPose();
        graphics.pose().translate(x + 3, y + 1.5F, 0.0F);
        graphics.pose().scale(0.5F, 0.5F, 1.0F);
        graphics.drawString(font, "EXP", 0, 0, GOLD, false);
        graphics.pose().popPose();
        int start = x + 15;
        int length = barWidth - 17;
        float progress = skill.xpNeeded() <= 0 ? 1.0F : Mth.clamp((float) skill.xp() / skill.xpNeeded(), 0.0F, 1.0F);
        graphics.fill(start, y + 2, start + length, y + 5, 0xFF3A4560);
        graphics.fill(start, y + 2, start + Math.round(length * progress), y + 5, 0xFF45C1F5);
        graphics.fill(start, y + 2, start + Math.round(length * progress), y + 3, 0xFF9CE4FF);
    }

    /** One line of text, cut with "..." when it does not fit. */
    protected void text(GuiGraphics graphics, Component text, int x, int y, int maxWidth, int color) {
        if (font.width(text) <= maxWidth) {
            graphics.drawString(font, text, x, y, color);
            return;
        }
        MutableComponent cut = Component.literal(font.substrByWidth(text, maxWidth - font.width("...")).getString() + "...");
        graphics.drawString(font, cut.withStyle(text.getStyle()), x, y, color);
    }

    /** Wrapped text; returns the y below it. */
    protected int paragraph(GuiGraphics graphics, Component text, int x, int y, int maxWidth, int color) {
        for (FormattedCharSequence line : font.split(text, maxWidth)) {
            graphics.drawString(font, line, x, y, color);
            y += 10;
        }
        return y;
    }

    protected void tooltip(GuiGraphics graphics, List<Component> lines, int mouseX, int mouseY) {
        List<FormattedCharSequence> wrapped = new ArrayList<>();
        for (Component line : lines) {
            if (line.getString().isEmpty()) {
                wrapped.add(FormattedCharSequence.EMPTY);
            } else {
                wrapped.addAll(font.split(line, TOOLTIP_WIDTH));
            }
        }
        graphics.renderTooltip(font, wrapped, mouseX, mouseY);
    }

    protected static ItemStack icon(ResourceLocation id, boolean glint) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(id));
        if (glint) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        return stack;
    }

    /** An item drawn {@code scale} times its normal size around a point. */
    protected static void bigItem(GuiGraphics graphics, ItemStack stack, float centerX, float centerY, float scale) {
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, centerY, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.renderItem(stack, -8, -8);
        graphics.pose().popPose();
    }

    protected static int shade(int color, float factor) {
        int red = Mth.clamp((int) ((color >> 16 & 255) * factor), 0, 255);
        int green = Mth.clamp((int) ((color >> 8 & 255) * factor), 0, 255);
        int blue = Mth.clamp((int) ((color & 255) * factor), 0, 255);
        return color & 0xFF000000 | red << 16 | green << 8 | blue;
    }

    protected static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    // ---- Sound and input ----

    protected static void sound(SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch));
    }

    /** A Cobblemon sound that has no constant. */
    protected static void sound(String cobblemonSound, float pitch) {
        sound(SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("cobblemon", cobblemonSound)), pitch);
    }

    protected static void clickSound() {
        sound(CobblemonSounds.POKEDEX_CLICK_SHORT, 1.0F);
    }

    /** The inventory key closes the screen, like other Minecraft menus. */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (super.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        if (Minecraft.getInstance().options.keyInventory.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return false;
    }

    @Override
    public void onClose() {
        sound(CobblemonSounds.POKEDEX_CLOSE, 1.0F);
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** A coloured, rounded button on the shell. */
    private static final class ShellButton extends Button {
        private final int color;

        ShellButton(int x, int y, int width, int height, Component label, int color, Runnable action) {
            super(x, y, width, height, label, pressed -> action.run(), DEFAULT_NARRATION);
            this.color = color;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int base = !active ? 0xFF6B4A50 : isHoveredOrFocused() ? shade(color, 1.15F) : color;
            rounded(graphics, getX(), getY(), width, height, 2, active && isHoveredOrFocused() ? WHITE : SHELL_EDGE);
            rounded(graphics, getX() + 1, getY() + 1, width - 2, height - 2, 1, shade(base, 0.8F));
            graphics.fill(getX() + 2, getY() + 1, getX() + width - 2, getY() + height / 2, base);
            var font = Minecraft.getInstance().font;
            graphics.drawCenteredString(font, getMessage(), getX() + width / 2, getY() + 4, active ? WHITE : 0xFFB09499);
        }

        @Override
        public void playDownSound(net.minecraft.client.sounds.SoundManager manager) {
            clickSound();
        }
    }
}
