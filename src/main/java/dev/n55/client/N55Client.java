package dev.n55.client;

import dev.n55.client.config.ConfigManager;
import dev.n55.client.core.CategoryManager;
import dev.n55.client.core.KeybindManager;
import dev.n55.client.core.ModuleManager;
import dev.n55.client.gui.N55TitleScreen;
import dev.n55.client.hud.HudManager;
import dev.n55.client.hud.HudModules;
import dev.n55.client.module.*;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screen.TitleScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class N55Client implements ClientModInitializer {
    public static final String NAME = "55N Client";
    public static final String ID = "n55client";
    public static final Logger LOGGER = LoggerFactory.getLogger(ID);

    private static ModuleManager modules;
    private static CategoryManager categories;
    private static KeybindManager keybinds;
    private static ConfigManager config;

    public static ModuleManager modules() { return modules; }
    public static CategoryManager categories() { return categories; }
    public static KeybindManager keybinds() { return keybinds; }
    public static ConfigManager config() { return config; }

    @Override
    public void onInitializeClient() {
        modules = new ModuleManager();
        categories = new CategoryManager(modules);
        keybinds = new KeybindManager(modules);

        modules.register(new ClickGuiModule());
        modules.register(new HudEditorModule());
        modules.register(new SprintModule());
        modules.register(new ToggleSneakModule());
        modules.register(new AutoWalkModule());
        modules.register(new InventoryMoveModule());
        modules.register(new AutoTotemModule());
        modules.register(new AutoRespawnModule());
        modules.register(new BaseFinderModule());
        modules.register(new FullbrightModule());
        modules.register(new EspModule.PlayerEsp());
        modules.register(new EspModule.EntityEsp());
        modules.register(new EspModule.ItemEsp());
        HudModules.registerAll(modules);

        config = new ConfigManager(modules);
        config.init();
        new HudManager().init();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            keybinds.tick(client);
            modules.tick(client);
            if (ClickGuiModule.customMenu() && client.currentScreen instanceof TitleScreen) {
                client.setScreen(new N55TitleScreen());
            }
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> config.save());

        LOGGER.info("{} loaded ({} modules)", NAME, modules.all().size());
    }
}
