package dev.n55.client.module;

import dev.n55.client.core.Category;
import dev.n55.client.core.Module;
import dev.n55.client.setting.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

/**
 * Keeps a totem of undying in your offhand by swapping one from your inventory.
 * Works in singleplayer; on servers it only runs if "Allow on servers" is turned on.
 */
public final class AutoTotemModule extends Module {
    private final Setting.Num delay = add(new Setting.Num("Delay (ticks)", 2, 0, 10, 1));
    private final Setting.Bool allowServers = add(new Setting.Bool("Allow on servers", false));
    private int cooldown;

    public AutoTotemModule() {
        super("AutoTotem", "Keeps a totem of undying in your offhand.", Category.COMBAT);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null || mc.currentScreen != null) return;
        if (!mc.isInSingleplayer() && !allowServers.get()) return;
        if (p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
            cooldown = 0;
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        int found = -1;
        for (int i = 0; i < 36; i++) {
            if (p.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
                found = i;
                break;
            }
        }
        if (found < 0) return;
        int slot = found < 9 ? 36 + found : found;
        mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, slot, 40, SlotActionType.SWAP, p);
        cooldown = (int) Math.round(delay.get());
    }
}
