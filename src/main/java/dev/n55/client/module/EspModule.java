package dev.n55.client.module;

import dev.n55.client.core.Category;
import dev.n55.client.core.Module;
import dev.n55.client.setting.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * ESP through the game's own entity outline (glow) renderer, driven by a mixin on Entity#isGlowing.
 * By default it only works in singleplayer; "Allow on servers" must be turned on explicitly.
 */
public abstract class EspModule extends Module {
    private static final List<EspModule> ACTIVE = new ArrayList<>();

    protected final Setting.Num distance = add(new Setting.Num("Distance", 64, 8, 256, 8));
    protected final Setting.Bool allowServers = add(new Setting.Bool("Allow on servers", false));

    protected EspModule(String name, String description) {
        super(name, description, Category.RENDER);
    }

    protected abstract boolean matches(Entity e);

    @Override protected void onEnable() { if (!ACTIVE.contains(this)) ACTIVE.add(this); }
    @Override protected void onDisable() { ACTIVE.remove(this); }

    private boolean test(Entity e, MinecraftClient mc) {
        if (mc.player == null || e == mc.player) return false;
        if (!mc.isInSingleplayer() && !allowServers.get()) return false;
        double d = distance.get();
        if (e.squaredDistanceTo(mc.player) > d * d) return false;
        return matches(e);
    }

    /** Called from the Entity mixin. */
    public static boolean shouldGlow(Entity e) {
        if (ACTIVE.isEmpty()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        for (EspModule m : ACTIVE) {
            if (m.test(e, mc)) return true;
        }
        return false;
    }

    public static final class PlayerEsp extends EspModule {
        public PlayerEsp() { super("PlayerESP", "Outlines other players through walls."); }
        @Override protected boolean matches(Entity e) { return e instanceof PlayerEntity; }
    }

    public static final class EntityEsp extends EspModule {
        private final Setting.Bool hostile = add(new Setting.Bool("Hostile mobs", true));
        private final Setting.Bool other = add(new Setting.Bool("Other mobs", true));
        public EntityEsp() { super("EntityESP", "Outlines mobs and animals through walls."); }
        @Override protected boolean matches(Entity e) {
            if (!(e instanceof LivingEntity) || e instanceof PlayerEntity) return false;
            return e instanceof HostileEntity ? hostile.get() : other.get();
        }
    }

    public static final class ItemEsp extends EspModule {
        public ItemEsp() { super("ItemESP", "Outlines dropped items through walls."); }
        @Override protected boolean matches(Entity e) { return e instanceof ItemEntity; }
    }
}
