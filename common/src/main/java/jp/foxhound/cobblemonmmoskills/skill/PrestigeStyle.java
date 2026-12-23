package jp.foxhound.cobblemonmmoskills.skill;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

/**
 * The look of each prestige star count (1–20): a symbol, a name and a colour or gradient. Gradients are drawn by
 * colouring each character. Purely cosmetic, so everything about it lives in this table.
 */
public enum PrestigeStyle {
    COPPER("✧", "Copper", false, 0xB87333),
    IRON("✦", "Iron", false, 0xD8D8D8),
    GOLD("★", "Gold", false, 0xFFD43B),
    EMERALD("★", "Emerald", true, 0x2ECC71),
    DIAMOND("✶", "Diamond", true, 0x5CE1E6),
    LAPIS("✷", "Lapis", true, 0x4F7BFF),
    REDSTONE("✸", "Redstone", true, 0xFF3B3B),
    AMETHYST("✹", "Amethyst", true, 0xB36BFF),
    PRISMARINE("✺", "Prismarine", true, 0x3FD0C9, 0x9AF5C8),
    NETHERITE("❂", "Netherite", true, 0x8C7B7B, 0xE6D5C3),
    BLAZE("✪", "Blaze", true, 0xFF7A00, 0xFFE000),
    FROST("❄", "Frost", true, 0x8FDBFF, 0xFFFFFF),
    THUNDER("⚡", "Thunder", true, 0xFFF200, 0x00B3FF),
    ENDER("❖", "Ender", true, 0x2BC4A8, 0xC34BFF),
    SHADOW("✯", "Shadow", true, 0x9B59B6, 0xE8D8FF),
    DAWN("☀", "Dawn", true, 0xFF5E62, 0xFFC371),
    AURORA("❋", "Aurora", true, 0x00F5A0, 0x00D9F5, 0xA066FF),
    COSMIC("✵", "Cosmic", true, 0x8E2DE2, 0x2575FC, 0xFF6FD8),
    MYTHIC("♛", "MYTHIC", true, 0xF7971E, 0xFFD200, 0xFFFFFF, 0xFFD200),
    LEGEND("✪", "✦LEGEND✦", true, 0xFF4D4D, 0xFFB84D, 0xFFF04D, 0x4DFF88, 0x4DC3FF, 0xB84DFF, 0xFF4DD2);

    /** Star counts at which the whole server is told. */
    public static boolean isMilestone(int stars) {
        return stars == 5 || stars == 10 || stars == 15 || stars == 19 || stars == 20;
    }

    private final String symbol;
    private final String title;
    private final boolean bold;
    private final int[] colors;

    PrestigeStyle(String symbol, String title, boolean bold, int... colors) {
        this.symbol = symbol;
        this.title = title;
        this.bold = bold;
        this.colors = colors;
    }

    /** The style for a star count, or null for 0 stars. */
    public static PrestigeStyle of(int stars) {
        if (stars <= 0) {
            return null;
        }
        return values()[Math.min(stars, values().length) - 1];
    }

    public String title() {
        return title;
    }

    public int[] colors() {
        return colors.clone();
    }

    /** The compact badge, for example "✪11". Empty for 0 stars. */
    public static MutableComponent badge(int stars) {
        PrestigeStyle style = of(stars);
        return style == null ? Component.empty() : style.paint(style.symbol + stars);
    }

    /** The badge followed by the rank name, for example "✪11 Blaze". Empty for 0 stars. */
    public static MutableComponent badgeWithTitle(int stars) {
        PrestigeStyle style = of(stars);
        return style == null ? Component.empty() : style.paint(style.symbol + stars + " " + style.title);
    }

    /** Colours the text with this style: one colour, or a gradient across the characters. */
    public MutableComponent paint(String text) {
        if (colors.length == 1) {
            return Component.literal(text).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(colors[0])).withBold(bold));
        }
        int[] codePoints = text.codePoints().toArray();
        MutableComponent result = Component.empty();
        for (int i = 0; i < codePoints.length; i++) {
            double t = codePoints.length == 1 ? 0.0 : (double) i / (codePoints.length - 1);
            result.append(Component.literal(new String(codePoints, i, 1))
                .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(gradientAt(t))).withBold(bold)));
        }
        return result;
    }

    private int gradientAt(double t) {
        double scaled = t * (colors.length - 1);
        int index = Math.min(colors.length - 2, (int) Math.floor(scaled));
        double local = scaled - index;
        int from = colors[index];
        int to = colors[index + 1];
        int r = lerp((from >> 16) & 0xFF, (to >> 16) & 0xFF, local);
        int g = lerp((from >> 8) & 0xFF, (to >> 8) & 0xFF, local);
        int b = lerp(from & 0xFF, to & 0xFF, local);
        return (r << 16) | (g << 8) | b;
    }

    private static int lerp(int from, int to, double t) {
        return (int) Math.round(from + (to - from) * t);
    }
}
