package dev.n55.client.hud;

import dev.n55.client.N55Client;
import dev.n55.client.core.Category;
import dev.n55.client.core.Module;
import dev.n55.client.core.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.biome.Biome;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Registers all information HUD elements. */
public final class HudModules {
    private HudModules() {}

    private static String f1(double v) { return String.format(Locale.ROOT, "%.1f", v); }

    private static String pretty(String s) {
        String t = s.replace('_', ' ');
        return t.isEmpty() ? t : Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }

    public static void registerAll(ModuleManager m) {
        m.register(new InfoHudModule("Watermark", "Shows the 55N Client watermark.", Category.RENDER, 4, 4, true,
                mc -> List.of("55N CLIENT  1.21.11")));

        m.register(new InfoHudModule("FPS", "Shows your frames per second.", Category.RENDER, 4, 18, true,
                mc -> List.of(mc.getCurrentFps() + " FPS")));

        m.register(new InfoHudModule("Coordinates", "Shows your XYZ position.", Category.RENDER, 4, 32, true, mc -> {
            ClientPlayerEntity p = mc.player;
            if (p == null) return null;
            boolean nether = mc.world != null && mc.world.getRegistryKey().getValue().getPath().equals("the_nether");
            String other = nether
                    ? "Overworld: " + Math.round(p.getX() * 8) + " " + Math.round(p.getZ() * 8)
                    : "Nether: " + Math.round(p.getX() / 8) + " " + Math.round(p.getZ() / 8);
            return List.of("XYZ: " + f1(p.getX()) + " " + f1(p.getY()) + " " + f1(p.getZ()), other);
        }));

        m.register(new ArmorHudModule());

        m.register(new InfoHudModule("Player Info", "Health, hunger, armor and XP level.", Category.PLAYER, 4, 150, false, mc -> {
            ClientPlayerEntity p = mc.player;
            if (p == null) return null;
            return List.of(
                    "Health: " + f1(p.getHealth()) + " / " + f1(p.getMaxHealth()),
                    "Food: " + p.getHungerManager().getFoodLevel(),
                    "Armor: " + p.getArmor(),
                    "XP level: " + p.experienceLevel);
        }));

        m.register(new InfoHudModule("Ping", "Shows your latency to the server.", Category.PLAYER, 4, 46, false, mc -> {
            if (mc.player == null || mc.getNetworkHandler() == null) return null;
            PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            return List.of("Ping: " + (e == null ? "?" : e.getLatency() + " ms"));
        }));

        m.register(new InfoHudModule("Direction", "Shows the way you are facing.", Category.WORLD, 4, 60, false, mc -> {
            ClientPlayerEntity p = mc.player;
            if (p == null) return null;
            return List.of("Facing: " + pretty(p.getHorizontalFacing().asString())
                    + " (" + f1(MathHelper.wrapDegrees(p.getYaw())) + ")");
        }));

        m.register(new InfoHudModule("Biome", "Shows the biome you are in.", Category.WORLD, 4, 74, false, mc -> {
            ClientWorld w = mc.world;
            ClientPlayerEntity p = mc.player;
            if (w == null || p == null) return null;
            RegistryEntry<Biome> b = w.getBiome(p.getBlockPos());
            String id = b.getKey().map(k -> k.getValue().getPath()).orElse("unknown");
            return List.of("Biome: " + pretty(id));
        }));

        m.register(new InfoHudModule("Time", "Shows the in-game time and day.", Category.WORLD, 4, 88, false, mc -> {
            ClientWorld w = mc.world;
            if (w == null) return null;
            long t = w.getTimeOfDay();
            long dayTime = Math.floorMod(t, 24000L);
            long hours = (dayTime / 1000 + 6) % 24;
            long mins = (dayTime % 1000) * 60 / 1000;
            return List.of(String.format(Locale.ROOT, "Time: %02d:%02d  Day %d", hours, mins, t / 24000L));
        }));

        m.register(new InfoHudModule("Weather", "Shows the current weather.", Category.WORLD, 4, 102, false, mc -> {
            ClientWorld w = mc.world;
            if (w == null) return null;
            String s = w.isThundering() ? "Thunderstorm" : w.isRaining() ? "Rain" : "Clear";
            return List.of("Weather: " + s);
        }));

        m.register(new InfoHudModule("World Info", "Dimension, chunk and light level.", Category.WORLD, 4, 116, false, mc -> {
            ClientWorld w = mc.world;
            ClientPlayerEntity p = mc.player;
            if (w == null || p == null) return null;
            return List.of(
                    "Dimension: " + pretty(w.getRegistryKey().getValue().getPath()),
                    "Chunk: " + p.getChunkPos().x + ", " + p.getChunkPos().z,
                    "Light: " + w.getLightLevel(p.getBlockPos()),
                    mc.isInSingleplayer() ? "Mode: Singleplayer" : "Mode: Multiplayer");
        }));

        m.register(new InfoHudModule("Server", "Shows singleplayer or the server address.", Category.WORLD, 4, 186, false, mc -> {
            if (mc.isInSingleplayer()) return List.of("Singleplayer");
            return List.of(mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address : "Multiplayer");
        }));

        m.register(new CompassHudModule());

        m.register(new InfoHudModule("Active Modules", "Lists the modules that are turned on.", Category.CLIENT, 330, 4, true, mc -> {
            List<String> names = new ArrayList<>();
            for (Module mod : N55Client.modules().all()) {
                if (mod.isEnabled() && !(mod instanceof HudModule) && mod.getCategory() != Category.CLIENT) {
                    names.add(mod.getName());
                }
            }
            names.sort(Comparator.comparingInt((String s) -> -mc.textRenderer.getWidth(s)));
            return names;
        }));
    }
}
