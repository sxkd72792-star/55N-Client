package dev.n55.client.module;

import dev.n55.client.core.Category;
import dev.n55.client.hud.HudModule;
import dev.n55.client.setting.Setting;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Scans the chunks your client has loaded for clusters of chests, barrels, shulker boxes and spawners
 * and lists the strongest clusters (likely bases) on the HUD. It only reads data the game already sent you.
 */
public final class BaseFinderModule extends HudModule {
    private final Setting.Num minScore = add(new Setting.Num("Min score", 6, 2, 60, 1));
    private final Setting.Num radius = add(new Setting.Num("Chunk radius", 8, 2, 16, 1));
    private final Setting.Bool allowServers = add(new Setting.Bool("Allow on servers", false));
    private List<String> lines = List.of("Base Finder: scanning...");
    private int timer;

    public BaseFinderModule() {
        super("BaseFinder", "Lists clusters of storage blocks and spawners in loaded chunks.", Category.BASE, 4, 150, false);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        if (!mc.isInSingleplayer() && !allowServers.get()) {
            lines = List.of("Base Finder: turn on 'Allow on servers'");
            return;
        }
        if (timer++ % 40 != 0) return;
        lines = scan(mc);
    }

    private List<String> scan(MinecraftClient mc) {
        ClientWorld w = mc.world;
        ChunkPos pc = mc.player.getChunkPos();
        int r = (int) Math.min(Math.round(radius.get()), mc.options.getClampedViewDistance());
        Map<Long, int[]> map = new HashMap<>();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                WorldChunk ch = w.getChunkManager().getWorldChunk(pc.x + dx, pc.z + dz);
                if (ch == null) continue;
                int score = 0, spawners = 0;
                for (BlockEntity be : ch.getBlockEntities().values()) {
                    if (be instanceof ShulkerBoxBlockEntity) score += 2;
                    else if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity) score += 1;
                    else if (be instanceof MobSpawnerBlockEntity) { score += 3; spawners++; }
                }
                if (score > 0) map.put(ChunkPos.toLong(pc.x + dx, pc.z + dz), new int[]{score, spawners});
            }
        }

        List<int[]> clusters = new ArrayList<>(); // {chunkX, chunkZ, score, spawners}
        for (long key : map.keySet()) {
            ChunkPos c = new ChunkPos(key);
            int sum = 0, sp = 0;
            for (int i = -1; i <= 1; i++) {
                for (int j = -1; j <= 1; j++) {
                    int[] v = map.get(ChunkPos.toLong(c.x + i, c.z + j));
                    if (v != null) { sum += v[0]; sp += v[1]; }
                }
            }
            if (sum >= minScore.get()) clusters.add(new int[]{c.x, c.z, sum, sp});
        }
        clusters.sort((a, b) -> Integer.compare(b[2], a[2]));

        List<int[]> picked = new ArrayList<>();
        for (int[] c : clusters) {
            boolean near = false;
            for (int[] p : picked) {
                if (Math.abs(p[0] - c[0]) <= 2 && Math.abs(p[1] - c[1]) <= 2) { near = true; break; }
            }
            if (!near) picked.add(c);
            if (picked.size() >= 4) break;
        }

        List<String> out = new ArrayList<>();
        out.add("Base Finder (" + picked.size() + ")");
        if (picked.isEmpty()) out.add("Nothing found in range");
        for (int[] c : picked) {
            int bx = c[0] * 16 + 8, bz = c[1] * 16 + 8;
            long dist = Math.round(Math.hypot(bx - mc.player.getX(), bz - mc.player.getZ()));
            out.add(bx + ", " + bz + "  score " + c[2] + (c[3] > 0 ? "  spawner" : "") + "  " + dist + "m");
        }
        return out;
    }

    @Override
    public void render(DrawContext ctx, MinecraftClient mc) {
        drawLines(ctx, mc, lines);
    }
}
