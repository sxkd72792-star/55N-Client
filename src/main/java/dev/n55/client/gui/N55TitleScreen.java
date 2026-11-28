package dev.n55.client.gui;

import dev.n55.client.module.ClickGuiModule;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 55N Client main menu: night desert with pyramids, stars and a glowing moon. */
public final class N55TitleScreen extends Screen {
    private record Btn(int x, int y, int w, int h, String label, Runnable action) {
        boolean contains(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private static final int GOLD = 0xFFE8B04B;
    private final List<Btn> buttons = new ArrayList<>();
    private final float[] starX = new float[110];
    private final float[] starY = new float[110];
    private final long start = System.currentTimeMillis();

    public N55TitleScreen() {
        super(Text.literal("55N Client"));
        Random r = new Random(55);
        for (int i = 0; i < starX.length; i++) {
            starX[i] = r.nextFloat();
            starY[i] = r.nextFloat() * 0.62f;
        }
    }

    @Override public boolean shouldPause() { return false; }
    @Override public boolean shouldCloseOnEsc() { return false; }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        buttons.clear();
        long t = System.currentTimeMillis() - start;
        float fade = Math.min(1f, t / 700f);
        int a1 = ClickGuiModule.primary(), a2 = ClickGuiModule.secondary();

        // sky
        for (int y = 0; y < height; y += 3) {
            ctx.fill(0, y, width, y + 3, Gfx.lerp(0xFF04030A, 0xFF1D0B3A, y / (float) height));
        }
        // stars
        for (int i = 0; i < starX.length; i++) {
            float tw = 0.5f + 0.5f * (float) Math.sin(t * 0.002 + i * 1.7);
            int a = 70 + (int) (150 * tw);
            int sx = (int) (starX[i] * width), sy = (int) (starY[i] * height);
            int size = (i % 9 == 0) ? 2 : 1;
            ctx.fill(sx, sy, sx + size, sy + size, Gfx.alpha(0xFFFFFF, a));
        }
        // moon with glow
        int mx0 = (int) (width * 0.80f), my0 = (int) (height * 0.20f);
        float pulse = 0.5f + 0.5f * (float) Math.sin(t * 0.0015);
        Gfx.disc(ctx, mx0, my0, 52, Gfx.alpha(a1, 0x10 + (int) (14 * pulse)));
        Gfx.disc(ctx, mx0, my0, 40, Gfx.alpha(a1, 0x1C));
        Gfx.disc(ctx, mx0, my0, 26, 0xFFF2E3B3);
        Gfx.disc(ctx, mx0 + 7, my0 - 4, 24, 0xFFE9D79C);

        // pyramids
        int ground = (int) (height * 0.74f);
        drawPyramid(ctx, (int) (width * 0.50f), (int) (height * 0.30f), (int) (height * 0.30f), ground, 1.0f);
        drawPyramid(ctx, (int) (width * 0.18f), (int) (height * 0.52f), (int) (height * 0.17f), ground, 0.9f);
        drawPyramid(ctx, (int) (width * 0.84f), (int) (height * 0.56f), (int) (height * 0.14f), ground, 0.85f);

        // dunes
        for (int x = 0; x < width; x += 3) {
            int dy = (int) (7 * Math.sin(x * 0.018) + 4 * Math.sin(x * 0.05 + 1.3));
            ctx.fill(x, ground + dy, x + 3, height, 0xFF0D0818);
            ctx.fill(x, ground + dy, x + 3, ground + dy + 1, Gfx.alpha(GOLD, 0x50));
        }

        // logo
        int px = 7;
        int logoW = 3 * 5 * px + 2 * px;
        int lx = (width - logoW) / 2, ly = (int) (height * 0.08f);
        Gfx.logo(ctx, lx, ly, px, a1, a2);
        String sub = "C   L   I   E   N   T";
        ctx.drawText(textRenderer, sub, (width - textRenderer.getWidth(sub)) / 2, ly + 7 * px + 12, 0xFFC0C8D4, true);
        String tag = "Minecraft 1.21.11";
        ctx.drawText(textRenderer, tag, (width - textRenderer.getWidth(tag)) / 2, ly + 7 * px + 26, GOLD, false);

        // buttons
        int bw = 210, bh = 24, gap = 8;
        int by = (int) (height * 0.46f);
        int bx = (width - bw) / 2;
        String[] labels = {"Singleplayer", "Multiplayer", "Options", "Quit"};
        Runnable[] actions = {
                () -> client.setScreen(new SelectWorldScreen(this)),
                () -> client.setScreen(new MultiplayerScreen(this)),
                () -> client.setScreen(new OptionsScreen(this, client.options)),
                () -> client.scheduleStop()
        };
        for (int i = 0; i < labels.length; i++) {
            float local = Math.max(0f, Math.min(1f, (t - 150f * i) / 500f));
            int y = by + i * (bh + gap) + Math.round((1f - local) * 14);
            boolean hov = mouseX >= bx && mouseX < bx + bw && mouseY >= y && mouseY < y + bh;
            int border = Gfx.lerp(0xFF2A2A3A, hov ? a2 : a1, hov ? 1f : 0.55f);
            if (hov) Gfx.glow(ctx, bx, y, bw, bh, a1, a2);
            Gfx.rrectBorder(ctx, bx, y, bw, bh, 8, hov ? 0xE01A1430 : 0xD00C0A16, Gfx.alpha(border, (int) (255 * local)));
            int col = Gfx.alpha(hov ? 0xFFFFFF : 0xC0C8D4, (int) (255 * local));
            ctx.drawText(textRenderer, labels[i], bx + (bw - textRenderer.getWidth(labels[i])) / 2, y + (bh - 8) / 2, col, false);
            buttons.add(new Btn(bx, y, bw, bh, labels[i], actions[i]));
        }

        ctx.drawText(textRenderer, "55N Client", 8, height - 14, 0xFF7C8494, false);
        String fab = "Fabric";
        ctx.drawText(textRenderer, fab, width - 8 - textRenderer.getWidth(fab), height - 14, 0xFF7C8494, false);
    }

    private void drawPyramid(DrawContext ctx, int ax, int ay, int h, int ground, float shade) {
        int hw = (int) (h * 1.05f);
        int drawH = Math.min(h, ground - ay);
        Gfx.pyramid(ctx, ax, ay, hw * drawH / Math.max(1, h), drawH,
                Gfx.lerp(0xFF000000, 0xFF7A48C8, shade), Gfx.lerp(0xFF000000, 0xFF2D1A58, shade),
                Gfx.lerp(0xFF000000, 0xFF2A1757, shade), Gfx.lerp(0xFF000000, 0xFF0F0820, shade),
                Gfx.alpha(GOLD, 0xC0));
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return true;
        for (Btn b : buttons) {
            if (b.contains(click.x(), click.y())) {
                b.action().run();
                return true;
            }
        }
        return true;
    }
}
