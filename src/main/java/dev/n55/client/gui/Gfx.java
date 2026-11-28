package dev.n55.client.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class Gfx {
    private Gfx() {
    }

    private static final String[] FIVE = {"#####", "#....", "####.", "....#", "....#", "#...#", ".###."};
    private static final String[] N = {"#...#", "##..#", "##..#", "#.#.#", "#..##", "#..##", "#...#"};

    public static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = (a >>> 24) & 0xFF, ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int ba = (b >>> 24) & 0xFF, br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16)
                | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    public static int alpha(int c, float a) {
        int al = (int) (((c >>> 24) & 0xFF) * Math.max(0f, Math.min(1f, a)));
        return (al << 24) | (c & 0xFFFFFF);
    }

    public static void text(DrawContext ctx, String s, int x, int y, int color) {
        ctx.drawText(MinecraftClient.getInstance().textRenderer, s, x, y, color, true);
    }

    public static int width(String s) {
        return MinecraftClient.getInstance().textRenderer.getWidth(s);
    }

    public static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public static void disc(DrawContext ctx, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int w = (int) Math.sqrt((double) r * r - (double) dy * dy);
            ctx.fill(cx - w, cy + dy, cx + w, cy + dy + 1, color);
        }
    }

    /** Pyramid with a lit left face, a shaded right face and a coloured edge. */
    public static void pyramid(DrawContext ctx, int cx, int baseY, int w, int h, int color, int edge) {
        int dark = lerp(color, 0xFF000000, 0.35f);
        for (int i = 0; i < h; i++) {
            int half = Math.max(1, (w / 2) * (i + 1) / h);
            int y = baseY - h + i;
            ctx.fill(cx - half, y, cx, y + 1, color);
            ctx.fill(cx, y, cx + half, y + 1, dark);
            ctx.fill(cx - half, y, cx - half + 1, y + 1, edge);
            ctx.fill(cx + half - 1, y, cx + half, y + 1, edge);
        }
        ctx.fill(cx - w / 2, baseY - 1, cx + w / 2, baseY, edge);
    }

    public static int logoWidth(int s) {
        return 26 * s;
    }

    /** Pyramid icon + pixel "55N". Cell size s. */
    public static void logo(DrawContext ctx, int x, int y, int s, int c1, int c2) {
        pyramid(ctx, x + 7 * s / 2, y + 7 * s, 7 * s, 7 * s, lerp(c1, 0xFF000000, 0.25f), c1);
        int gx = x + 9 * s;
        String[][] glyphs = {FIVE, FIVE, N};
        for (String[] g : glyphs) {
            for (int r = 0; r < 7; r++) {
                int col = lerp(c1, c2, r / 6f);
                for (int c = 0; c < 5; c++) {
                    if (g[r].charAt(c) == '#') ctx.fill(gx + c * s, y + r * s, gx + (c + 1) * s, y + (r + 1) * s, col);
                }
            }
            gx += 6 * s;
        }
    }
}
