package dev.n55.client.hud;

import dev.n55.client.N55Client;
import dev.n55.client.core.Module;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

public final class HudManager {
    private boolean failedLogged;

    public void init() {
        HudRenderCallback.EVENT.register(this::onHud);
    }

    private void onHud(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden || mc.player == null || mc.world == null) return;
        for (Module m : N55Client.modules().all()) {
            if (!(m instanceof HudModule hud) || !m.isEnabled()) continue;
            try {
                hud.render(ctx, mc);
            } catch (Throwable t) {
                N55Client.LOGGER.error("HUD module '{}' failed; disabling it.", m.getName(), t);
                m.setEnabled(false);
            }
        }
    }
}
