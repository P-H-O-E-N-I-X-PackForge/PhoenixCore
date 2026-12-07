package net.phoenix.core.client.gui.forge;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * The shared look of the capstone screens: panels and buttons with cut corners, a header with a trailing rule, and
 * small pip meters. Everything is drawn from plain fills, so it works in any colour and at any alpha.
 */
@OnlyIn(Dist.CLIENT)
public final class RiteUi {

    public static final int CUT = 4;
    private static final int PANEL_TINT = 0x05090C;

    private RiteUi() {}

    public static int argb(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, (int) (alpha * 255f)));
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int g = (int) (((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int bl = (int) ((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return (r << 16) | (g << 8) | bl;
    }

    /** A rectangle with its four corners cut off diagonally. */
    public static void cutFill(GuiGraphics g, int x, int y, int w, int h, int c, int color) {
        c = Math.min(c, Math.min(w, h) / 2);
        g.fill(x, y + c, x + w, y + h - c, color);
        for (int i = 0; i < c; i++) {
            int inset = c - i;
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
    }

    public static void cutBorder(GuiGraphics g, int x, int y, int w, int h, int c, int color) {
        c = Math.min(c, Math.min(w, h) / 2);
        g.fill(x + c, y, x + w - c, y + 1, color);
        g.fill(x + c, y + h - 1, x + w - c, y + h, color);
        g.fill(x, y + c, x + 1, y + h - c, color);
        g.fill(x + w - 1, y + c, x + w, y + h - c, color);
        for (int i = 0; i < c; i++) {
            g.fill(x + c - 1 - i, y + i, x + c - i, y + i + 1, color);
            g.fill(x + w - c + i, y + i, x + w - c + i + 1, y + i + 1, color);
            g.fill(x + c - 1 - i, y + h - 1 - i, x + c - i, y + h - i, color);
            g.fill(x + w - c + i, y + h - 1 - i, x + w - c + i + 1, y + h - i, color);
        }
    }

    /** A dark, slightly accent tinted panel with cut corners, a faint top highlight and bracket ticks on the sides. */
    public static void panel(GuiGraphics g, int x, int y, int w, int h, int accent, float ui) {
        cutFill(g, x, y, w, h, CUT, argb(mix(PANEL_TINT, accent, 0.07f), 0.84f * ui));
        g.fill(x + CUT + 2, y + 2, x + w - CUT - 2, y + 3, argb(accent, 0.14f * ui));
        cutBorder(g, x, y, w, h, CUT, argb(accent, 0.55f * ui));
        int mid = y + h / 2;
        g.fill(x - 2, mid - 3, x, mid + 3, argb(accent, 0.8f * ui));
        g.fill(x + w, mid - 3, x + w + 2, mid + 3, argb(accent, 0.8f * ui));
    }

    /** A title with a small diamond in front and a rule that fades out along the rest of the width. */
    public static void header(GuiGraphics g, Font font, String text, int x, int y, int w, int accent, float ui) {
        diamond(g, x + 3, y + 4, 3, argb(accent, ui));
        g.drawString(font, text, x + 11, y, argb(mix(accent, 0xFFFFFF, 0.35f), ui), false);
        int rx = x + 11 + font.width(text) + 5;
        int end = x + w;
        for (int px = rx; px < end; px++) {
            float t = (px - rx) / (float) Math.max(1, end - rx);
            g.fill(px, y + 4, px + 1, y + 5, argb(accent, (0.65f - 0.6f * t) * ui));
        }
    }

    public static void diamond(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int i = -r; i <= r; i++) {
            int half = r - Math.abs(i);
            g.fill(cx - half, cy + i, cx + half + 1, cy + i + 1, color);
        }
    }

    public static void button(GuiGraphics g, Font font, int x, int y, int w, int h, String label, boolean over,
                              boolean enabled, int accent, float ui) {
        float a = (enabled ? 1f : 0.3f) * ui;
        cutFill(g, x, y, w, h, 3, over ? argb(accent, 0.34f * ui) : argb(mix(PANEL_TINT, accent, 0.1f), 0.88f * ui));
        cutBorder(g, x, y, w, h, 3, argb(accent, (over ? 1f : 0.7f) * a));
        if (over) {
            int my = y + h / 2;
            g.fill(x + 5, my, x + 8, my + 1, argb(0xFFFFFF, 0.9f * ui));
            g.fill(x + w - 8, my, x + w - 5, my + 1, argb(0xFFFFFF, 0.9f * ui));
        }
        g.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2,
                argb(enabled ? (over ? 0xFFFFFF : 0xFFEBD0) : 0x6A5A4A, ui));
    }

    /** A selectable tile: dark with a tint of its colour, brightening and lighting its edge on hover. */
    public static void tile(GuiGraphics g, int x, int y, int w, int h, int color, boolean over, float strength) {
        cutFill(g, x, y, w, h, 3, over ? argb(color, 0.28f) : argb(mix(PANEL_TINT, color, 0.12f), 0.9f));
        cutBorder(g, x, y, w, h, 3, argb(color, over ? 1f : 0.65f * strength));
    }

    /** A row of small bars that rise from left to right, the first {@code filled} of them lit. */
    public static void pips(GuiGraphics g, int x, int baseY, int count, int filled, int pipW, int gap, int minH,
                            int step, int color, float ui) {
        for (int k = 0; k < count; k++) {
            int px = x + k * (pipW + gap);
            int hgt = minH + k * step;
            g.fill(px, baseY - hgt, px + pipW, baseY, argb(color, (k < filled ? 0.95f : 0.18f) * ui));
        }
    }

    /** A thin vertical rail with tick marks, used on the edge of the side panel. */
    public static void rail(GuiGraphics g, int x, int top, int bottom, boolean ticksRight, int accent, float ui) {
        g.fill(x, top, x + 1, bottom, argb(accent, 0.4f * ui));
        for (int y = top + 12; y < bottom - 12; y += 24) {
            int len = (y / 24) % 4 == 0 ? 6 : 3;
            g.fill(ticksRight ? x + 1 : x - len, y, ticksRight ? x + 1 + len : x, y + 1, argb(accent, 0.55f * ui));
        }
        g.fill(x, top, x + 1, top + 10, argb(accent, 0.95f * ui));
        g.fill(x, bottom - 10, x + 1, bottom, argb(accent, 0.95f * ui));
    }

    public enum Frame {
        CUT,
        HEX,
        SHIELD,
        DIAMOND
    }

    private static int inset(Frame f, int r, int w, int h) {
        double mid = Math.abs(r + 0.5 - h / 2.0);
        int v = switch (f) {
            case CUT -> Math.max(0, CUT - r);
            case HEX -> (int) Math.round(mid * 0.9);
            case DIAMOND -> (int) Math.round(mid * 1.8);
            case SHIELD -> r < h * 0.55 ? Math.max(0, 3 - r) : (int) Math.round((r - h * 0.55) * 1.7);
        };
        if (f == Frame.CUT && r >= h - CUT) v = Math.max(0, CUT - (h - 1 - r));
        return Math.min(v, w / 2 - 1);
    }

    public static void shapeFill(GuiGraphics g, int x, int y, int w, int h, Frame f, int color) {
        for (int r = 0; r < h; r++) {
            int in = inset(f, r, w, h);
            g.fill(x + in, y + r, x + w - in, y + r + 1, color);
        }
    }

    public static void shapeBorder(GuiGraphics g, int x, int y, int w, int h, Frame f, int color) {
        for (int r = 0; r < h; r++) {
            int in = inset(f, r, w, h);
            if (r == 0 || r == h - 1) {
                g.fill(x + in, y + r, x + w - in, y + r + 1, color);
                continue;
            }
            int prev = inset(f, r - 1, w, h), next = inset(f, r + 1, w, h);
            int run = Math.max(1, Math.max(Math.abs(in - prev), Math.abs(in - next)));
            g.fill(x + in, y + r, x + in + run, y + r + 1, color);
            g.fill(x + w - in - run, y + r, x + w - in, y + r + 1, color);
        }
    }

    /** A name plate in the capstone's own frame shape. */
    public static void plaque(GuiGraphics g, Font font, String text, int x, int y, int w, int h, Frame f, int color,
                              float ui) {
        shapeFill(g, x, y, w, h, f, argb(mix(PANEL_TINT, color, 0.14f), 0.9f * ui));
        shapeBorder(g, x, y, w, h, f, argb(color, 0.85f * ui));
        int pad = f == Frame.CUT ? 6 : h / 2 + 2;
        g.drawCenteredString(font, font.plainSubstrByWidth(text, w - 2 * pad), x + w / 2, y + (h - 8) / 2,
                argb(mix(color, 0xFFFFFF, 0.35f), ui));
    }

    public static Frame frameFor(net.phoenix.core.rebirth.Capstone cap) {
        return switch (cap) {
            case TOKAMAK, PLASMA, HONEY, ASCENSION_REACTOR -> Frame.HEX;
            case AETHER_CRUCIBLE, SCULK_CORTEX, PHOENIX_INFUSER -> Frame.SHIELD;
            case ENGINE, NULL_WELL, STELLAR_FORGE, ANTIMATTER_COLLIDER -> Frame.DIAMOND;
            case TESLA, CONTINUUM -> Frame.CUT;
        };
    }
}
