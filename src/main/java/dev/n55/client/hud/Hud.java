package dev.n55.client.hud;

import dev.n55.client.N55Client;
import dev.n55.client.core.Module;
import dev.n55.client.core.Theme;
import dev.n55.client.gui.Gfx;
import dev.n55.client.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

public final class Hud {
    private Hud() {
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Modules.HudModule h = Modules.HudModule.INSTANCE;
        if (h == null || !h.isEnabled() || mc.player == null || mc.options.hudHidden) return;
        Theme t = Theme.current;
        int sw = ctx.getScaledWindowWidth();
        int y = 4;

        if (h.watermark.get()) {
            String a = "55N";
            String b = " | " + mc.getCurrentFps() + " fps";
            int w = Gfx.width(a) + Gfx.width(b) + 10;
            ctx.fill(4, y, 4 + w, y + 15, t.panel());
            ctx.fill(4, y, 4 + w, y + 1, t.accent());
            Gfx.text(ctx, a, 9, y + 4, t.accent());
            Gfx.text(ctx, b, 9 + Gfx.width(a), y + 4, t.text());
            y += 19;
        }

        if (h.coords.get()) {
            int x = (int) Math.floor(mc.player.getX()), yy = (int) Math.floor(mc.player.getY()), z = (int) Math.floor(mc.player.getZ());
            boolean nether = mc.world != null && mc.world.getRegistryKey() == World.NETHER;
            String main = "XYZ " + x + " " + yy + " " + z;
            String alt = nether ? "Overworld " + x * 8 + " " + z * 8 : "Nether " + x / 8 + " " + z / 8;
            int w = Math.max(Gfx.width(main), Gfx.width(alt)) + 10;
            ctx.fill(4, y, 4 + w, y + 25, t.panel());
            ctx.fill(4, y, 5, y + 25, t.accent());
            Gfx.text(ctx, main, 9, y + 3, t.text());
            Gfx.text(ctx, alt, 9, y + 14, Gfx.alpha(t.text(), 0.65f));
            y += 29;
        }

        if (Modules.BaseFinder.INSTANCE != null && Modules.BaseFinder.INSTANCE.isEnabled()) {
            for (String s : new ArrayList<>(Modules.BaseFinder.RESULTS)) {
                int w = Gfx.width(s) + 10;
                ctx.fill(4, y, 4 + w, y + 13, t.panel());
                ctx.fill(4, y, 5, y + 13, t.accent2());
                Gfx.text(ctx, s, 9, y + 3, t.text());
                y += 14;
            }
        }

        if (h.moduleList.get()) {
            List<Module> on = new ArrayList<>();
            for (Module m : N55Client.MODULES.all()) if (m.toggleable() && m.isEnabled() && m != h) on.add(m);
            on.sort((a, b) -> Gfx.width(b.name) - Gfx.width(a.name));
            int ry = 4;
            for (int i = 0; i < on.size(); i++) {
                String n = on.get(i).name;
                int w = Gfx.width(n) + 8;
                int col = Gfx.lerp(t.accent(), t.accent2(), on.size() <= 1 ? 0 : i / (float) (on.size() - 1));
                ctx.fill(sw - w - 3, ry, sw - 1, ry + 12, t.panel());
                ctx.fill(sw - 3, ry, sw - 1, ry + 12, col);
                Gfx.text(ctx, n, sw - w, ry + 2, col);
                ry += 12;
            }
        }
    }
}
