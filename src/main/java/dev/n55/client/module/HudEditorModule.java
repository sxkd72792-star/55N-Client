package dev.n55.client.module;

import dev.n55.client.core.Category;
import dev.n55.client.core.Module;
import dev.n55.client.hud.HudEditorScreen;
import net.minecraft.client.MinecraftClient;

public final class HudEditorModule extends Module {
    public HudEditorModule() {
        super("HUD Editor", "Drag HUD elements to move them.", Category.CLIENT);
        this.persistEnabled = false;
    }

    @Override
    protected void onEnable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.setScreen(new HudEditorScreen(this));
    }
}
