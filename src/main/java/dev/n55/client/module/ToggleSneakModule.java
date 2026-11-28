package dev.n55.client.module;

import dev.n55.client.core.Category;
import dev.n55.client.core.Module;
import net.minecraft.client.MinecraftClient;

/** While enabled you stay sneaking without holding the key. */
public final class ToggleSneakModule extends Module {
    public ToggleSneakModule() {
        super("ToggleSneak", "Keeps you sneaking without holding the key.", Category.MOVEMENT);
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (client.player == null || client.currentScreen != null) return;
        client.options.sneakKey.setPressed(true);
    }

    @Override
    protected void onDisable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options != null) mc.options.sneakKey.setPressed(false);
    }
}
