package dev.n55.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class N55Client implements ClientModInitializer {

    public static final String NAME = "55NCLIENT";
    public static final String[] CATEGORIES = {"Movement", "Combat", "Player", "World", "Render"};

    // ---------- Tema ----------
    static final int[][] THEMES = {
        {0xFF8A5CF6, 0xFFF65CC8}, {0xFF3B82F6, 0xFF22D3EE}, {0xFFEF4444, 0xFFF59E0B},
        {0xFF22C55E, 0xFFA3E635}, {0xFFEC4899, 0xFFF472B6}
    };
    static final String[] THEME_NAMES = {"Mor", "Mavi", "Kirmizi", "Yesil", "Pembe"};
    static int theme = 0;
    static int accent() { return THEMES[theme][0]; }
    static int accent2() { return THEMES[theme][1]; }
    static int dim(float t) { return lerpColor(accent(), 0xFF000000, t); }
    static int withA(int c, int a) { return (a << 24) | (c & 0xFFFFFF); }

    // ---------- renk yardımcıları ----------
    static int alpha(int argb, float mul) {
        int al = (int) (((argb >>> 24) & 0xFF) * mul);
        return (al << 24) | (argb & 0xFFFFFF);
    }
    static int lerpColor(int c1, int c2, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a = (int) (((c1 >>> 24) & 0xFF) + (((c2 >>> 24) & 0xFF) - ((c1 >>> 24) & 0xFF)) * t);
        int r = (int) (((c1 >> 16) & 0xFF) + (((c2 >> 16) & 0xFF) - ((c1 >> 16) & 0xFF)) * t);
        int g = (int) (((c1 >> 8) & 0xFF) + (((c2 >> 8) & 0xFF) - ((c1 >> 8) & 0xFF)) * t);
        int b = (int) ((c1 & 0xFF) + ((c2 & 0xFF) - (c1 & 0xFF)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
    /** Dikey renk geçişi (yukarıdan aşağı). */
    static void grad(DrawContext ctx, int x1, int y1, int x2, int y2, int c1, int c2) {
        int h = y2 - y1;
        if (h <= 0) return;
        for (int i = 0; i < h; i++) ctx.fill(x1, y1 + i, x2, y1 + i + 1, lerpColor(c1, c2, i / (float) h));
    }

    /** Ayarlanabilir değer (menüde kaydırma çubuğu olarak görünür). */
    public static class Setting {
        public final String name;
        public double value;
        public final double min, max;
        Setting(String name, double def, double min, double max) {
            this.name = name; this.value = def; this.min = min; this.max = max;
        }
    }

    /** Tek bir modül. */
    public static abstract class Module {
        public final String name, desc, category;
        public boolean enabled, expanded;
        public float anim = 0f;
        public final List<Setting> settings = new ArrayList<>();
        final KeyBinding key;

        Module(String name, String desc, String category, int defaultKey, KeyBinding.Category cat) {
            this.name = name;
            this.desc = desc;
            this.category = category;
            this.key = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.n55client." + name.toLowerCase().replace(" ", ""),
                    InputUtil.Type.KEYSYM, defaultKey, cat));
        }
        Setting setting(String n, double def, double min, double max) {
            Setting s = new Setting(n, def, min, max);
            settings.add(s);
            return s;
        }
        void onEnable(ClientPlayerEntity p) {}
        void onDisable(ClientPlayerEntity p) {}
        abstract void onTick(MinecraftClient mc, ClientPlayerEntity p);

        void toggle(ClientPlayerEntity p) {
            enabled = !enabled;
            if (enabled) onEnable(p); else onDisable(p);
        }
    }


    // ---------- Sunucu kilidi ----------
    /** Acikken (varsayilan) moduller herkese acik sunucularda calismaz. Menuden kapatilabilir. */
    static boolean serverLock = true;

    static boolean locked(MinecraftClient mc) {
        return serverLock && !mc.isInSingleplayer() && mc.getCurrentServerEntry() != null;
    }

    // ---------- Ayar kaydi ----------
    static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("n55client.properties");
    }

    static void saveConfig() {
        try {
            Properties pr = new Properties();
            pr.setProperty("serverLock", String.valueOf(serverLock));
            pr.setProperty("theme", String.valueOf(theme));
            for (Module m : MODULES)
                for (Setting st : m.settings) pr.setProperty(m.name + "." + st.name, String.valueOf(st.value));
            try (OutputStream out = Files.newOutputStream(configPath())) { pr.store(out, "55NCLIENT"); }
        } catch (Exception ignored) {}
    }

    static void loadConfig() {
        try {
            Path path = configPath();
            if (!Files.exists(path)) return;
            Properties pr = new Properties();
            try (InputStream in = Files.newInputStream(path)) { pr.load(in); }
            serverLock = Boolean.parseBoolean(pr.getProperty("serverLock", "true"));
            try { theme = Math.max(0, Math.min(THEMES.length - 1, Integer.parseInt(pr.getProperty("theme", "0")))); }
            catch (NumberFormatException ignored) {}
            for (Module m : MODULES)
                for (Setting st : m.settings) {
                    String v = pr.getProperty(m.name + "." + st.name);
                    if (v == null) continue;
                    try { st.value = Math.max(st.min, Math.min(st.max, Double.parseDouble(v))); }
                    catch (NumberFormatException ignored) {}
                }
        } catch (Exception ignored) {}
    }

    static final List<Module> MODULES = new ArrayList<>();
    static KeyBinding menuKey, menuKey2;
    static boolean rshiftWasDown = false;
    static boolean greeted = false;
    static final int NONE = GLFW.GLFW_KEY_UNKNOWN;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category cat = KeyBinding.Category.create(Identifier.of("n55client", "main"));

        menuKey = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.n55client.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_INSERT, cat));
        menuKey2 = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.n55client.menu2", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, cat));

        // ================= MOVEMENT =================
        MODULES.add(new Module("Fly", "Havada ucmani saglar", "Movement", GLFW.GLFW_KEY_R, cat) {
            final Setting spd = setting("Speed", 0.08, 0.02, 0.5);
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                p.getAbilities().allowFlying = true;
                p.getAbilities().setFlySpeed((float) spd.value);
            }
            void onDisable(ClientPlayerEntity p) {
                if (!p.isCreative() && !p.isSpectator()) {
                    p.getAbilities().allowFlying = false;
                    p.getAbilities().flying = false;
                }
                p.getAbilities().setFlySpeed(0.05f);
            }
        });

        MODULES.add(new Module("Speed", "Yerde hizli kosar", "Movement", GLFW.GLFW_KEY_G, cat) {
            final Setting mult = setting("Multiplier", 1.4, 1.0, 3.0);
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                if (p.isOnGround() && mc.options.forwardKey.isPressed()) {
                    Vec3d v = p.getVelocity();
                    p.setVelocity(v.x * mult.value, v.y, v.z * mult.value);
                }
            }
        });

        MODULES.add(new Module("Sprint", "Surekli kosar", "Movement", GLFW.GLFW_KEY_H, cat) {
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                if (mc.options.forwardKey.isPressed() && !p.isSneaking()) p.setSprinting(true);
            }
        });

        MODULES.add(new Module("Bhop", "Kosarken otomatik ziplar", "Movement", NONE, cat) {
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                if (mc.options.forwardKey.isPressed() && p.isOnGround()) p.jump();
            }
        });

        MODULES.add(new Module("HighJump", "Daha yuksege ziplar", "Movement", NONE, cat) {
            final Setting str = setting("Strength", 0.9, 0.42, 1.6);
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                p.getAttributeInstance(EntityAttributes.JUMP_STRENGTH).setBaseValue(str.value);
            }
            void onDisable(ClientPlayerEntity p) { p.getAttributeInstance(EntityAttributes.JUMP_STRENGTH).setBaseValue(0.42); }
        });

        MODULES.add(new Module("AirJump", "Havada tekrar ziplar", "Movement", NONE, cat) {
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                if (mc.options.jumpKey.isPressed() && !p.isOnGround() && p.age % 6 == 0) {
                    Vec3d v = p.getVelocity();
                    p.setVelocity(v.x, 0.42, v.z);
                }
            }
        });

        MODULES.add(new Module("Step", "Bloklara tirmanir", "Movement", NONE, cat) {
            final Setting h = setting("Height", 1.0, 0.6, 2.5);
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                p.getAttributeInstance(EntityAttributes.STEP_HEIGHT).setBaseValue(h.value);
            }
            void onDisable(ClientPlayerEntity p) { p.getAttributeInstance(EntityAttributes.STEP_HEIGHT).setBaseValue(0.6); }
        });

        MODULES.add(new Module("Jesus", "Suyun ustunde yurur", "Movement", NONE, cat) {
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                if (p.isTouchingWater() && !p.isSneaking()) {
                    Vec3d v = p.getVelocity();
                    p.setVelocity(v.x, 0.1, v.z);
                }
            }
        });

        MODULES.add(new Module("Glide", "Yavas duser", "Movement", NONE, cat) {
            final Setting fall = setting("FallSpeed", 0.05, 0.01, 0.2);
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                Vec3d v = p.getVelocity();
                if (!p.isOnGround() && v.y < -fall.value) p.setVelocity(v.x, -fall.value, v.z);
            }
        });

        MODULES.add(new Module("Spider", "Duvara tirmanir", "Movement", NONE, cat) {
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                if (p.horizontalCollision) {
                    Vec3d v = p.getVelocity();
                    p.setVelocity(v.x, 0.2, v.z);
                }
            }
        });

        MODULES.add(new Module("AutoWalk", "Otomatik ileri yurur", "Movement", NONE, cat) {
            void onTick(MinecraftClient mc, ClientPlayerEntity p) { mc.options.forwardKey.setPressed(true); }
            void onDisable(ClientPlayerEntity p) { MinecraftClient.getInstance().options.forwardKey.setPressed(false); }
        });

        MODULES.add(new Module("FastLadder", "Merdivende hizli tirmanir", "Movement", NONE, cat) {
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                if (p.isClimbing() && mc.options.forwardKey.isPressed()) {
                    Vec3d v = p.getVelocity();
                    p.setVelocity(v.x, 0.25, v.z);
                }
            }
        });

        // ================= COMBAT =================
        MODULES.add(new Module("KillAura", "Yakindaki yaratiklara vurur", "Combat", GLFW.GLFW_KEY_K, cat) {
            final Setting range = setting("Range", 4.0, 2.0, 6.0);
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                if (mc.world == null || mc.interactionManager == null) return;
                if (p.getAttackCooldownProgress(0.5f) < 1.0f) return;
                List<LivingEntity> list = mc.world.getEntitiesByClass(LivingEntity.class,
                    p.getBoundingBox().expand(range.value), e -> e != p && e.isAlive());
                if (list.isEmpty()) return;
                mc.interactionManager.attackEntity(p, list.get(0));
                p.swingHand(Hand.MAIN_HAND);
            }
        });

        // ================= PLAYER =================
        MODULES.add(new Module("NoFall", "Dusme hasari almaz", "Player", NONE, cat) {
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                if (p.fallDistance > 2.0 && p.networkHandler != null)
                    p.networkHandler.sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(true, p.horizontalCollision));
            }
        });

        MODULES.add(new Module("AutoRespawn", "Olunce otomatik doger", "Player", NONE, cat) {
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                if (p.isDead()) p.requestRespawn();
            }
        });

        MODULES.add(new Module("Sneak", "Surekli egilir", "Player", NONE, cat) {
            void onTick(MinecraftClient mc, ClientPlayerEntity p) { mc.options.sneakKey.setPressed(true); }
            void onDisable(ClientPlayerEntity p) { MinecraftClient.getInstance().options.sneakKey.setPressed(false); }
        });

        MODULES.add(new Module("AutoTotem", "Totemi sol ele koyar", "Combat", NONE, cat) {
            final Setting delay = setting("Delay", 2, 0, 20);
            int cd = 0;
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                if (cd > 0) { cd--; return; }
                if (mc.currentScreen != null || mc.interactionManager == null) return;
                if (p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
                for (int i = 0; i < 36; i++) {
                    if (p.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
                        int slot = i < 9 ? 36 + i : i;
                        mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, slot, 40, SlotActionType.SWAP, p);
                        cd = (int) delay.value;
                        return;
                    }
                }
            }
        });

        MODULES.add(new Module("TriggerBot", "Nisan aldigina otomatik vurur", "Combat", NONE, cat) {
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                if (mc.interactionManager == null) return;
                if (p.getAttackCooldownProgress(0.5f) < 1.0f) return;
                if (mc.targetedEntity instanceof LivingEntity t && t.isAlive()) {
                    mc.interactionManager.attackEntity(p, t);
                    p.swingHand(Hand.MAIN_HAND);
                }
            }
        });

        MODULES.add(new Module("AntiAFK", "AFK atilmamak icin ziplar", "Player", NONE, cat) {
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                if (p.age % 300 == 0 && p.isOnGround()) p.jump();
            }
        });

        MODULES.add(new Module("Nuker", "Etrafindaki bloklari kirar", "World", NONE, cat) {
            final Setting range = setting("Range", 4, 1, 6);
            final Setting perTick = setting("PerTick", 3, 1, 10);
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                if (mc.world == null || mc.interactionManager == null) return;
                int r = (int) range.value;
                int max = (int) perTick.value;
                int count = 0;
                BlockPos base = p.getBlockPos();
                double r2 = range.value * range.value;
                outer:
                for (int dx = -r; dx <= r; dx++) {
                    for (int dy = -r; dy <= r; dy++) {
                        for (int dz = -r; dz <= r; dz++) {
                            if (dx == 0 && dz == 0 && dy < 0) continue;
                            BlockPos pos = base.add(dx, dy, dz);
                            if (mc.world.getBlockState(pos).isAir()) continue;
                            if (mc.world.getBlockState(pos).getHardness(mc.world, pos) < 0) continue;
                            if (Vec3d.ofCenter(pos).squaredDistanceTo(p.getEyePos()) > r2) continue;
                            mc.interactionManager.updateBlockBreakingProgress(pos, Direction.UP);
                            if (++count >= max) break outer;
                        }
                    }
                }
            }
        });

        // ================= RENDER =================
        MODULES.add(new Module("Fullbright", "Her yer aydinlik gorunur", "Render", GLFW.GLFW_KEY_J, cat) {
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
            }
            void onDisable(ClientPlayerEntity p) { p.removeStatusEffect(StatusEffects.NIGHT_VISION); }
        });

        MODULES.add(new Module("ESP", "Yaratiklari duvar arkasindan parlatir", "Render", NONE, cat) {
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {
                if (mc.world == null) return;
                for (LivingEntity e : mc.world.getEntitiesByClass(LivingEntity.class,
                        p.getBoundingBox().expand(64.0), x -> x != p)) e.setGlowing(true);
            }
            void onDisable(ClientPlayerEntity p) {
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc.world == null) return;
                for (LivingEntity e : mc.world.getEntitiesByClass(LivingEntity.class,
                        p.getBoundingBox().expand(64.0), x -> x != p)) e.setGlowing(false);
            }
        });

        MODULES.add(new Module("Coords", "Koordinatlari ekranda gosterir", "Render", NONE, cat) {
            void onTick(MinecraftClient mc, ClientPlayerEntity p) {}
        });

        loadConfig();

        // ================= TICK =================
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            boolean down = GLFW.glfwGetKey(mc.getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
            if (down && !rshiftWasDown) {
                if (mc.currentScreen == null) mc.setScreen(new MenuScreen());
                else if (mc.currentScreen instanceof MenuScreen) mc.setScreen(null);
            }
            rshiftWasDown = down;
            while (menuKey.wasPressed()) { if (mc.currentScreen == null) mc.setScreen(new MenuScreen()); }
            while (menuKey2.wasPressed()) { if (mc.currentScreen == null) mc.setScreen(new MenuScreen()); }

            ClientPlayerEntity p = mc.player;
            if (p == null) { greeted = false; return; }
            if (!greeted) {
                greeted = true;
                p.sendMessage(Text.literal("\u00a7d[" + NAME + "] \u00a7fYuklendi. Menu: Sag Shift veya Insert"), false);
            }
            for (Module m : MODULES) {
                while (m.key.wasPressed()) m.toggle(p);
                if (m.enabled && !locked(mc)) m.onTick(mc, p);
            }
        });

        // ================= HUD =================
        HudElementRegistry.addLast(Identifier.of("n55client", "arraylist"), (ctx, tick) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            float time = (System.currentTimeMillis() % 4000L) / 4000f;

            // Sol ust filigran
            String wm = NAME + "  |  " + mc.getCurrentFps() + " FPS";
            int ww = mc.textRenderer.getWidth(wm);
            ctx.fill(2, 2, ww + 12, 15, 0xA0101018);
            ctx.fill(2, 2, 4, 15, accent());
            ctx.drawTextWithShadow(mc.textRenderer, wm, 8, 5, 0xFFFFFFFF);

            if (locked(mc)) {
                ctx.drawTextWithShadow(mc.textRenderer, "SUNUCU KILIDI AKTIF - moduller calismaz", 8, 19, 0xFFFF5555);
            }
            for (Module cm : MODULES) {
                if (cm.enabled && cm.name.equals("Coords") && mc.player != null) {
                    String c = "XYZ: " + (int) mc.player.getX() + " " + (int) mc.player.getY() + " " + (int) mc.player.getZ();
                    ctx.drawTextWithShadow(mc.textRenderer, c, 8, ctx.getScaledWindowHeight() - 14, 0xFFFFFFFF);
                }
            }

            // Sag ust modul listesi
            List<Module> on = new ArrayList<>();
            for (Module m : MODULES) if (m.enabled) on.add(m);
            on.sort((a, b) -> mc.textRenderer.getWidth(b.name) - mc.textRenderer.getWidth(a.name));

            int y = 3;
            int sw = ctx.getScaledWindowWidth();
            int idx = 0;
            for (Module m : on) {
                float t = (float) (0.5 + 0.5 * Math.sin((time + idx * 0.08f) * Math.PI * 2));
                int col = lerpColor(accent(), accent2(), t);
                int w = mc.textRenderer.getWidth(m.name);
                ctx.fill(sw - w - 9, y - 1, sw - 2, y + 10, 0xA0101018);
                ctx.fill(sw - 2, y - 1, sw, y + 10, col);
                ctx.drawTextWithShadow(mc.textRenderer, m.name, sw - w - 6, y, col);
                y += 11;
                idx++;
            }
        });
    }

    /**
     * Koyu temalı ClickGUI.
     * Sol tik: modulu ac/kapat | Sag tik: ayarlari ac/kapat (basliga sag tik: paneli kucult)
     * Basliktan tutup surukle: paneli tasi | Ayar cubugunda basili tutup surukle: degeri degistir
     */
    public static class MenuScreen extends Screen {

        private static final int PW = 112, HH = 20, RH = 18, SH = 16, GAP = 8, TOP = 34;
        private static final int BG = 0xFF14141C, BG_HOVER = 0xFF1F1F2C, TRACK_OFF = 0xFF33334A;

        // Pozisyonlar menu kapatilip acilsa da hatirlanir
        private static int[] px, py;
        private static boolean[] collapsed;

        private boolean leftWasDown = true, rightWasDown = true;
        private int dragging = -1, dragDX, dragDY;
        private long openTime;

        public MenuScreen() {
            super(Text.literal(NAME));
        }

        @Override
        protected void init() {
            leftWasDown = true;
            rightWasDown = true;
            dragging = -1;
            openTime = System.currentTimeMillis();
            int n = CATEGORIES.length;
            if (px == null || px.length != n) {
                px = new int[n];
                py = new int[n];
                collapsed = new boolean[n];
                int total = n * PW + (n - 1) * GAP;
                int startX = this.width / 2 - total / 2;
                for (int i = 0; i < n; i++) {
                    px[i] = startX + i * (PW + GAP);
                    py[i] = TOP;
                }
            }
        }

        @Override
        public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
            super.render(ctx, mouseX, mouseY, delta);

            float fade = Math.min(1f, (System.currentTimeMillis() - openTime) / 180f);
            if (fade < 0.12f) return;

            MinecraftClient mc = MinecraftClient.getInstance();
            long win = mc.getWindow().getHandle();
            boolean ld = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            boolean rd = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
            boolean lClick = ld && !leftWasDown;
            boolean rClick = rd && !rightWasDown;
            leftWasDown = ld;
            rightWasDown = rd;

            // Surukleme
            if (dragging >= 0) {
                if (ld) {
                    px[dragging] = Math.max(0, Math.min(this.width - PW, mouseX - dragDX));
                    py[dragging] = Math.max(0, Math.min(this.height - HH, mouseY - dragDY));
                } else {
                    dragging = -1;
                }
            }

            Module hovered = null;

            for (int i = 0; i < CATEGORIES.length; i++) {
                String cat = CATEGORIES[i];
                int x = px[i], y = py[i];

                // ---- baslik ----
                grad(ctx, x, y, x + PW, y + HH, alpha(dim(0.55f), fade), alpha(BG, fade));
                ctx.fill(x, y + HH - 2, x + PW, y + HH, alpha(accent(), fade));
                ctx.drawTextWithShadow(this.textRenderer, cat, x + 8, y + 6, alpha(0xFFFFFFFF, fade));
                ctx.drawTextWithShadow(this.textRenderer, collapsed[i] ? "+" : "-", x + PW - 12, y + 6, alpha(0xFFAAAACC, fade));

                boolean inHeader = mouseX >= x && mouseX < x + PW && mouseY >= y && mouseY < y + HH;
                if (inHeader && lClick && dragging < 0) {
                    dragging = i;
                    dragDX = mouseX - x;
                    dragDY = mouseY - y;
                }
                if (inHeader && rClick) collapsed[i] = !collapsed[i];
                if (collapsed[i]) continue;

                // ---- moduller ----
                int cy = y + HH;
                for (Module m : MODULES) {
                    if (!m.category.equals(cat)) continue;

                    m.anim += ((m.enabled ? 1f : 0f) - m.anim) * 0.25f;

                    boolean hover = mouseX >= x && mouseX < x + PW && mouseY >= cy && mouseY < cy + RH;
                    if (hover) hovered = m;

                    ctx.fill(x, cy, x + PW, cy + RH, alpha(hover ? BG_HOVER : BG, fade));
                    if (m.anim > 0.02f) {
                        int top = alpha(lerpColor(withA(dim(0.35f), 0), withA(dim(0.35f), 0xD0), m.anim), fade);
                        int bot = alpha(lerpColor(withA(dim(0.35f), 0), withA(dim(0.35f), 0x80), m.anim), fade);
                        grad(ctx, x, cy, x + PW, cy + RH, top, bot);
                        ctx.fill(x, cy, x + 2, cy + RH, alpha(lerpColor(0x00000000 | (accent() & 0xFFFFFF), accent(), m.anim), fade));
                    }

                    int textCol = lerpColor(0xFFA8A8BC, 0xFFFFFFFF, m.anim);
                    ctx.drawTextWithShadow(this.textRenderer, m.name, x + 8, cy + 5, alpha(textCol, fade));

                    if (!m.settings.isEmpty()) {
                        ctx.drawTextWithShadow(this.textRenderer, m.expanded ? "-" : "+", x + PW - 40, cy + 5, alpha(0xFF8888AA, fade));
                    }

                    // Acma-kapama anahtari
                    int tx = x + PW - 28, ty = cy + 5;
                    ctx.fill(tx, ty, tx + 20, ty + 8, alpha(lerpColor(TRACK_OFF, accent(), m.anim), fade));
                    int kx = tx + 1 + (int) (m.anim * 11);
                    ctx.fill(kx, ty + 1, kx + 7, ty + 7, alpha(0xFFFFFFFF, fade));

                    if (hover && dragging < 0) {
                        if (lClick && mc.player != null) m.toggle(mc.player);
                        if (rClick && !m.settings.isEmpty()) m.expanded = !m.expanded;
                    }
                    cy += RH;

                    // ---- ayar cubuklari ----
                    if (m.expanded) {
                        for (Setting s : m.settings) {
                            boolean sh = mouseX >= x && mouseX < x + PW && mouseY >= cy && mouseY < cy + SH;
                            if (sh && ld && dragging < 0) {
                                double f = (mouseX - x) / (double) PW;
                                f = Math.max(0.0, Math.min(1.0, f));
                                s.value = Math.round((s.min + f * (s.max - s.min)) * 100.0) / 100.0;
                            }
                            double frac = (s.value - s.min) / (s.max - s.min);
                            int fillW = (int) (PW * frac);
                            ctx.fill(x, cy, x + PW, cy + SH, alpha(0xFF0F0F16, fade));
                            ctx.fill(x, cy, x + fillW, cy + SH, alpha(dim(0.45f), fade));
                            ctx.fill(Math.max(x, x + fillW - 2), cy, x + fillW, cy + SH, alpha(accent(), fade));
                            ctx.drawTextWithShadow(this.textRenderer, s.name, x + 8, cy + 4, alpha(0xFFDDDDEE, fade));
                            String val = String.valueOf(s.value);
                            ctx.drawTextWithShadow(this.textRenderer, val,
                                x + PW - this.textRenderer.getWidth(val) - 6, cy + 4, alpha(0xFFFFFFFF, fade));
                            cy += SH;
                        }
                    }
                }
                ctx.fill(x, cy, x + PW, cy + 2, alpha(accent(), fade));
            }

            // ---- sunucu kilidi dugmesi ----
            String lk = "Sunucu kilidi: " + (serverLock ? "ACIK" : "KAPALI");
            int lw = this.textRenderer.getWidth(lk) + 14;
            boolean lh = mouseX >= 8 && mouseX < 8 + lw && mouseY >= 8 && mouseY < 24;
            ctx.fill(8, 8, 8 + lw, 24, alpha(lh ? 0xFF2A2A3A : 0xFF14141C, fade));
            ctx.fill(8, 8, 10, 24, alpha(serverLock ? 0xFF55FF55 : 0xFFFF5555, fade));
            ctx.drawTextWithShadow(this.textRenderer, lk, 15, 12, alpha(0xFFFFFFFF, fade));
            if (lh && lClick && dragging < 0) serverLock = !serverLock;

            // ---- tema dugmesi ----
            String tm = "Tema: " + THEME_NAMES[theme];
            int tw2 = this.textRenderer.getWidth(tm) + 14;
            int tx2 = 8 + lw + 8;
            boolean th = mouseX >= tx2 && mouseX < tx2 + tw2 && mouseY >= 8 && mouseY < 24;
            ctx.fill(tx2, 8, tx2 + tw2, 24, alpha(th ? 0xFF2A2A3A : 0xFF14141C, fade));
            ctx.fill(tx2, 8, tx2 + 2, 24, alpha(accent(), fade));
            ctx.drawTextWithShadow(this.textRenderer, tm, tx2 + 7, 12, alpha(0xFFFFFFFF, fade));
            if (th && lClick && dragging < 0) theme = (theme + 1) % THEMES.length;

            // ---- baslik ----
            ctx.drawCenteredTextWithShadow(this.textRenderer, NAME, this.width / 2, 10, alpha(accent(), fade));

            // ---- ipucu cubugu ----
            String tip = hovered != null
                ? hovered.name + "  -  " + hovered.desc
                    + (hovered.key.isUnbound() ? "" : "   [" + hovered.key.getBoundKeyLocalizedText().getString() + "]")
                : "Sol tik: ac/kapat   Sag tik: ayarlar   Basliktan tut: tasi   Sag Shift: kapat";
            int tw = this.textRenderer.getWidth(tip);
            int bx = this.width / 2 - tw / 2;
            ctx.fill(bx - 8, this.height - 24, bx + tw + 8, this.height - 8, alpha(0xC0101018, fade));
            ctx.fill(bx - 8, this.height - 24, bx + tw + 8, this.height - 23, alpha(accent(), fade));
            ctx.drawTextWithShadow(this.textRenderer, tip, bx, this.height - 19, alpha(0xFFFFFFFF, fade));
        }

        @Override
        public void removed() {
            saveConfig();
        }

        @Override
        public boolean shouldPause() {
            return false;
        }
    }
}
