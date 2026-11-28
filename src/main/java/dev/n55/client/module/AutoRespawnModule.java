package dev.n55.client.module;

import dev.n55.client.core.Category;
import dev.n55.client.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;

public final class AutoRespawnModule extends Module {
    public AutoRespawnModule() {
        super("AutoRespawn", "Respawns you right away when you die.", Category.PLAYER);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player != null && mc.currentScreen instanceof DeathScreen) {
            mc.player.requestRespawn();
        }
    }
}
