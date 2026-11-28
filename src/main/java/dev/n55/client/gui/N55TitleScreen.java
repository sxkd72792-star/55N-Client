package dev.n55.client.gui;

import dev.n55.client.core.Theme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.Random;

/** Night desert main menu: stars, moon, pyramids with gold edges. Can be turned off in Client > Custom main menu. */
public class N55TitleScreen extends Screen {
    private static final int STARS = 140;
    private static final float[] SX = new float[STARS], SY = new float[STARS], SP = new float[STARS];

    static {
        Random r = new Random(55);
        for (int i = 0; i < STARS; i++) {
            SX[i] = r.nextFloat();
            SY[i] = r.nextFloat() * 0.6f;
            SP[i] = r.nextFloat() * 6.28f;
        }
    }

    private final long t0 = System.currentTimeMillis();
    private boolean lDown = true;

    public N55TitleScreen() {
        super(Text.literal("55N Client"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        Theme t = Theme.current;
        float time = (System.currentTimeMillis() - t0) / 1000f;

        ctx.fillGradient(0, 0, width, height, 0xFF04061A, 0xFF241046);

        for (int i = 0; i < STARS; i++) {
            int x = (int) (SX[i] * width), y = (int) (SY[i] * height);
            float tw = 0.5f + 0.5f * (float) Math.sin(time * 1.5f + SP[i]);
            int a = (int) (80 + 175 * tw);
            int sz = i % 7 == 0 ? 2 : 1;
            ctx.fill(x, y, x + sz, y + sz, (a << 24) | 0xFFFFFF);
        }

        int mcx = (int) (width * 0.8f), mcy = (int) (height * 0.2f);
        Gfx.disc(ctx, mcx, mcy, 34, 0x14FFFFFF);
        Gfx.disc(ctx, mcx, mcy, 28, 0x22FFFFFF);
        Gfx.disc(ctx, mcx, mcy, 21, 0xFFF4F1DE);
        Gfx.disc(ctx, mcx - 6, mcy - 4, 4, 0xFFD9D4C0);
        Gfx.disc(ctx, mcx + 7, mcy + 6, 3, 0xFFD9D4C0);

        int base = (int) (height * 0.72f);
        for (int x = 0; x < width; x += 2) {
            int h = base + 10 + (int) (Math.sin(x * 0.006 + 1.0) * 12);
            ctx.fill(x, h, x + 2, height, 0xFF2A1B22);
        }
        int pb = base + 8;
        Gfx.pyramid(ctx, (int) (width * 0.28f), pb, 130, 84, 0xFF8C6A3B, t.accent());
        Gfx.pyramid(ctx, (int) (width * 0.42f), pb + 4, 190, 120, 0xFFA07A45, t.accent());
        Gfx.pyramid(ctx, (int) (width * 0.66f), pb, 100, 64, 0xFF7A5B33, t.accent());
        for (int x = 0; x < width; x += 2) {
            int h = base + 26 + (int) (Math.sin(x * 0.009 + time * 0.05) * 14 + Math.sin(x * 0.023) * 5);
            ctx.fill(x, h, x + 2, height, 0xFF3A2814);
            ctx.fill(x, h, x + 2, h + 1, Gfx.alpha(t.accent(), 0.5f));
        }

        int s = Math.max(3, Math.min(7, width / 130));
        Gfx.logo(ctx, (width - Gfx.logoWidth(s)) / 2, (int) (height * 0.12f), s, t.accent(), t.accent2());
        String tag = "Modular Fabric client";
        Gfx.text(ctx, tag, (width - Gfx.width(tag)) / 2, (int) (height * 0.12f) + 7 * s + 8, Gfx.alpha(t.text(), 0.7f));

        long win = client.getWindow().getHandle();
        boolean l = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean lPress = l && !lDown;
        lDown = l;

        String[] labels = {"Singleplayer", "Multiplayer", "Options", "Quit"};
        int bw = 180, bh = 22;
        int startY = (int) (height * 0.12f) + 7 * s + 34;
        for (int i = 0; i < labels.length; i++) {
            float k = Math.max(0f, Math.min(1f, (time - 0.12f * i) / 0.5f));
            float e = 1f - (1f - k) * (1f - k);
            int bx = (width - bw) / 2 + (int) ((1f - e) * 60f * (i % 2 == 0 ? -1 : 1));
            int by = startY + i * (bh + 6);
            boolean over = e >= 1f && Gfx.in(mx, my, bx, by, bw, bh);
            int bg = over ? Gfx.alpha(t.accent(), 0.85f) : Gfx.alpha(t.panel(), e);
            ctx.fill(bx, by, bx + bw, by + bh, bg);
            ctx.fill(bx, by + bh - 1, bx + bw, by + bh, Gfx.alpha(t.accent(), e));
            ctx.fill(bx, by, bx + 2, by + bh, Gfx.alpha(t.accent2(), e));
            Gfx.text(ctx, labels[i], bx + (bw - Gfx.width(labels[i])) / 2, by + 7,
                    over ? 0xFF000000 : Gfx.alpha(t.text(), e));
            if (over && lPress) click(i);
        }

        Gfx.text(ctx, "55N Client 0.3.0  |  Minecraft 1.21.11", 6, height - 12, Gfx.alpha(t.text(), 0.5f));
        String hint = "Right Shift in-game: ClickGUI";
        Gfx.text(ctx, hint, width - Gfx.width(hint) - 6, height - 12, Gfx.alpha(t.text(), 0.5f));
    }

    private void click(int i) {
        switch (i) {
            case 0 -> client.setScreen(new SelectWorldScreen(this));
            case 1 -> client.setScreen(new MultiplayerScreen(this));
            case 2 -> client.setScreen(new OptionsScreen(this, client.options));
            case 3 -> client.scheduleStop();
            default -> {
            }
        }
    }
}
