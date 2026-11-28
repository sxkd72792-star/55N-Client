package dev.n55.client.core;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;

/** Polls GLFW directly so module keybinds don't depend on vanilla KeyBinding categories. */
public final class KeybindManager {
    private final ModuleManager modules;
    private Set<Integer> previous = new HashSet<>();

    public KeybindManager(ModuleManager modules) { this.modules = modules; }

    public void tick(MinecraftClient client) {
        if (client.getWindow() == null) return;
        long handle = client.getWindow().getHandle();
        Set<Integer> now = new HashSet<>();
        for (Module m : modules.all()) {
            int k = m.getKey();
            if (k <= 0 || k > GLFW.GLFW_KEY_LAST) continue;
            if (GLFW.glfwGetKey(handle, k) == GLFW.GLFW_PRESS) now.add(k);
        }
        if (client.currentScreen == null) {
            for (Module m : modules.all()) {
                int k = m.getKey();
                if (k > 0 && now.contains(k) && !previous.contains(k)) m.toggle();
            }
        }
        previous = now;
    }

    public static String keyName(int key) {
        if (key <= 0) return "NONE";
        switch (key) {
            case GLFW.GLFW_KEY_RIGHT_SHIFT: return "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_SHIFT: return "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_CONTROL: return "RCTRL";
            case GLFW.GLFW_KEY_LEFT_CONTROL: return "LCTRL";
            case GLFW.GLFW_KEY_RIGHT_ALT: return "RALT";
            case GLFW.GLFW_KEY_LEFT_ALT: return "LALT";
            case GLFW.GLFW_KEY_SPACE: return "SPACE";
            case GLFW.GLFW_KEY_TAB: return "TAB";
            case GLFW.GLFW_KEY_ENTER: return "ENTER";
            default: break;
        }
        if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F12) return "F" + (key - GLFW.GLFW_KEY_F1 + 1);
        String n = GLFW.glfwGetKeyName(key, 0);
        return n != null ? n.toUpperCase() : "KEY" + key;
    }
}
