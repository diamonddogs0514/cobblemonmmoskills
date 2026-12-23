package jp.foxhound.cobblemonmmoskills.clientui;

import com.cobblemon.mod.common.CobblemonSounds;
import java.util.ArrayList;
import java.util.List;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.Action;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.Perk;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.ShowTree;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.Skill;
import jp.foxhound.cobblemonmmoskills.skill.Leaderboard;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Every skill on the left; the selected skill's passives and actives as two rows of Poke Balls on the right. */
public final class SkillTreeScreen extends PokedexScreen {
    private static final int SKILL_COLUMNS = 2;
    private static final int CELL_WIDTH = 44;
    private static final int CELL_HEIGHT = 20;
    private static final int NODE = 24;
    private static final int NODE_STEP = 26;

    /** A passive waiting for the player to pick which equipped passive it replaces. */
    private Perk swapping;
    private final List<Node> nodes = new ArrayList<>();

    private record Node(Perk perk, int x, int y) {
        boolean contains(double mouseX, double mouseY) {
            return inside(mouseX, mouseY, x, y, NODE, NODE);
        }
    }

    public SkillTreeScreen(ShowTree data) {
        super(Component.translatable("gui.cobblemonmmoskills.title.main"), data);
    }

    /** Opens with a passive already picked up, waiting for the slot it should go into. */
    SkillTreeScreen(ShowTree data, Perk swapping) {
        this(data);
        this.swapping = swapping;
    }

    @Override
    protected void refreshed() {
        swapping = null;
    }

    // ---- Layout ----

    @Override
    protected void init() {
        super.init();
        nodes.clear();
        layoutRow(true, passiveTop());
        layoutRow(false, activeTop());

        Skill skill = selected();
        boolean hasActive = data.perks().stream().anyMatch(perk -> !perk.passive() && perk.equipped());
        addButton(0, 4, Component.translatable("gui.cobblemonmmoskills.tree.activate"), BUTTON_RED, hasActive,
            Component.translatable(hasActive ? "gui.cobblemonmmoskills.activate.desc" : "gui.cobblemonmmoskills.active.no_selection"), () -> {
                send(Action.ACTIVATE, "", "");
                onClose();
            });
        addButton(1, 4, Component.translatable("gui.cobblemonmmoskills.prestige.button"), BUTTON_ORANGE, skill.canPrestige(),
            skill.canPrestige() ? null : data.prestigeInfo().get(0), () -> open(new PrestigeScreen(data)));
        addButton(2, 4, Component.translatable("gui.cobblemonmmoskills.tree.lottery", skill.tickets()), BUTTON_GREEN, true,
            Component.translatable("gui.cobblemonmmoskills.lottery.ticket_desc", plainName(skill.id())), () -> open(new LotteryScreen(data)));
        addButton(3, 4, Component.translatable("gui.cobblemonmmoskills.tree.leaderboard"), BUTTON_BLUE, true,
            Component.translatable("gui.cobblemonmmoskills.detail.leaderboard_desc", skill.name()),
            () -> send(Action.RANKING, "", String.valueOf(Leaderboard.tabForSkill(SkillType.valueOf(skill.id())))));
        addHeaderButton(Component.translatable("gui.cobblemonmmoskills.settings.button"),
            Component.translatable("gui.cobblemonmmoskills.settings.button_desc"), () -> open(new SettingsScreen(data)));
    }

    private static void open(PokedexScreen screen) {
        Minecraft.getInstance().setScreen(screen);
    }

    /** The base perk comes first, then the others to its right. */
    private void layoutRow(boolean passive, int y) {
        int column = 0;
        for (boolean base : new boolean[] {true, false}) {
            for (Perk perk : data.perks()) {
                if (perk.passive() == passive && perk.base() == base) {
                    nodes.add(new Node(perk, treeLeft() + column++ * NODE_STEP, y));
                }
            }
        }
    }

    private int treeLeft() {
        return displayLeft() + 4 + SKILL_COLUMNS * CELL_WIDTH + 6;
    }

    private int treeRight() {
        return displayRight() - 4;
    }

    private int headerTop() {
        return displayTop() + 4;
    }

    private int passiveTop() {
        return displayTop() + 51;
    }

    private int activeTop() {
        return displayTop() + 104;
    }

    // ---- Drawing ----

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        drawSkillList(graphics, mouseX, mouseY);
        drawHeader(graphics);
        drawRowText(graphics, true, passiveTop());
        drawRowText(graphics, false, activeTop());
        Node hovered = null;
        for (Node node : nodes) {
            boolean hover = node.contains(mouseX, mouseY);
            if (hover) {
                hovered = node;
            }
            boolean marked = node.perk() == swapping || swapping != null && node.perk().passive() && node.perk().equipped();
            ballSlot(graphics, node.x() + NODE / 2, node.y() + NODE / 2, node.perk(), marked, hover);
        }
        Component hint = swapping == null
            ? Component.translatable("gui.cobblemonmmoskills.tree.hint")
            : Component.translatable("gui.cobblemonmmoskills.tree.swap_hint", swapping.name());
        int hintY = paragraph(graphics, hint, treeLeft(), activeTop() + NODE + 18, treeRight() - treeLeft(), swapping == null ? TEXT_DIM : YELLOW);
        if (swapping == null) {
            paragraph(graphics, Component.translatable("gui.cobblemonmmoskills.tree.right_click"), treeLeft(), hintY, treeRight() - treeLeft(), TEXT_DIM);
        }

        if (hovered != null) {
            tooltip(graphics, perkTooltip(hovered.perk()), mouseX, mouseY);
        } else {
            Skill skill = skillAt(mouseX, mouseY);
            if (skill == null && inside(mouseX, mouseY, treeLeft(), headerTop(), treeRight() - treeLeft(), 30)) {
                skill = selected();
            }
            if (skill != null) {
                tooltip(graphics, skillTooltip(skill), mouseX, mouseY);
            }
        }
    }

    private void drawSkillList(GuiGraphics graphics, int mouseX, int mouseY) {
        for (int i = 0; i < data.skills().size(); i++) {
            Skill skill = data.skills().get(i);
            int x = cellX(i);
            int y = cellY(i);
            int type = typeColor(skill.id());
            boolean chosen = skill.id().equals(data.selected());
            boolean hover = inside(mouseX, mouseY, x, y, CELL_WIDTH - 2, CELL_HEIGHT - 2);
            card(graphics, x, y, CELL_WIDTH - 2, CELL_HEIGHT - 2, chosen ? WHITE : CARD_EDGE, chosen ? shade(type, 0.75F) : hover ? CARD_HOVER : CARD);
            graphics.fill(x + 1, y + 1, x + 3, y + CELL_HEIGHT - 3, type);
            graphics.renderItem(icon(skill.icon(), skill.glows()), x + 3, y + 1);
            String level = String.valueOf(skill.level());
            float scale = Math.min(1.0F, 21.0F / font.width(level)); // "1000" is wider than the cell
            graphics.pose().pushPose();
            graphics.pose().translate(x + 19, y + 9 - 4 * scale, 0.0F);
            graphics.pose().scale(scale, scale, 1.0F);
            graphics.drawString(font, level, 0, 0, chosen ? WHITE : skill.level() > 0 ? TEXT : TEXT_DIM, false);
            graphics.pose().popPose();
            if (skill.canPrestige() || skill.tickets() > 0) {
                // Something is waiting: gold for a ticket, orange for a prestige.
                graphics.pose().pushPose();
                graphics.pose().translate(0.0F, 0.0F, 200.0F);
                circle(graphics, x + CELL_WIDTH - 5, y + 3, 2, OUTLINE);
                circle(graphics, x + CELL_WIDTH - 5, y + 3, 1, skill.tickets() > 0 ? GOLD : BUTTON_ORANGE);
                graphics.pose().popPose();
            }
        }
    }

    private void drawHeader(GuiGraphics graphics) {
        Skill skill = selected();
        int type = typeColor(skill.id());
        int x = treeLeft();
        int y = headerTop();
        int width = treeRight() - x;
        card(graphics, x, y, width, 30, shade(type, 1.2F), shade(type, 0.55F));
        graphics.fill(x + 1, y + 1, x + width - 1, y + 14, shade(type, 0.8F));
        circle(graphics, x + 12, y + 15, 11, OUTLINE);
        circle(graphics, x + 12, y + 15, 10, 0xFF2E4170);
        graphics.renderItem(icon(skill.icon(), skill.glows()), x + 4, y + 7);

        Component level = Component.literal("Lv." + skill.level());
        text(graphics, skill.name().copy().withStyle(ChatFormatting.BOLD), x + 27, y + 4, width - 34 - font.width(level), WHITE);
        graphics.drawString(font, level, x + width - 4 - font.width(level), y + 4, WHITE);
        expBar(graphics, x + 27, y + 18, width - 32, skill);
    }

    /** The section name above a row, and what is equipped below it. */
    private void drawRowText(GuiGraphics graphics, boolean passive, int y) {
        List<Perk> equipped = data.perks().stream().filter(perk -> perk.passive() == passive && perk.equipped()).toList();
        MutableComponent label = Component.translatable(passive ? "gui.cobblemonmmoskills.section.passive" : "gui.cobblemonmmoskills.section.active");
        if (passive) {
            label.append(" " + equipped.size() + "/" + data.passiveSlots());
        }
        int labelX = treeLeft();
        graphics.drawString(font, label, labelX, y - 11, passive ? GREEN : 0xFFFFA98C);

        MutableComponent names = Component.empty();
        for (Perk perk : equipped) {
            names.append(names.getSiblings().isEmpty() ? "✔ " : ", ").append(perk.name());
        }
        if (equipped.isEmpty()) {
            names.append(Component.translatable("gui.cobblemonmmoskills.tree.none"));
        }
        text(graphics, names, labelX, y + NODE + 4, treeRight() - labelX, equipped.isEmpty() ? TEXT_DIM : TEXT);
    }

    private List<Component> skillTooltip(Skill skill) {
        List<Component> lines = new ArrayList<>();
        lines.add(skill.name().copy().withStyle(ChatFormatting.GOLD));
        lines.addAll(skill.details());
        if (skill.canPrestige()) {
            lines.add(Component.translatable("gui.cobblemonmmoskills.prestige.ready").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (skill.tickets() > 0) {
            lines.add(Component.translatable("gui.cobblemonmmoskills.lottery.ticket_count", plainName(skill.id()), skill.tickets()).withStyle(ChatFormatting.GOLD));
        }
        return lines;
    }

    private List<Component> perkTooltip(Perk perk) {
        List<Component> lines = new ArrayList<>();
        lines.add(perk.name().copy().withStyle(perk.unlocked() ? ChatFormatting.GOLD : ChatFormatting.GRAY, ChatFormatting.BOLD));
        lines.addAll(perk.details());
        lines.add(Component.empty());
        if (swapping != null && perk.passive() && perk.equipped()) {
            lines.add(Component.translatable("gui.cobblemonmmoskills.skill.swap_here", swapping.name()).withStyle(ChatFormatting.YELLOW));
        } else if (!perk.unlocked()) {
            lines.add(Component.translatable("gui.cobblemonmmoskills.skill.click_lottery").withStyle(ChatFormatting.LIGHT_PURPLE));
        } else if (perk.equipped()) {
            lines.add(Component.translatable(perk.passive() ? "gui.cobblemonmmoskills.passive.click_unequip"
                : "gui.cobblemonmmoskills.active.click_unequip").withStyle(ChatFormatting.YELLOW));
        } else {
            lines.add(Component.translatable(needsSwap(data, perk) ? "gui.cobblemonmmoskills.tree.click_swap"
                : perk.passive() ? "gui.cobblemonmmoskills.passive.click_equip"
                : "gui.cobblemonmmoskills.active.click_select").withStyle(ChatFormatting.GREEN));
        }
        lines.add(Component.translatable("gui.cobblemonmmoskills.tree.right_click").withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }

    // ---- Input ----

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 || button == 1) {
            for (Node node : nodes) {
                if (node.contains(mouseX, mouseY)) {
                    clickPerk(node.perk(), button == 1);
                    return true;
                }
            }
            Skill skill = skillAt(mouseX, mouseY);
            if (skill != null) {
                clickSound();
                sendFor(skill.id(), Action.SELECT, "", "");
                return true;
            }
        }
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        swapping = null;
        return false;
    }

    private void clickPerk(Perk perk, boolean right) {
        if (right) {
            clickSound();
            open(new PerkScreen(data, perk));
        } else if (swapping != null) {
            if (perk.passive() && perk.equipped()) {
                sound(CobblemonSounds.PC_DROP, 1.0F);
                send(Action.SWAP, swapping.id(), perk.id());
            }
            swapping = null;
        } else if (!perk.unlocked()) {
            clickSound();
            open(new LotteryScreen(data));
        } else if (needsSwap(data, perk)) {
            sound(CobblemonSounds.PC_GRAB, 1.0F);
            swapping = perk;
        } else {
            sound(perk.equipped() ? CobblemonSounds.PC_GRAB : CobblemonSounds.PC_DROP, 1.0F);
            send(Action.TOGGLE, perk.id(), "");
        }
    }

    /** With one slot a new passive simply replaces the old one; with more, the player picks which one goes. */
    static boolean needsSwap(ShowTree data, Perk perk) {
        long equipped = data.perks().stream().filter(other -> other.passive() && other.equipped()).count();
        return perk.passive() && !perk.equipped() && data.passiveSlots() > 1 && equipped >= data.passiveSlots();
    }

    private Skill skillAt(double mouseX, double mouseY) {
        for (int i = 0; i < data.skills().size(); i++) {
            if (inside(mouseX, mouseY, cellX(i), cellY(i), CELL_WIDTH - 2, CELL_HEIGHT - 2)) {
                return data.skills().get(i);
            }
        }
        return null;
    }

    private int cellX(int index) {
        return displayLeft() + 4 + index % SKILL_COLUMNS * CELL_WIDTH;
    }

    private int cellY(int index) {
        return displayTop() + 4 + index / SKILL_COLUMNS * CELL_HEIGHT;
    }
}
