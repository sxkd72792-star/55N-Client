package dev.n55.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class N55Client implements ClientModInitializer {

    // ---------------- Veri siniflari ----------------
    static class Setting {
        String n; double min, max, v;
        Setting(String n, double min, double max, double v) { this.n = n; this.min = min; this.max = max; this.v = v; }
    }

    static class Mod {
        String name, cat, desc;
        boolean on, open;
        float anim;
        List<Setting> st = new ArrayList<>();
        Consumer<MinecraftClient> tick = m -> {};
        Consumer<MinecraftClient> off = m -> {};
        Mod(String name, String cat, String desc) { this.name = name; this.cat = cat; this.desc = desc; }
        Mod set(String n, double mn, double mx, double d) { st.add(new Setting(n, mn, mx, d)); return this; }
        Mod tick(Consumer<MinecraftClient> c) { tick = c; return this; }
        Mod off(Consumer<MinecraftClient> c) { off = c; return this; }
        double v(String n) { for (Setting s : st) if (s.n.equals(n)) return s.v; return 0; }
        void toggle(MinecraftClient mc) {
            on = !on;
            if (!on && mc.player != null) off.accept(mc);
        }
    }

    static class Panel {
        String title; int x, y; boolean collapsed, dragging; int dx, dy;
        List<Mod> mods = new ArrayList<>();
    }

    // ---------------- Genel durum ----------------
    static final List<Mod> MODS = new ArrayList<>();
    static final HashMap<String, Mod> BY = new HashMap<>();
    static final List<Panel> PANELS = new ArrayList<>();
    static final String[] TN = {"Mor", "Mavi", "Kirmizi", "Yesil", "Pembe"};
    static final int[][] TC = {
            {0xFF9B5CFF, 0xFF5C7CFF}, {0xFF4C9BFF, 0xFF4CE0FF}, {0xFFFF4C5C, 0xFFFF9B4C},
            {0xFF4CD964, 0xFFB8F04C}, {0xFFFF5CB8, 0xFFB85CFF}};
    static int theme = 0;
    static boolean lock = true; // true: sadece tek kisilik. false: + yerel/LAN sunucu. Herkese acik sunucu HER ZAMAN kapali.
    static int T = 0;
    static boolean prevOpenKey = false, greeted = false, wasAllowed = true;
    static boolean prevJump = false, eating = false, pLmb = false;
    static final ArrayDeque<Long> CL = new ArrayDeque<>();
    static int cps = 0;
    static double bps = 0, lastX = 0, lastZ = 0;

    static int accent() { return TC[theme][0]; }

    static Path cfg() { return FabricLoader.getInstance().getConfigDir().resolve("n55client.properties"); }

    static boolean on(String n) { Mod m = BY.get(n); return m != null && m.on; }

    // ---------------- Sunucu kilidi ----------------
    static boolean allowed() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getCurrentServerEntry() == null) return true; // tek kisilik
        if (lock) return false;
        String a = mc.getCurrentServerEntry().address.toLowerCase(Locale.ROOT);
        return a.startsWith("localhost") || a.startsWith("127.") || a.startsWith("192.168.") || a.startsWith("10.");
    }

    // ---------------- Yardimcilar ----------------
    static Vec3d dir(MinecraftClient mc) {
        double f = (mc.options.forwardKey.isPressed() ? 1 : 0) - (mc.options.backKey.isPressed() ? 1 : 0);
        double s = (mc.options.rightKey.isPressed() ? 1 : 0) - (mc.options.leftKey.isPressed() ? 1 : 0);
        if (f == 0 && s == 0) return Vec3d.ZERO;
        double y = Math.toRadians(mc.player.getYaw());
        double x = -Math.sin(y) * f - Math.cos(y) * s;
        double z = Math.cos(y) * f - Math.sin(y) * s;
        double l = Math.sqrt(x * x + z * z);
        return new Vec3d(x / l, 0, z / l);
    }

    static int lerp(int a, int b, float t) {
        int r = 0;
        for (int sh = 24; sh >= 0; sh -= 8) {
            int ca = (a >> sh) & 255, cb = (b >> sh) & 255;
            r |= ((int) (ca + (cb - ca) * t) & 255) << sh;
        }
        return r;
    }

    static Mod add(String name, String cat, String desc) {
        Mod m = new Mod(name, cat, desc);
        MODS.add(m);
        BY.put(name, m);
        return m;
    }

    static void attack(MinecraftClient mc, Entity e) {
        mc.interactionManager.attackEntity(mc.player, e);
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    // Tek kisilik dunyada sunucu tarafindaki oyuncu (baska yerde null doner)
    static ServerPlayerEntity sv(MinecraftClient mc) {
        if (mc.getServer() == null || mc.player == null) return null;
        return mc.getServer().getPlayerManager().getPlayer(mc.player.getUuid());
    }

    static List<LivingEntity> near(MinecraftClient mc, double r) {
        ClientPlayerEntity p = mc.player;
        return mc.world.getEntitiesByClass(LivingEntity.class, p.getBoundingBox().expand(r),
                x -> x != p && x.isAlive() && p.distanceTo(x) <= r);
    }

    static LivingEntity closest(MinecraftClient mc, double r) {
        LivingEntity best = null;
        double bd = 1e9;
        for (LivingEntity e : near(mc, r)) {
            double d = mc.player.distanceTo(e);
            if (d < bd) { bd = d; best = e; }
        }
        return best;
    }

    static void mineNearest(MinecraftClient mc, int r, Predicate<BlockState> f) {
        ClientPlayerEntity p = mc.player;
        if (mc.interactionManager == null) return;
        BlockPos c = p.getBlockPos();
        BlockPos best = null;
        double bd = 1e9;
        for (int x = -r; x <= r; x++)
            for (int y = -r; y <= r; y++)
                for (int z = -r; z <= r; z++) {
                    BlockPos bp = c.add(x, y, z);
                    BlockState s = mc.world.getBlockState(bp);
                    if (s.isAir() || !s.getFluidState().isEmpty()) continue;
                    if (s.getHardness(mc.world, bp) < 0) continue;
                    if (!f.test(s)) continue;
                    double d = bp.getSquaredDistance(p.getX(), p.getEyeY(), p.getZ());
                    if (d < bd) { bd = d; best = bp; }
                }
        if (best != null) {
            mc.interactionManager.updateBlockBreakingProgress(best, Direction.UP);
            p.swingHand(Hand.MAIN_HAND);
        }
    }

    // ---------------- Moduller ----------------
    static void initMods() {
        // ===== Movement (18) =====
        Mod fly = add("Fly", "Movement", "Ucmani acar");
        fly.set("Hiz", 1, 5, 2);
        fly.tick(mc -> {
            ClientPlayerEntity p = mc.player;
            p.getAbilities().allowFlying = true;
            p.getAbilities().flying = true;
            p.getAbilities().setFlySpeed((float) (0.05 * fly.v("Hiz")));
        }).off(mc -> {
            ClientPlayerEntity p = mc.player;
            p.getAbilities().setFlySpeed(0.05f);
            if (!p.isCreative() && !p.isSpectator()) {
                p.getAbilities().allowFlying = false;
                p.getAbilities().flying = false;
            }
        });

        Mod speed = add("Speed", "Movement", "Yerde hizli kosar");
        speed.set("Carpan", 1, 3, 1.5);
        speed.tick(mc -> {
            ClientPlayerEntity p = mc.player;
            Vec3d d = dir(mc);
            if (d != Vec3d.ZERO && p.isOnGround()) {
                double k = 0.22 * speed.v("Carpan");
                p.setVelocity(d.x * k, p.getVelocity().y, d.z * k);
            }
        });

        add("Sprint", "Movement", "Hep kosar").tick(mc -> {
            ClientPlayerEntity p = mc.player;
            if (mc.options.forwardKey.isPressed() && !p.isSneaking() && p.getHungerManager().getFoodLevel() > 6)
                p.setSprinting(true);
        });

        add("Bhop", "Movement", "Surekli ziplayarak hizlanir").tick(mc -> {
            ClientPlayerEntity p = mc.player;
            Vec3d d = dir(mc);
            if (d != Vec3d.ZERO && p.isOnGround()) {
                p.jump();
                p.setVelocity(d.x * 0.32, p.getVelocity().y, d.z * 0.32);
            }
        });

        Mod hj = add("HighJump", "Movement", "Daha yuksege ziplar");
        hj.set("Guc", 0.5, 2, 0.9);
        hj.tick(mc -> {
            ClientPlayerEntity p = mc.player;
            if (mc.options.jumpKey.isPressed() && p.isOnGround()) {
                Vec3d v = p.getVelocity();
                p.setVelocity(v.x, hj.v("Guc"), v.z);
            }
        });

        add("AirJump", "Movement", "Havada tekrar ziplar").tick(mc -> {
            ClientPlayerEntity p = mc.player;
            boolean j = mc.options.jumpKey.isPressed();
            if (j && !prevJump && !p.isOnGround() && !p.isTouchingWater()) {
                Vec3d v = p.getVelocity();
                p.setVelocity(v.x, 0.42, v.z);
            }
            prevJump = j;
        });

        Mod step = add("Step", "Movement", "Bloklara cikar");
        step.set("Yukseklik", 1, 2.5, 1.25);
        step.tick(mc -> {
            var a = mc.player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
            if (a != null) a.setBaseValue(step.v("Yukseklik"));
        }).off(mc -> {
            var a = mc.player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
            if (a != null) a.setBaseValue(0.6);
        });

        add("Jesus", "Movement", "Suyun ustunde yuzer").tick(mc -> {
            ClientPlayerEntity p = mc.player;
            if (p.isTouchingWater() && !p.isSneaking()) {
                Vec3d v = p.getVelocity();
                p.setVelocity(v.x, 0.1, v.z);
            }
        });

        add("Glide", "Movement", "Yavas duser").tick(mc -> {
            ClientPlayerEntity p = mc.player;
            Vec3d v = p.getVelocity();
            if (!p.isOnGround() && !p.isTouchingWater() && v.y < -0.1) p.setVelocity(v.x, -0.1, v.z);
        });

        add("Spider", "Movement", "Duvara tirmanir").tick(mc -> {
            ClientPlayerEntity p = mc.player;
            if (p.horizontalCollision && dir(mc) != Vec3d.ZERO) {
                Vec3d v = p.getVelocity();
                p.setVelocity(v.x, 0.2, v.z);
            }
        });

        add("AutoWalk", "Movement", "Otomatik ileri yurur")
                .tick(mc -> mc.options.forwardKey.setPressed(true))
                .off(mc -> mc.options.forwardKey.setPressed(false));

        Mod fl = add("FastLadder", "Movement", "Merdiveni hizli cikar");
        fl.set("Hiz", 0.1, 0.5, 0.25);
        fl.tick(mc -> {
            ClientPlayerEntity p = mc.player;
            if (p.isClimbing() && p.horizontalCollision) {
                Vec3d v = p.getVelocity();
                p.setVelocity(v.x, fl.v("Hiz"), v.z);
            }
        });

        add("AutoJump", "Movement", "Yururken otomatik ziplar").tick(mc -> {
            if (mc.player.isOnGround() && dir(mc) != Vec3d.ZERO) mc.player.jump();
        });

        add("Parkour", "Movement", "Kenara gelince otomatik ziplar").tick(mc -> {
            ClientPlayerEntity p = mc.player;
            Vec3d v = p.getVelocity();
            if (p.isOnGround() && !p.isSneaking() && dir(mc) != Vec3d.ZERO
                    && mc.world.isSpaceEmpty(p, p.getBoundingBox().offset(v.x * 4, -0.6, v.z * 4)))
                p.jump();
        });

        Mod lj = add("LongJump", "Movement", "Ziplarken one firlar");
        lj.set("Guc", 0.3, 1.2, 0.6);
        lj.tick(mc -> {
            ClientPlayerEntity p = mc.player;
            Vec3d d = dir(mc);
            if (mc.options.jumpKey.isPressed() && p.isOnGround() && d != Vec3d.ZERO)
                p.setVelocity(d.x * lj.v("Guc"), 0.42, d.z * lj.v("Guc"));
        });

        Mod ws = add("WaterSpeed", "Movement", "Suda hizli yuzer");
        ws.set("Carpan", 1, 3, 1.5);
        ws.tick(mc -> {
            ClientPlayerEntity p = mc.player;
            Vec3d d = dir(mc);
            if (p.isTouchingWater() && d != Vec3d.ZERO) {
                double k = 0.12 * ws.v("Carpan");
                p.setVelocity(d.x * k, p.getVelocity().y, d.z * k);
            }
        });

        Mod lg = add("LowGravity", "Movement", "Dususte yercekimi azalir");
        lg.set("Yercekimi", 0.3, 1, 0.6);
        lg.tick(mc -> {
            ClientPlayerEntity p = mc.player;
            Vec3d v = p.getVelocity();
            if (!p.isOnGround() && !p.isTouchingWater() && v.y < 0) p.setVelocity(v.x, v.y * lg.v("Yercekimi"), v.z);
        });

        add("AntiVoid", "Movement", "Bosluga dusmeyi engeller").tick(mc -> {
            ClientPlayerEntity p = mc.player;
            if (p.getY() < mc.world.getBottomY() + 2) p.setVelocity(0, 1, 0);
        });

        // ===== Combat (7) =====
        Mod ka = add("KillAura", "Combat", "Yakindaki canlilara vurur");
        ka.set("Menzil", 1, 6, 4);
        ka.tick(mc -> {
            if (mc.interactionManager == null || mc.player.getAttackCooldownProgress(0f) < 1f) return;
            LivingEntity e = closest(mc, ka.v("Menzil"));
            if (e != null) attack(mc, e);
        });

        Mod multi = add("MultiAura", "Combat", "Menzildeki HEPSINE vurur");
        multi.set("Menzil", 1, 6, 4);
        multi.tick(mc -> {
            if (mc.interactionManager == null || mc.player.getAttackCooldownProgress(0f) < 1f) return;
            for (LivingEntity e : near(mc, multi.v("Menzil"))) attack(mc, e);
        });

        add("TriggerBot", "Combat", "Nisan aldigina vurur").tick(mc -> {
            ClientPlayerEntity p = mc.player;
            if (mc.interactionManager == null || p.getAttackCooldownProgress(0f) < 1f) return;
            if (mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity le && le.isAlive())
                attack(mc, le);
        });

        Mod aim = add("AimAssist", "Combat", "En yakin canliya yumusakca nisan alir");
        aim.set("Menzil", 2, 8, 5).set("Yumusaklik", 1, 20, 6);
        aim.tick(mc -> {
            ClientPlayerEntity p = mc.player;
            LivingEntity e = closest(mc, aim.v("Menzil"));
            if (e == null) return;
            Vec3d c = e.getBoundingBox().getCenter();
            Vec3d eye = p.getEyePos();
            double dx = c.x - eye.x, dy = c.y - eye.y, dz = c.z - eye.z;
            double hd = Math.sqrt(dx * dx + dz * dz);
            float ty = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
            float tp = (float) -Math.toDegrees(Math.atan2(dy, hd));
            float k = (float) aim.v("Yumusaklik");
            p.setYaw(p.getYaw() + MathHelper.wrapDegrees(ty - p.getYaw()) / k);
            p.setPitch(MathHelper.clamp(p.getPitch() + (tp - p.getPitch()) / k, -90f, 90f));
        });

        add("AutoTotem", "Combat", "Totemi sol ele alir").tick(mc -> {
            ClientPlayerEntity p = mc.player;
            if (mc.currentScreen != null || T % 5 != 0) return;
            if (p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
            for (int i = 0; i < 36; i++) {
                if (p.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
                    int slot = i < 9 ? 36 + i : i;
                    mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, slot, 40, SlotActionType.SWAP, p);
                    break;
                }
            }
        });

        add("GodMode", "Combat", "Hasar almaz (SADECE tek kisilik)").tick(mc -> {
            ServerPlayerEntity sp = sv(mc);
            if (sp != null) mc.getServer().execute(() -> sp.setInvulnerable(true));
        }).off(mc -> {
            ServerPlayerEntity sp = sv(mc);
            if (sp != null) mc.getServer().execute(() -> sp.setInvulnerable(false));
        });

        add("Regen", "Combat", "Hizli can yeniler (SADECE tek kisilik)").tick(mc -> {
            if (T % 10 != 0) return;
            ServerPlayerEntity sp = sv(mc);
            if (sp != null) mc.getServer().execute(() -> {
                if (sp.getHealth() < sp.getMaxHealth()) sp.heal(1f);
            });
        });

        // ===== Player (8) =====
        add("NoFall", "Player", "Dusme hasari almaz (tek kisilik)").tick(mc -> {
            ClientPlayerEntity p = mc.player;
            if (p.fallDistance > 2) {
                ServerPlayerEntity sp = sv(mc);
                if (sp != null) mc.getServer().execute(() -> sp.fallDistance = 0);
                p.fallDistance = 0;
            }
        });

        add("AutoRespawn", "Player", "Olunce otomatik dirilir").tick(mc -> {
            if (mc.currentScreen instanceof DeathScreen) mc.player.requestRespawn();
        });

        add("Sneak", "Player", "Hep egilir")
                .tick(mc -> mc.options.sneakKey.setPressed(true))
                .off(mc -> mc.options.sneakKey.setPressed(false));

        add("AntiAFK", "Player", "AFK atmani engeller").tick(mc -> {
            ClientPlayerEntity p = mc.player;
            if (T % 400 == 0) p.swingHand(Hand.MAIN_HAND);
            if (T % 600 == 0 && p.isOnGround()) p.jump();
        });

        add("AutoEat", "Player", "Ac kalinca yemek yer").tick(mc -> {
            ClientPlayerEntity p = mc.player;
            if (p.getHungerManager().getFoodLevel() <= 14 && mc.currentScreen == null) {
                int slot = -1;
                for (int i = 0; i < 9; i++)
                    if (p.getInventory().getStack(i).get(DataComponentTypes.FOOD) != null) { slot = i; break; }
                if (slot >= 0) {
                    p.getInventory().setSelectedSlot(slot);
                    mc.options.useKey.setPressed(true);
                    eating = true;
                }
            } else if (eating) {
                mc.options.useKey.setPressed(false);
                eating = false;
            }
        }).off(mc -> {
            if (eating) { mc.options.useKey.setPressed(false); eating = false; }
        });

        add("AutoTool", "Player", "Kazarken en iyi aleti secer").tick(mc -> {
            ClientPlayerEntity p = mc.player;
            if (!mc.options.attackKey.isPressed()) return;
            if (mc.crosshairTarget instanceof BlockHitResult bh && bh.getType() == HitResult.Type.BLOCK) {
                BlockState s = mc.world.getBlockState(bh.getBlockPos());
                int best = -1;
                float bs = 1f;
                for (int i = 0; i < 9; i++) {
                    float spd = p.getInventory().getStack(i).getMiningSpeedMultiplier(s);
                    if (spd > bs) { bs = spd; best = i; }
                }
                if (best >= 0) p.getInventory().setSelectedSlot(best);
            }
        });

        add("Scaffold", "Player", "Ayagin altina blok koyar").tick(mc -> {
            ClientPlayerEntity p = mc.player;
            if (mc.interactionManager == null) return;
            BlockPos tgt = p.getBlockPos().down();
            if (!mc.world.getBlockState(tgt).isReplaceable()) return;
            int slot = -1;
            for (int i = 0; i < 9; i++)
                if (p.getInventory().getStack(i).getItem() instanceof BlockItem) { slot = i; break; }
            if (slot < 0) return;
            p.getInventory().setSelectedSlot(slot);
            for (Direction d : Direction.values()) {
                BlockPos n = tgt.offset(d);
                if (mc.world.getBlockState(n).isAir() || mc.world.getBlockState(n).isReplaceable()) continue;
                Direction side = d.getOpposite();
                Vec3d hv = Vec3d.ofCenter(n).add(side.getOffsetX() * 0.5, side.getOffsetY() * 0.5, side.getOffsetZ() * 0.5);
                mc.interactionManager.interactBlock(p, Hand.MAIN_HAND, new BlockHitResult(hv, side, n, false));
                p.swingHand(Hand.MAIN_HAND);
                break;
            }
        });

        add("NoHunger", "Player", "Ac kalmaz (SADECE tek kisilik)").tick(mc -> {
            if (T % 10 != 0) return;
            ServerPlayerEntity sp = sv(mc);
            if (sp != null) mc.getServer().execute(() -> sp.getHungerManager().setFoodLevel(20));
        });

        // ===== World (7) =====
        Mod nuker = add("Nuker", "World", "Yakindaki bloklari kirar");
        nuker.set("Menzil", 1, 5, 3);
        nuker.tick(mc -> mineNearest(mc, (int) nuker.v("Menzil"), s -> true));

        add("AutoMine", "World", "Surekli kazar (sol tik basili)")
                .tick(mc -> mc.options.attackKey.setPressed(true))
                .off(mc -> mc.options.attackKey.setPressed(false));

        add("AutoFarm", "World", "Olgun urunleri hasat eder").tick(mc ->
                mineNearest(mc, 4, s -> s.getBlock() instanceof CropBlock cb && cb.isMature(s)));

        add("Lumberjack", "World", "Yakindaki agac govdelerini keser").tick(mc ->
                mineNearest(mc, 5, s -> s.isIn(BlockTags.LOGS)));

        add("OreNuker", "World", "Yakindaki madenleri kazar").tick(mc ->
                mineNearest(mc, 5, s -> {
                    String path = Registries.BLOCK.getId(s.getBlock()).getPath();
                    return path.endsWith("_ore") || path.equals("ancient_debris");
                }));

        add("AlwaysDay", "World", "Hep gunduz (komut izni gerekir)").tick(mc -> {
            if (T % 200 == 0 && mc.getNetworkHandler() != null) mc.getNetworkHandler().sendChatCommand("time set day");
        });

        add("ClearWeather", "World", "Havayi hep acik tutar (komut izni gerekir)").tick(mc -> {
            if (T % 400 == 0 && mc.getNetworkHandler() != null) mc.getNetworkHandler().sendChatCommand("weather clear");
        });

        // ===== Render (6) =====
        add("Fullbright", "Render", "Her yer aydinlik").tick(mc ->
                mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 1000, 0, false, false, false))
        ).off(mc -> mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION));

        add("ESP", "Render", "Tum canlilari parlatir").tick(mc -> {
            for (Entity e : mc.world.getEntities())
                if (e instanceof LivingEntity && e != mc.player) e.setGlowing(true);
        }).off(mc -> {
            if (mc.world == null) return;
            for (Entity e : mc.world.getEntities())
                if (e instanceof LivingEntity && e != mc.player) e.setGlowing(false);
        });

        add("PlayerESP", "Render", "Sadece oyunculari parlatir").tick(mc -> {
            for (Entity e : mc.world.getEntities())
                if (e instanceof PlayerEntity && e != mc.player) e.setGlowing(true);
        }).off(mc -> {
            if (mc.world == null) return;
            for (Entity e : mc.world.getEntities())
                if (e instanceof PlayerEntity && e != mc.player) e.setGlowing(false);
        });

        add("ItemESP", "Render", "Yerdeki esyalari parlatir").tick(mc -> {
            for (Entity e : mc.world.getEntities())
                if (e instanceof ItemEntity) e.setGlowing(true);
        }).off(mc -> {
            if (mc.world == null) return;
            for (Entity e : mc.world.getEntities())
                if (e instanceof ItemEntity) e.setGlowing(false);
        });

        add("Radar", "Render", "Sag altta mini radar");
        add("Crosshair", "Render", "Renkli nisangah noktasi");

        // ===== HUD (8) =====
        add("Coords", "HUD", "Koordinatlari gosterir");
        add("BPS", "HUD", "Hizini (blok/saniye) gosterir");
        add("Direction", "HUD", "Baktigin yonu gosterir");
        add("TargetHUD", "HUD", "Nisan aldigin canlinin cani");
        add("Clock", "HUD", "Saati gosterir");
        add("Keystrokes", "HUD", "W A S D tuslarini gosterir");
        add("CPS", "HUD", "Saniyedeki tik sayisi");
        add("PotionHUD", "HUD", "Aktif iksir etkileri");
    }

    static void initPanels() {
        String[] cats = {"Movement", "Combat", "Player", "World", "Render", "HUD"};
        int i = 0;
        for (String c : cats) {
            Panel p = new Panel();
            p.title = c; p.x = 8 + i * 124; p.y = 26;
            for (Mod m : MODS) if (m.cat.equals(c)) p.mods.add(m);
            PANELS.add(p);
            i++;
        }
    }

    // ---------------- Ayar kaydi ----------------
    static void load() {
        try {
            Path f = cfg();
            if (!Files.exists(f)) return;
            Properties pr = new Properties();
            try (InputStream in = Files.newInputStream(f)) { pr.load(in); }
            theme = Math.max(0, Math.min(TN.length - 1, Integer.parseInt(pr.getProperty("theme", "0"))));
            lock = Boolean.parseBoolean(pr.getProperty("lock", "true"));
            for (Mod m : MODS)
                for (Setting s : m.st) {
                    String v = pr.getProperty("s." + m.name + "." + s.n);
                    if (v != null) s.v = Math.max(s.min, Math.min(s.max, Double.parseDouble(v)));
                }
        } catch (Exception ignored) { }
    }

    static void save() {
        try {
            Properties pr = new Properties();
            pr.setProperty("theme", String.valueOf(theme));
            pr.setProperty("lock", String.valueOf(lock));
            for (Mod m : MODS) for (Setting s : m.st) pr.setProperty("s." + m.name + "." + s.n, String.valueOf(s.v));
            try (OutputStream out = Files.newOutputStream(cfg())) { pr.store(out, "55NCLIENT"); }
        } catch (Exception ignored) { }
    }

    // ---------------- Baslangic ----------------
    @Override
    public void onInitializeClient() {
        initMods();
        initPanels();
        load();

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            long h = mc.getWindow().getHandle();
            boolean key = GLFW.glfwGetKey(h, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS
                    || GLFW.glfwGetKey(h, GLFW.GLFW_KEY_INSERT) == GLFW.GLFW_PRESS;
            if (key && !prevOpenKey && mc.currentScreen == null && mc.player != null) mc.setScreen(new Gui());
            prevOpenKey = key;

            // CPS takibi
            boolean l = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            long now = System.currentTimeMillis();
            if (l && !pLmb && mc.currentScreen == null) CL.add(now);
            pLmb = l;
            while (!CL.isEmpty() && CL.peekFirst() < now - 1000) CL.pollFirst();
            cps = CL.size();

            if (mc.player == null || mc.world == null) { greeted = false; return; }

            // BPS takibi
            double dx = mc.player.getX() - lastX, dz = mc.player.getZ() - lastZ;
            bps += (Math.hypot(dx, dz) * 20 - bps) * 0.2;
            lastX = mc.player.getX(); lastZ = mc.player.getZ();

            if (!greeted) {
                mc.player.sendMessage(Text.literal("[55NCLIENT] Yuklendi"), false);
                greeted = true;
            }
            T++;

            boolean ok = allowed();
            if (!ok) {
                if (wasAllowed) for (Mod m : MODS) if (m.on) m.off.accept(mc);
                wasAllowed = false;
                return;
            }
            wasAllowed = true;
            for (Mod m : MODS) if (m.on) m.tick.accept(mc);
        });

        HudElementRegistry.addLast(Identifier.of("n55client", "hud"), (ctx, tickCounter) -> hud(ctx));
    }

    // ---------------- HUD ----------------
    static void keyBox(DrawContext g, TextRenderer t, String s, int x, int y, boolean pressed) {
        g.fill(x, y, x + 16, y + 16, pressed ? (0xDD000000 | (accent() & 0xFFFFFF)) : 0x99101018);
        g.drawCenteredTextWithShadow(t, s, x + 8, y + 4, 0xFFFFFFFF);
    }

    static void hud(DrawContext g) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden || mc.player == null) return;
        TextRenderer t = mc.textRenderer;
        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();

        String wm = "55NCLIENT | " + mc.getCurrentFps() + " FPS";
        int w = t.getWidth(wm);
        g.fill(4, 4, 4 + w + 10, 17, 0xAA101018);
        g.fill(4, 4, 6, 17, accent());
        g.drawTextWithShadow(t, wm, 9, 7, 0xFFFFFFFF);

        if (!allowed()) {
            g.drawTextWithShadow(t, "Moduller kilitli (herkese acik sunucu)", 6, 22, 0xFFFF6060);
            return;
        }

        // Sag ust: acik modul listesi
        List<Mod> onList = new ArrayList<>();
        for (Mod m : MODS) if (m.on) onList.add(m);
        onList.sort((a, b) -> t.getWidth(b.name) - t.getWidth(a.name));
        int y = 4, n = 0;
        for (Mod m : onList) {
            int mw = t.getWidth(m.name);
            float k = onList.size() <= 1 ? 0 : (float) n / (onList.size() - 1);
            int col = lerp(TC[theme][0], TC[theme][1], k);
            g.fill(sw - mw - 10, y, sw - 2, y + 11, 0x99101018);
            g.fill(sw - 3, y, sw - 1, y + 11, col);
            g.drawTextWithShadow(t, m.name, sw - mw - 7, y + 2, col);
            y += 11; n++;
        }

        // Sol: bilgi satirlari
        List<String> lines = new ArrayList<>();
        if (on("Coords"))
            lines.add(String.format(Locale.ROOT, "XYZ: %.1f / %.1f / %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ()));
        if (on("Direction"))
            lines.add("Yon: " + mc.player.getHorizontalFacing().asString());
        if (on("BPS")) lines.add(String.format(Locale.ROOT, "%.1f BPS", bps));
        if (on("CPS")) lines.add("CPS: " + cps);
        if (on("Clock")) lines.add(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        if (on("PotionHUD"))
            for (StatusEffectInstance e : mc.player.getStatusEffects())
                lines.add(e.getEffectType().getIdAsString().replace("minecraft:", "") + " " + (e.getDuration() / 20) + "s");
        int ly = 22;
        for (String s : lines) { g.drawTextWithShadow(t, s, 6, ly, 0xFFFFFFFF); ly += 10; }

        // Nisangah noktasi
        if (on("Crosshair")) g.fill(sw / 2 - 1, sh / 2 - 1, sw / 2 + 2, sh / 2 + 2, accent());

        // Hedef bilgisi
        if (on("TargetHUD") && mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity le) {
            int bx = sw / 2 - 60, by = sh / 2 + 24;
            g.fill(bx, by, bx + 120, by + 24, 0xAA101018);
            g.drawCenteredTextWithShadow(t, le.getName().getString(), sw / 2, by + 3, 0xFFFFFFFF);
            float frac = MathHelper.clamp(le.getHealth() / Math.max(1f, le.getMaxHealth()), 0f, 1f);
            g.fill(bx + 6, by + 15, bx + 114, by + 19, 0xFF30303C);
            g.fill(bx + 6, by + 15, bx + 6 + (int) (108 * frac), by + 19, lerp(0xFFFF4C4C, 0xFF4CD964, frac));
        }

        // Tus gosterici
        if (on("Keystrokes")) {
            int kx = 8, ky = sh - 62;
            keyBox(g, t, "W", kx + 18, ky, mc.options.forwardKey.isPressed());
            keyBox(g, t, "A", kx, ky + 18, mc.options.leftKey.isPressed());
            keyBox(g, t, "S", kx + 18, ky + 18, mc.options.backKey.isPressed());
            keyBox(g, t, "D", kx + 36, ky + 18, mc.options.rightKey.isPressed());
        }

        // Radar
        if (on("Radar")) {
            int cx = sw - 40, cy = sh - 40, size = 34;
            g.fill(cx - size, cy - size, cx + size, cy + size, 0xAA101018);
            g.fill(cx - size, cy - size, cx + size, cy - size + 1, accent());
            double yaw = Math.toRadians(mc.player.getYaw());
            double range = 32, scale = (size - 3) / range;
            for (Entity e : mc.world.getEntities()) {
                if (!(e instanceof LivingEntity) || e == mc.player) continue;
                double dx = e.getX() - mc.player.getX(), dz = e.getZ() - mc.player.getZ();
                double right = -dx * Math.cos(yaw) - dz * Math.sin(yaw);
                double up = -dx * Math.sin(yaw) + dz * Math.cos(yaw);
                int px = cx + (int) (right * scale), py = cy - (int) (up * scale);
                if (Math.abs(px - cx) >= size - 1 || Math.abs(py - cy) >= size - 1) continue;
                g.fill(px - 1, py - 1, px + 1, py + 1, e instanceof PlayerEntity ? 0xFFFF4C4C : 0xFF8CFF8C);
            }
            g.fill(cx - 1, cy - 1, cx + 2, cy + 2, accent());
        }
    }

    // ---------------- ClickGUI ----------------
    static class Gui extends Screen {
        static final int W = 120, HH = 16, RH = 14, SH = 14;
        boolean pDown = false, pRDown = false, pKey = true;
        Setting active = null;
        String tip = "";

        Gui() { super(Text.literal("55NCLIENT")); }

        @Override
        public boolean shouldPause() { return false; }

        @Override
        public void removed() { save(); }

        static boolean in(int mx, int my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

        @Override
        public void render(DrawContext g, int mx, int my, float delta) {
            MinecraftClient mc = MinecraftClient.getInstance();
            TextRenderer t = mc.textRenderer;
            long h = mc.getWindow().getHandle();

            boolean down = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            boolean rdown = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
            boolean click = down && !pDown, rclick = rdown && !pRDown;
            pDown = down; pRDown = rdown;

            boolean key = GLFW.glfwGetKey(h, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS
                    || GLFW.glfwGetKey(h, GLFW.GLFW_KEY_INSERT) == GLFW.GLFW_PRESS;
            if (key && !pKey) { mc.setScreen(null); return; }
            pKey = key;
            if (!down) { if (active != null) save(); active = null; }

            g.fill(0, 0, width, height, 0x88000000);
            tip = "";

            // Ust dugmeler
            int bx = width / 2 - 105;
            boolean h1 = in(mx, my, bx, 4, 100, 14), h2 = in(mx, my, bx + 110, 4, 100, 14);
            g.fill(bx, 4, bx + 100, 18, h1 ? 0xFF2E2E3C : 0xFF1E1E28);
            g.fill(bx, 16, bx + 100, 18, accent());
            g.drawCenteredTextWithShadow(t, "Tema: " + TN[theme], bx + 50, 7, 0xFFFFFFFF);
            g.fill(bx + 110, 4, bx + 210, 18, h2 ? 0xFF2E2E3C : 0xFF1E1E28);
            g.fill(bx + 110, 16, bx + 210, 18, lock ? 0xFF4CD964 : 0xFFFFB84C);
            g.drawCenteredTextWithShadow(t, lock ? "Kilit: Tek kisilik" : "Kilit: + yerel sunucu", bx + 160, 7, 0xFFFFFFFF);
            if (h1) tip = "Menu rengini degistirir";
            if (h2) tip = "Moduller sadece tek kisilik dunyada (ve istersen yerel sunucuda) calisir";
            if (click && h1) { theme = (theme + 1) % TN.length; save(); }
            if (click && h2) { lock = !lock; save(); }

            // Paneller
            for (Panel p : PANELS) {
                if (click && in(mx, my, p.x, p.y, W, HH)) { p.dragging = true; p.dx = mx - p.x; p.dy = my - p.y; }
                if (!down) p.dragging = false;
                if (p.dragging) { p.x = mx - p.dx; p.y = my - p.dy; }
                if (rclick && in(mx, my, p.x, p.y, W, HH)) p.collapsed = !p.collapsed;

                g.fill(p.x, p.y, p.x + W, p.y + HH, 0xFF14141C);
                g.fill(p.x, p.y + HH - 2, p.x + W, p.y + HH, lerp(TC[theme][0], TC[theme][1], 0.5f));
                g.drawTextWithShadow(t, p.title, p.x + 6, p.y + 4, 0xFFFFFFFF);
                g.drawTextWithShadow(t, p.collapsed ? "+" : "-", p.x + W - 10, p.y + 4, 0xFFAAAAAA);
                if (p.collapsed) continue;

                int y = p.y + HH;
                for (Mod m : p.mods) {
                    boolean hov = in(mx, my, p.x, y, W, RH);
                    m.anim += ((m.on ? 1f : 0f) - m.anim) * 0.25f;
                    g.fill(p.x, y, p.x + W, y + RH, hov ? 0xFF2A2A36 : 0xFF1E1E28);
                    if (m.anim > 0.02f) g.fill(p.x, y, p.x + 2, y + RH, accent());
                    g.drawTextWithShadow(t, m.name, p.x + 7, y + 3, m.on ? 0xFFFFFFFF : 0xFFA8A8B4);
                    int sx = p.x + W - 24, sy = y + 3;
                    g.fill(sx, sy, sx + 18, sy + 8, lerp(0xFF3A3A46, accent(), m.anim));
                    int kx = sx + 1 + (int) (m.anim * 10);
                    g.fill(kx, sy + 1, kx + 7, sy + 7, 0xFFFFFFFF);
                    if (!m.st.isEmpty()) g.drawTextWithShadow(t, m.open ? "v" : ">", p.x + W - 34, y + 3, 0xFF888894);
                    if (hov) {
                        tip = m.desc + (m.st.isEmpty() ? "" : "  (sag tik: ayarlar)");
                        if (click) m.toggle(mc);
                        if (rclick && !m.st.isEmpty()) m.open = !m.open;
                    }
                    y += RH;
                    if (m.open) {
                        for (Setting s : m.st) {
                            g.fill(p.x, y, p.x + W, y + SH, 0xFF15151D);
                            float frac = (float) ((s.v - s.min) / (s.max - s.min));
                            g.fill(p.x + 6, y + SH - 5, p.x + W - 6, y + SH - 3, 0xFF30303C);
                            g.fill(p.x + 6, y + SH - 5, p.x + 6 + (int) ((W - 12) * frac), y + SH - 3, accent());
                            g.drawTextWithShadow(t, s.n + ": " + String.format(Locale.ROOT, "%.2f", s.v), p.x + 6, y + 1, 0xFFD0D0DC);
                            if (click && in(mx, my, p.x, y, W, SH)) active = s;
                            if (active == s && down) {
                                double f = Math.max(0, Math.min(1, (mx - (p.x + 6)) / (double) (W - 12)));
                                s.v = Math.round((s.min + f * (s.max - s.min)) * 100.0) / 100.0;
                            }
                            y += SH;
                        }
                    }
                }
                g.fill(p.x, y, p.x + W, y + 2, 0xFF14141C);
            }

            // Alt cubuk
            g.fill(0, height - 16, width, height, 0xCC0C0C12);
            g.drawCenteredTextWithShadow(t, tip.isEmpty() ? "Sol tik: ac/kapat | Sag tik: ayar | Baslik sag tik: kucult | Sag Shift/Insert: kapat" : tip, width / 2, height - 12, 0xFFC8C8D4);
            String st = allowed() ? "Moduller AKTIF" : "Moduller KILITLI";
            g.drawTextWithShadow(t, st, width - t.getWidth(st) - 6, 8, allowed() ? 0xFF4CD964 : 0xFFFF6060);
        }
    }
}
