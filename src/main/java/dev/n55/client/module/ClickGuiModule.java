package dev.n55.client.module;

import dev.n55.client.core.Category;
import dev.n55.client.core.Module;
import dev.n55.client.gui.ClickGuiScreen;
import dev.n55.client.setting.Setting;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public final class ClickGuiModule extends Module {
    private static ClickGuiModule instance;

    private final Setting.Mode theme = add(new Setting.Mode("Theme", "Neon", "Neon", "Sand", "Ocean"));
    private final Setting.Num speed = add(new Setting.Num("Animation speed", 1.0, 0.5, 2.0, 0.1));
    private final Setting.Bool menu = add(new Setting.Bool("Custom main menu", true));

    public ClickGuiModule() {
        super("ClickGUI", "Opens the 55N menu.", Category.CLIENT);
        instance = this;
        setKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
        this.persistEnabled = false;
    }

    public static int primary() {
        if (instance == null) return 0xFFA020F0;
        return switch (instance.theme.get()) {
            case "Sand" -> 0xFFE8B04B;
            case "Ocean" -> 0xFF2E8BFF;
            default -> 0xFFA020F0;
        };
    }

    public static int secondary() {
        if (instance == null) return 0xFF2E8BFF;
        return switch (instance.theme.get()) {
            case "Sand" -> 0xFFFF7A3D;
            case "Ocean" -> 0xFF2EE6D6;
            default -> 0xFF2E8BFF;
        };
    }

    public float animSpeed() { return speed.get().floatValue(); }

    public static boolean customMenu() { return instance == null || instance.menu.get(); }

    @Override
    protected void onEnable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.setScreen(new ClickGuiScreen(this));
    }
}
