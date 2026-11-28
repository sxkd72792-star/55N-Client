package dev.n55.client.module;

import dev.n55.client.core.Category;
import dev.n55.client.core.Module;
import net.minecraft.client.MinecraftClient;

public final class AutoWalkModule extends Module {
    public AutoWalkModule() {
        super("AutoWalk", "Walks forward automatically.", Category.MOVEMENT);
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (client.player == null || client.currentScreen != null) return;
        client.options.forwardKey.setPressed(true);
    }

    @Override
    protected void onDisable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options != null) mc.options.forwardKey.setPressed(false);
    }
}
