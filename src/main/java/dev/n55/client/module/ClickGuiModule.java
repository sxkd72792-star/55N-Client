package dev.n55.client.module;

import dev.n55.client.core.Category;
import dev.n55.client.core.Module;
import dev.n55.client.gui.ClickGuiScreen;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public final class ClickGuiModule extends Module {
    public ClickGuiModule() {
        super("ClickGUI", "Opens the 55N menu.", Category.CLIENT);
        setKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
        this.persistEnabled = false;
    }

    @Override
    protected void onEnable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.setScreen(new ClickGuiScreen(this));
    }
}
