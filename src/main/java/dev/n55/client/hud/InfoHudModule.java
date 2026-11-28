package dev.n55.client.hud;

import dev.n55.client.core.Category;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.List;
import java.util.function.Function;

/** HUD element that shows lines of text produced by a function. */
public final class InfoHudModule extends HudModule {
    private final Function<MinecraftClient, List<String>> source;

    public InfoHudModule(String name, String description, Category category, int x, int y, boolean defaultOn,
                         Function<MinecraftClient, List<String>> source) {
        super(name, description, category, x, y, defaultOn);
        this.source = source;
    }

    @Override
    public void render(DrawContext ctx, MinecraftClient mc) {
        List<String> lines = source.apply(mc);
        if (lines == null || lines.isEmpty()) return;
        drawLines(ctx, mc, lines);
    }
}
