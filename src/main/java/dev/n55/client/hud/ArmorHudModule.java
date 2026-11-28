package dev.n55.client.hud;

import dev.n55.client.core.Category;
import dev.n55.client.gui.Gfx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

public final class ArmorHudModule extends HudModule {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    public ArmorHudModule() {
        super("Armor HUD", "Shows your armor and its durability.", Category.RENDER, 4, 200, false);
    }

    @Override
    public void render(DrawContext ctx, MinecraftClient mc) {
        if (mc.player == null) return;
        width = SLOTS.length * 18 + 4;
        height = 22;
        int x = x(), y = y();
        if (background.get()) {
            Gfx.rrect(ctx, x, y, width, height, 4, 0xB00E0E16);
            ctx.fill(x + 4, y + height - 2, x + width - 4, y + height - 1, textColor());
        }
        int ix = x + 2;
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = mc.player.getEquippedStack(slot);
            if (!stack.isEmpty()) {
                ctx.drawItem(stack, ix, y + 2);
                ctx.drawStackOverlay(mc.textRenderer, stack, ix, y + 2);
            }
            ix += 18;
        }
    }
}
