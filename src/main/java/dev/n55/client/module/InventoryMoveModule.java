package dev.n55.client.module;

import dev.n55.client.core.Category;
import dev.n55.client.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;

/** Lets you keep walking (W/A/S/D/Space) while an inventory or container is open. */
public final class InventoryMoveModule extends Module {
    public InventoryMoveModule() {
        super("InventoryMove", "Move with W/A/S/D/Space while inventories are open.", Category.MOVEMENT);
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (client.player == null || client.getWindow() == null) return;
        if (!(client.currentScreen instanceof HandledScreen<?>) || client.currentScreen instanceof CreativeInventoryScreen) return;
        long h = client.getWindow().getHandle();
        set(h, client.options.forwardKey, GLFW.GLFW_KEY_W);
        set(h, client.options.backKey, GLFW.GLFW_KEY_S);
        set(h, client.options.leftKey, GLFW.GLFW_KEY_A);
        set(h, client.options.rightKey, GLFW.GLFW_KEY_D);
        set(h, client.options.jumpKey, GLFW.GLFW_KEY_SPACE);
    }

    private static void set(long window, KeyBinding binding, int key) {
        binding.setPressed(GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS);
    }
}
