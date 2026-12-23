package jp.foxhound.cobblemonmmoskills.clientui;

import com.cobblemon.mod.common.CobblemonSounds;
import java.util.ArrayList;
import java.util.List;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.Action;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.Rank;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.ShowRanking;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.ShowTree;
import jp.foxhound.cobblemonmmoskills.skill.Leaderboard;
import jp.foxhound.cobblemonmmoskills.skill.Messages;
import jp.foxhound.cobblemonmmoskills.skill.PerkCatalog;
import jp.foxhound.cobblemonmmoskills.skill.PrestigeStyle;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The best players: a tab per skill on the left, and one for the overall level and the total stars. */
public final class LeaderboardScreen extends PokedexScreen {
    private static final int TAB_COLUMNS = 4;
    private static final int TAB = 22;
    private static final int ROW = 17;

    private ShowRanking ranking;

    private LeaderboardScreen(ShowTree data, ShowRanking ranking) {
        super(Component.translatable("gui.cobblemonmmoskills.title.ranking"), data);
        this.ranking = ranking;
    }

    /** Opens the leaderboard, or switches the open one to another tab. */
    public static void show(ShowRanking payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof LeaderboardScreen open) {
            open.ranking = payload;
            return;
        }
        if (!(minecraft.screen instanceof PokedexScreen)) {
            sound(CobblemonSounds.POKEDEX_OPEN, 1.0F);
        }
        minecraft.setScreen(new LeaderboardScreen(minecraft.screen instanceof PokedexScreen open ? open.data : null, payload));
    }

    @Override
    protected void init() {
        super.init();
        addBackButton(0, 1);
    }

    private static Component tabName(int tab) {
        SkillType skill = Leaderboard.skillForTab(tab);
        return skill != null ? Messages.skill(skill)
            : Component.translatable(tab == Leaderboard.STARS_TAB ? "gui.cobblemonmmoskills.leaderboard.stars_tab" : "gui.cobblemonmmoskills.leaderboard.overall");
    }

    private static ItemStack tabIcon(int tab) {
        SkillType skill = Leaderboard.skillForTab(tab);
        return skill != null ? icon(PerkCatalog.skillIconId(skill), false)
            : new ItemStack(tab == Leaderboard.STARS_TAB ? Items.NETHER_STAR : Items.GOLD_BLOCK);
    }

    /** The overall tab, one per skill the server uses, then the total stars. */
    private List<Integer> tabs() {
        List<Integer> tabs = new ArrayList<>();
        tabs.add(Leaderboard.OVERALL_TAB);
        ranking.skills().forEach(skill -> tabs.add(Leaderboard.tabForSkill(skill)));
        tabs.add(Leaderboard.STARS_TAB);
        return tabs;
    }

    private int tabX(int place) {
        return displayLeft() + 4 + place % TAB_COLUMNS * TAB;
    }

    private int tabY(int place) {
        return displayTop() + 4 + place / TAB_COLUMNS * TAB;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        List<Component> tip = null;
        List<Integer> tabs = tabs();
        for (int place = 0; place < tabs.size(); place++) {
            int tab = tabs.get(place);
            SkillType skill = Leaderboard.skillForTab(tab);
            int type = skill == null ? BUTTON_ORANGE : typeColor(skill.name());
            boolean hover = inside(mouseX, mouseY, tabX(place), tabY(place), TAB - 2, TAB - 2);
            boolean chosen = tab == ranking.tab();
            card(graphics, tabX(place), tabY(place), TAB - 2, TAB - 2, chosen ? WHITE : CARD_EDGE, chosen ? shade(type, 0.75F) : hover ? CARD_HOVER : CARD);
            graphics.renderItem(tabIcon(tab), tabX(place) + 2, tabY(place) + 2);
            if (hover) {
                tip = List.of(tabName(tab));
            }
        }

        int x = displayLeft() + 4 + TAB_COLUMNS * TAB + 4;
        int width = displayRight() - 4 - x;
        SkillType skill = Leaderboard.skillForTab(ranking.tab());
        int type = skill == null ? BUTTON_ORANGE : typeColor(skill.name());
        card(graphics, x, displayTop() + 4, width, 15, shade(type, 1.2F), shade(type, 0.7F));
        text(graphics, tabName(ranking.tab()).copy().withStyle(ChatFormatting.BOLD), x + 5, displayTop() + 8, width - 10, WHITE);

        int y = displayTop() + 21;
        int lastRank = 0;
        for (Rank row : ranking.rows()) {
            if (row.rank() > lastRank + 1) {
                y += 2; // the viewer, further down the list
            }
            lastRank = row.rank();
            boolean hover = inside(mouseX, mouseY, x, y, width, ROW - 1);
            card(graphics, x, y, width, ROW - 1, row.self() ? GOLD : CARD_EDGE, hover ? CARD_HOVER : CARD);
            drawRow(graphics, row, x, y, width);
            if (hover) {
                tip = new ArrayList<>();
                tip.add(Component.literal(row.rank() + ". " + row.name()).withStyle(ChatFormatting.GOLD));
                tip.addAll(row.details());
            }
            y += ROW;
        }
        if (ranking.rows().isEmpty()) {
            graphics.drawString(font, Component.translatable("gui.cobblemonmmoskills.leaderboard.empty"), x + 4, y + 4, TEXT_DIM);
        }
        if (tip != null) {
            tooltip(graphics, tip, mouseX, mouseY);
        }
    }

    private void drawRow(GuiGraphics graphics, Rank row, int x, int y, int width) {
        // First place gets a Master Ball, then Ultra, Great and Poke Balls.
        int ball = switch (row.rank()) {
            case 1 -> 0xFF8A4FD0;
            case 2 -> 0xFFF0C63C;
            case 3 -> 0xFF3F86E0;
            default -> BALL_RED;
        };
        ball(graphics, x + 9, y + 8, 6, ball, BALL_WHITE);
        String rank = String.valueOf(row.rank());
        graphics.drawString(font, rank, x + 19, y + 4, row.rank() <= 3 ? GOLD : TEXT);
        int nameX = x + 22 + Math.max(12, font.width(rank));
        var info = Minecraft.getInstance().getConnection() == null ? null : Minecraft.getInstance().getConnection().getPlayerInfo(row.player());
        PlayerSkin skin = info != null ? info.getSkin() : DefaultPlayerSkin.get(row.player());
        PlayerFaceRenderer.draw(graphics, skin, nameX, y + 3, 10);

        boolean starsTab = ranking.tab() == Leaderboard.STARS_TAB;
        Component score = Component.literal(starsTab ? "★" + row.stars() : "Lv." + row.level());
        int scoreX = x + width - 5 - font.width(score);
        graphics.drawString(font, score, scoreX, y + 4, starsTab ? YELLOW : WHITE);
        MutableComponent name = Component.literal(row.name());
        if (Leaderboard.skillForTab(ranking.tab()) != null && row.stars() > 0) {
            name = Component.empty().append(PrestigeStyle.badge(row.stars())).append(" ").append(name);
        }
        text(graphics, name, nameX + 14, y + 4, scoreX - nameX - 18, row.self() ? GOLD : TEXT);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        List<Integer> tabs = tabs();
        for (int place = 0; place < tabs.size(); place++) {
            int tab = tabs.get(place);
            if (inside(mouseX, mouseY, tabX(place), tabY(place), TAB - 2, TAB - 2)) {
                clickSound();
                send(Action.RANKING, "", String.valueOf(tab));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
