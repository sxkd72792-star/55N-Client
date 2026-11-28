package dev.n55.client.hud;

import dev.n55.client.core.Category;
import dev.n55.client.gui.Gfx;
import dev.n55.client.core.Module;
import dev.n55.client.setting.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

/** A module that draws a movable element on the in-game HUD. */
public abstract class HudModule extends Module {
    protected final Setting.Mode color = add(new Setting.Mode("Color", "Purple", "Purple", "Blue", "Silver", "White", "Gold"));
    protected final Setting.Bool background = add(new Setting.Bool("Background", true));
    protected final Setting.Num posX;
    protected final Setting.Num posY;
    /** Size from the last draw; used by the HUD editor for hit-testing. */
    public int width = 60, height = 12;

    protected HudModule(String name, String description, Category category, int defX, int defY, boolean defaultOn) {
        super(name, description, category);
        posX = add(new Setting.Num("X", defX, 0, 10000, 1).hidden());
        posY = add(new Setting.Num("Y", defY, 0, 10000, 1).hidden());
        if (defaultOn) setEnabled(true);
    }

    public int x() { return (int) Math.round(posX.get()); }
    public int y() { return (int) Math.round(posY.get()); }

    public void setPos(int x, int y) {
        posX.set((double) x);
        posY.set((double) y);
    }

    public abstract void render(DrawContext ctx, MinecraftClient mc);

    protected int textColor() {
        return switch (color.get()) {
            case "Blue" -> 0xFF2E8BFF;
            case "Silver" -> 0xFFC0C8D4;
            case "White" -> 0xFFFFFFFF;
            case "Gold" -> 0xFFFFC857;
            default -> 0xFFB44CFF;
        };
    }

    protected void drawLines(DrawContext ctx, MinecraftClient mc, List<String> lines) {
        TextRenderer tr = mc.textRenderer;
        int w = 0;
        for (String s : lines) w = Math.max(w, tr.getWidth(s));
        width = w + 9;
        height = lines.size() * 10 + 4;
        int x = x(), y = y();
        if (background.get()) {
            Gfx.rrect(ctx, x, y, width, height, 4, 0xB00E0E16);
            ctx.fill(x + 1, y + 4, x + 3, y + height - 4, textColor());
        }
        int ty = y + 3;
        for (String s : lines) {
            ctx.drawText(tr, s, x + 5, ty, textColor(), true);
            ty += 10;
        }
    }
}
