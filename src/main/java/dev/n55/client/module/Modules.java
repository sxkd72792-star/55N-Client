package dev.n55.client.module;

import dev.n55.client.core.Category;
import dev.n55.client.core.Module;
import dev.n55.client.core.Setting;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.EnderChestBlockEntity;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Modules {
    private Modules() {
    }

    // ---------------------------------------------------------------- Client
    public static final class ClientModule extends Module {
        public static ClientModule INSTANCE;
        public final Setting.Mode theme = add(new Setting.Mode("Theme", "Neon", "Sand", "Ocean", "Anubis", "Blood"));
        public final Setting.Bool customMenu = add(new Setting.Bool("Custom main menu", true));

        public ClientModule() {
            super("Client", "Theme and menu settings. Open the GUI with Right Shift.", Category.CLIENT);
            INSTANCE = this;
        }

        @Override
        public boolean toggleable() {
            return false;
        }
    }

    public static final class HudModule extends Module {
        public static HudModule INSTANCE;
        public final Setting.Bool watermark = add(new Setting.Bool("Watermark", true));
        public final Setting.Bool coords = add(new Setting.Bool("Coordinates", true));
        public final Setting.Bool moduleList = add(new Setting.Bool("Module list", true));

        public HudModule() {
            super("HUD", "Watermark, coordinates and the active module list.", Category.CLIENT);
            INSTANCE = this;
        }
    }

    // ---------------------------------------------------------------- Player
    public static final class Sprint extends Module {
        public Sprint() {
            super("Sprint", "Sprints automatically while you walk forward.", Category.MOVEMENT);
        }

        @Override
        public void onTick() {
            if (mc.player == null) return;
            if (mc.options.forwardKey.isPressed() && !mc.player.isSneaking()) {
                mc.options.sprintKey.setPressed(true);
            }
        }
    }

    public static final class AutoRespawn extends Module {
        public AutoRespawn() {
            super("AutoRespawn", "Respawns immediately when you die.", Category.PLAYER);
        }

        @Override
        public void onTick() {
            if (mc.player != null && mc.currentScreen instanceof DeathScreen) {
                mc.player.requestRespawn();
            }
        }
    }

    // ---------------------------------------------------------------- Combat
    public static final class AutoTotem extends Module {
        public final Setting.Num delay = add(new Setting.Num("Delay (ticks)", 2, 0, 20, 1));
        public final Setting.Bool allowServers = add(new Setting.Bool("Allow on servers", false));
        private int cooldown;

        public AutoTotem() {
            super("AutoTotem", "Keeps a totem of undying in your offhand.", Category.COMBAT);
        }

        @Override
        public void onTick() {
            ClientPlayerEntity p = mc.player;
            if (p == null || mc.interactionManager == null) return;
            if (blocked(allowServers)) return;
            if (mc.currentScreen != null && !(mc.currentScreen instanceof InventoryScreen)) return;
            if (p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
                cooldown = 0;
                return;
            }
            if (cooldown++ < delay.asInt()) return;
            cooldown = 0;
            for (int i = 0; i < 36; i++) {
                if (p.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
                    int slot = i < 9 ? 36 + i : i;
                    mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, slot, 40, SlotActionType.SWAP, p);
                    return;
                }
            }
        }
    }

    // ---------------------------------------------------------------- Render
    public static final class Fullbright extends Module {
        public Fullbright() {
            super("Fullbright", "See in the dark (client-side night vision).", Category.RENDER);
        }

        @Override
        public void onTick() {
            if (mc.player == null) return;
            if (!mc.player.hasStatusEffect(StatusEffects.NIGHT_VISION)) {
                mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 100000, 0, false, false));
            }
        }

        @Override
        public void onDisable() {
            if (mc.player != null) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }

    public static final class Esp extends Module {
        public static Esp INSTANCE;
        public final Setting.Bool players = add(new Setting.Bool("Players", true));
        public final Setting.Bool mobs = add(new Setting.Bool("Hostile mobs", false));
        public final Setting.Bool items = add(new Setting.Bool("Items", false));
        public final Setting.Num distance = add(new Setting.Num("Distance", 64, 8, 256, 8));
        public final Setting.Bool allowServers = add(new Setting.Bool("Allow on servers", false));

        public Esp() {
            super("ESP", "Outlines players, hostile mobs and items through walls.", Category.RENDER);
            INSTANCE = this;
        }

        /** Called from EntityMixin. */
        public static boolean shouldGlow(Entity e) {
            Esp s = INSTANCE;
            if (s == null || !s.isEnabled()) return false;
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || e == mc.player) return false;
            if (s.blocked(s.allowServers)) return false;
            double max = s.distance.get();
            if (mc.player.squaredDistanceTo(e) > max * max) return false;
            return (s.players.get() && e instanceof PlayerEntity)
                    || (s.mobs.get() && e instanceof Monster)
                    || (s.items.get() && e instanceof ItemEntity);
        }
    }

    public static final class Nametags extends Module {
        public static Nametags INSTANCE;
        public final Setting.Bool health = add(new Setting.Bool("Health", true));
        public final Setting.Bool distance = add(new Setting.Bool("Distance", true));
        public final Setting.Bool playersOnly = add(new Setting.Bool("Players only", true));

        public Nametags() {
            super("Nametags", "Adds health and distance to name tags.", Category.RENDER);
            INSTANCE = this;
        }

        /** Called from EntityMixin. Returns null when nothing should change. */
        public static Text decorate(Entity e, Text original) {
            Nametags s = INSTANCE;
            if (s == null || !s.isEnabled() || original == null) return null;
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || e == mc.player) return null;
            if (!(e instanceof LivingEntity le)) return null;
            if (s.playersOnly.get() && !(e instanceof PlayerEntity)) return null;
            Text out = Text.empty().append(original);
            if (s.health.get()) {
                float hp = le.getHealth() + le.getAbsorptionAmount();
                float frac = hp / Math.max(1f, le.getMaxHealth());
                Formatting f = frac > 0.6f ? Formatting.GREEN : frac > 0.3f ? Formatting.YELLOW : Formatting.RED;
                out = Text.empty().append(out).append(Text.literal(String.format(" %.1f\u2764", hp)).formatted(f));
            }
            if (s.distance.get()) {
                out = Text.empty().append(out)
                        .append(Text.literal(String.format(" [%dm]", Math.round(mc.player.distanceTo(e)))).formatted(Formatting.GRAY));
            }
            return out;
        }
    }

    // ---------------------------------------------------------------- World
    public static final class BaseFinder extends Module {
        public static BaseFinder INSTANCE;
        public static final List<String> RESULTS = new ArrayList<>();
        public final Setting.Num range = add(new Setting.Num("Range (chunks)", 8, 2, 16, 1));
        public final Setting.Num minBlocks = add(new Setting.Num("Min storage blocks", 4, 1, 30, 1));
        public final Setting.Bool allowServers = add(new Setting.Bool("Allow on servers", false));
        private int timer;

        public BaseFinder() {
            super("BaseFinder", "Lists chunks with many chests/barrels/shulkers/spawners (already loaded data only).", Category.WORLD);
            INSTANCE = this;
        }

        @Override
        public void onDisable() {
            RESULTS.clear();
        }

        @Override
        public void onTick() {
            ClientPlayerEntity p = mc.player;
            ClientWorld w = mc.world;
            if (p == null || w == null) return;
            if (blocked(allowServers)) {
                RESULTS.clear();
                return;
            }
            if (timer-- > 0) return;
            timer = 40;
            int pcx = p.getChunkPos().x, pcz = p.getChunkPos().z, r = range.asInt();
            Map<String, Integer> found = new HashMap<>();
            for (int cx = pcx - r; cx <= pcx + r; cx++) {
                for (int cz = pcz - r; cz <= pcz + r; cz++) {
                    WorldChunk chunk = w.getChunkManager().getWorldChunk(cx, cz);
                    if (chunk == null) continue;
                    int n = 0;
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity
                                || be instanceof ShulkerBoxBlockEntity || be instanceof HopperBlockEntity
                                || be instanceof FurnaceBlockEntity || be instanceof EnderChestBlockEntity
                                || be instanceof MobSpawnerBlockEntity) n++;
                    }
                    if (n >= minBlocks.asInt()) found.put(cx + "," + cz, n);
                }
            }
            List<Map.Entry<String, Integer>> sorted = new ArrayList<>(found.entrySet());
            sorted.sort((a, b) -> b.getValue() - a.getValue());
            RESULTS.clear();
            for (int i = 0; i < Math.min(6, sorted.size()); i++) {
                String[] k = sorted.get(i).getKey().split(",");
                int x = Integer.parseInt(k[0]) * 16 + 8, z = Integer.parseInt(k[1]) * 16 + 8;
                RESULTS.add("Base? " + x + ", " + z + "  (" + sorted.get(i).getValue() + ")");
            }
        }
    }
}
