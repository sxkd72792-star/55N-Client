package dev.n55.client;

import dev.n55.client.core.Config;
import dev.n55.client.core.ModuleManager;
import dev.n55.client.core.Theme;
import dev.n55.client.gui.ClickGuiScreen;
import dev.n55.client.gui.N55TitleScreen;
import dev.n55.client.hud.Hud;
import dev.n55.client.module.Extra;
import dev.n55.client.module.Modules;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class N55Client implements ClientModInitializer {
    public static final String NAME = "55N Client";
    public static final String ID = "n55client";
    public static final Logger LOGGER = LoggerFactory.getLogger(ID);
    public static ModuleManager MODULES;

    private boolean shiftDown, wasGui;

    @Override
    public void onInitializeClient() {
        MODULES = new ModuleManager();
        MODULES.register(new Modules.ClientModule());
        MODULES.register(new Modules.HudModule());
        MODULES.register(new Modules.Sprint());
        MODULES.register(new Modules.AutoRespawn());
        MODULES.register(new Modules.AutoTotem());
        MODULES.register(new Extra.KillAura());
        MODULES.register(new Extra.Speed());
        MODULES.register(new Extra.Flight());
        MODULES.register(new Extra.Step());
        MODULES.register(new Modules.Fullbright());
        MODULES.register(new Modules.Esp());
        MODULES.register(new Modules.Nametags());
        MODULES.register(new Modules.BaseFinder());
        MODULES.register(new Extra.Nuker());

        if (!Config.load(MODULES)) {
            Modules.HudModule.INSTANCE.setEnabled(true);
        }

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(c -> Config.save());
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> Hud.render(ctx));
        LOGGER.info("{} loaded", NAME);
    }

    private void tick(MinecraftClient mc) {
        Theme.select(Modules.ClientModule.INSTANCE.theme.get());

        long win = mc.getWindow().getHandle();
        boolean k = GLFW.glfwGetKey(win, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        if (k && !shiftDown) {
            if (mc.currentScreen == null) mc.setScreen(new ClickGuiScreen());
            else if (mc.currentScreen instanceof ClickGuiScreen) mc.setScreen(null);
        }
        shiftDown = k;

        if (mc.currentScreen instanceof TitleScreen && Modules.ClientModule.INSTANCE.customMenu.get()) {
            mc.setScreen(new N55TitleScreen());
        }

        for (dev.n55.client.core.Module m : MODULES.all()) {
            if (m.key < 0 || !m.toggleable()) continue;
            boolean down = GLFW.glfwGetKey(win, m.key) == GLFW.GLFW_PRESS;
            if (down && !m.keyDown && mc.currentScreen == null) m.toggle();
            m.keyDown = down;
        }

        boolean gui = mc.currentScreen instanceof ClickGuiScreen;
        if (wasGui && !gui) Config.save();
        wasGui = gui;

        MODULES.tick();
    }
}
