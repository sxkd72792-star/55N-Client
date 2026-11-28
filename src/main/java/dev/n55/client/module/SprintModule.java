package dev.n55.client.module;

import dev.n55.client.core.Category;
import dev.n55.client.core.Module;
import dev.n55.client.setting.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

/** Holds sprint while the forward key is pressed. Uses normal client input only. */
public final class SprintModule extends Module {
    private final Setting.Bool hungerCheck = add(new Setting.Bool("Hunger check", true));

    public SprintModule() {
        super("Sprint", "Automatically sprints while moving forward.", Category.MOVEMENT);
    }

    @Override
    public void onTick(MinecraftClient client) {
        ClientPlayerEntity p = client.player;
        if (p == null || client.currentScreen != null) return;
        if (!client.options.forwardKey.isPressed() || p.isSneaking() || p.horizontalCollision) return;
        if (hungerCheck.get() && p.getHungerManager().getFoodLevel() <= 6 && !p.getAbilities().allowFlying) return;
        p.setSprinting(true);
    }
}
