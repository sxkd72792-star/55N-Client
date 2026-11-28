package dev.n55.client.gui;

import net.minecraft.client.gui.DrawContext;

/** Small 2D drawing helpers (rounded rectangles, logo, pyramids). */
public final class Gfx {
    private Gfx() {}

    private static final int[][] GLYPH_5 = {{1,1,1,1,1},{1,0,0,0,0},{1,1,1,1,0},{0,0,0,0,1},{0,0,0,0,1},{1,0,0,0,1},{0,1,1,1,0}};
    private static final int[][] GLYPH_N = {{1,0,0,0,1},{1,1,0,0,1},{1,0,1,0,1},{1,0,0,1,1},{1,0,0,0,1},{1,0,0,0,1},{1,0,0,0,1}};

    public static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = 0;
        for (int s = 24; s >= 0; s -= 8) {
            int ca = (a >> s) & 0xFF, cb = (b >> s) & 0xFF;
            r |= (ca + Math.round((cb - ca) * t)) << s;
        }
        return r;
    }

    public static int alpha(int rgb, int a) { return (a << 24) | (rgb & 0xFFFFFF); }

    public static void rrect(DrawContext c, int x, int y, int w, int h, int r, int col) {
        if (w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        c.fill(x, y + r, x + w, y + h - r, col);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, col);
            c.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, col);
        }
    }

    public static void rrectBorder(DrawContext c, int x, int y, int w, int h, int r, int fill, int border) {
        rrect(c, x, y, w, h, r, border);
        rrect(c, x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1), fill);
    }

    public static void rect(DrawContext c, int x, int y, int w, int h, int col) {
        c.fill(x, y, x + w, y + h, col);
    }

    public static void glow(DrawContext c, int x, int y, int w, int h, int c1, int c2) {
        for (int i = 1; i <= 5; i++) {
            int a = (0x60 >> (i - 1)) & 0xFF;
            int p = alpha(c1, a), b = alpha(c2, a);
            c.fill(x - i, y - i, x + w + i, y - i + 1, p);
            c.fill(x - i, y - i, x - i + 1, y + h + i, p);
            c.fill(x - i, y + h + i - 1, x + w + i, y + h + i, b);
            c.fill(x + w + i - 1, y - i, x + w + i, y + h + i, b);
        }
    }

    /** Pixel-block "55N" logo. Returns its width. */
    public static int logo(DrawContext ctx, int x, int y, int px, int c1, int c2) {
        int[][][] glyphs = {GLYPH_5, GLYPH_5, GLYPH_N};
        int gx = x;
        for (int[][] g : glyphs) {
            for (int r = 0; r < g.length; r++) {
                int col = lerp(c1, c2, r / 6f);
                for (int c = 0; c < g[r].length; c++) {
                    if (g[r][c] == 0) continue;
                    ctx.fill(gx + c * px + 1, y + r * px + 1, gx + c * px + px + 1, y + r * px + px + 1, alpha(c1, 0x60));
                    ctx.fill(gx + c * px, y + r * px, gx + c * px + px, y + r * px + px, col);
                }
            }
            gx += 5 * px + Math.max(2, px);
        }
        return gx - x;
    }

    /** Filled pyramid with a lit left face and a shaded right face. Apex at (ax, ay). */
    public static void pyramid(DrawContext c, int ax, int ay, int halfWidth, int height,
                               int leftTop, int leftBottom, int rightTop, int rightBottom, int edge) {
        for (int r = 0; r < height; r++) {
            float t = r / (float) height;
            int half = Math.max(1, halfWidth * (r + 1) / height);
            c.fill(ax - half, ay + r, ax, ay + r + 1, lerp(leftTop, leftBottom, t));
            c.fill(ax, ay + r, ax + half, ay + r + 1, lerp(rightTop, rightBottom, t));
            c.fill(ax - half, ay + r, ax - half + 1, ay + r + 1, edge);
            c.fill(ax + half - 1, ay + r, ax + half, ay + r + 1, edge);
        }
    }

    public static void disc(DrawContext c, int cx, int cy, int radius, int col) {
        for (int dy = -radius; dy <= radius; dy++) {
            int dx = (int) Math.round(Math.sqrt(Math.max(0, radius * radius - dy * dy)));
            c.fill(cx - dx, cy + dy, cx + dx, cy + dy + 1, col);
        }
    }
}
