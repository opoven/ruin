package net.ruinmod.plugin.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextColor;

/**
 * Builds bold, per-character gradient text (Adventure Components) for Ruin's display name.
 */
public final class GradientText {

    private GradientText() {}

    public static Component gradient(String text, int startRgb, int endRgb, boolean bold) {
        Component result = Component.empty();
        int len = text.length();
        for (int i = 0; i < len; i++) {
            float t = len <= 1 ? 0f : (float) i / (len - 1);
            TextColor color = TextColor.color(lerp(startRgb, endRgb, t));
            Style style = bold ? Style.style(color, net.kyori.adventure.text.format.TextDecoration.BOLD)
                    : Style.style(color);
            result = result.append(Component.text(String.valueOf(text.charAt(i))).style(style));
        }
        return result;
    }

    private static int lerp(int c1, int c2, float t) {
        int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);
        return (r << 16) | (g << 8) | b;
    }
}
