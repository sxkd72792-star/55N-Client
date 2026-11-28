package dev.n55.client.hud;

import dev.n55.client.core.Category;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Round compass that rotates with your view. */
public final class CompassHudModule extends HudModule {
    private static final int R = 34;

    public CompassHudModule() {
        super("Compass", "Round compass showing N/E/S/W.", dev.n55.client.core.Category.WORLD, 4, 200, false);
    }

    @Override
    public void render(DrawContext ctx, MinecraftClient mc) {
        if (mc.player == null) return;
        width = R * 2 + 6;
        height = R * 2 + 6;
        int cx = x() + R + 3, cy = y() + R + 3;
        int col = textColor();
        for (int dy = -R; dy <= R; dy++) {
            int dx = (int) Math.round(Math.sqrt(R * R - dy * dy));
            if (background.get()) ctx.fill(cx - dx, cy + dy, cx + dx, cy + dy + 1, 0xA0101018);
        }
        for (int deg = 0; deg < 360; deg += 6) {
            double a = Math.toRadians(deg);
            int rx = cx + (int) Math.round(Math.sin(a) * R), ry = cy - (int) Math.round(Math.cos(a) * R);
            ctx.fill(rx, ry, rx + 1, ry + 1, 0xFF3A3A50);
        }
        String[] letters = {"S", "W", "N", "E"};
        float[] worldYaw = {0f, 90f, 180f, -90f};
        for (int i = 0; i < 4; i++) {
            double a = Math.toRadians(worldYaw[i] - mc.player.getYaw());
            int lx = cx + (int) Math.round(Math.sin(a) * (R - 10));
            int ly = cy - (int) Math.round(Math.cos(a) * (R - 10));
            int c = letters[i].equals("N") ? 0xFFFF5555 : col;
            ctx.drawText(mc.textRenderer, letters[i], lx - mc.textRenderer.getWidth(letters[i]) / 2, ly - 4, c, true);
        }
        ctx.fill(cx - 1, cy - 8, cx + 1, cy, col);
        ctx.fill(cx - 2, cy - 6, cx + 2, cy - 4, col);
    }
}
