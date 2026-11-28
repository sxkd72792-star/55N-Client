package dev.n55.client.module;

import dev.n55.client.core.Category;
import dev.n55.client.core.Module;
import dev.n55.client.core.Setting;
import net.minecraft.block.BlockState;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Extra combat / movement / world modules. Every one of them stays OFF on multiplayer servers
 * unless "Allow on servers" is switched on in its settings (single player is always fine).
 */
public final class Extra {
    private Extra() {
    }

    // ---------------------------------------------------------------- Combat
    public static final class KillAura extends Module {
        public final Setting.Num range = add(new Setting.Num("Range", 3.0, 2.0, 6.0, 0.1));
        public final Setting.Bool waitCooldown = add(new Setting.Bool("Wait for cooldown", true));
        public final Setting.Num delay = add(new Setting.Num("Delay (ticks)", 10, 1, 20, 1));
        public final Setting.Bool players = add(new Setting.Bool("Players", true));
        public final Setting.Bool hostile = add(new Setting.Bool("Hostile mobs", true));
        public final Setting.Bool passive = add(new Setting.Bool("Passive mobs", false));
        public final Setting.Mode priority = add(new Setting.Mode("Priority", "Closest", "Lowest health"));
        public final Setting.Bool allowServers = add(new Setting.Bool("Allow on servers", false));
        private int timer;

        public KillAura() {
            super("KillAura", "Attacks nearby targets automatically.", Category.COMBAT);
        }

        @Override
        public void onTick() {
            ClientPlayerEntity p = mc.player;
            ClientWorld w = mc.world;
            if (p == null || w == null || mc.interactionManager == null) return;
            if (blocked(allowServers) || mc.currentScreen != null || !p.isAlive() || p.isSpectator()) return;
            timer++;
            boolean ready = waitCooldown.get() ? p.getAttackCooldownProgress(0.5f) >= 1f : timer >= delay.asInt();
            if (!ready) return;

            double r = range.get();
            Entity best = null;
            double bestScore = Double.MAX_VALUE;
            for (Entity e : w.getEntities()) {
                if (e == p || !(e instanceof LivingEntity le) || !le.isAlive() || e instanceof ArmorStandEntity) continue;
                boolean ok = (e instanceof PlayerEntity && players.get())
                        || (e instanceof Monster && hostile.get())
                        || (e instanceof PassiveEntity && passive.get());
                if (!ok) continue;
                double d = p.distanceTo(e);
                if (d > r) continue;
                double score = priority.index() == 1 ? le.getHealth() : d;
                if (score < bestScore) {
                    bestScore = score;
                    best = e;
                }
            }
            if (best == null) return;
            mc.interactionManager.attackEntity(p, best);
            p.swingHand(Hand.MAIN_HAND);
            timer = 0;
        }
    }

    // ---------------------------------------------------------------- World
    public static final class Nuker extends Module {
        public final Setting.Num range = add(new Setting.Num("Range", 4, 1, 6, 1));
        public final Setting.Num perTick = add(new Setting.Num("Blocks per tick", 1, 1, 8, 1));
        public final Setting.Bool onlyAbove = add(new Setting.Bool("Skip blocks below feet", true));
        public final Setting.Bool allowServers = add(new Setting.Bool("Allow on servers", false));

        public Nuker() {
            super("Nuker", "Breaks blocks around you.", Category.WORLD);
        }

        @Override
        public void onTick() {
            ClientPlayerEntity p = mc.player;
            ClientWorld w = mc.world;
            if (p == null || w == null || mc.interactionManager == null) return;
            if (blocked(allowServers) || mc.currentScreen != null || p.isSpectator()) return;
            int r = range.asInt();
            double max = range.get() + 0.5;
            BlockPos center = p.getBlockPos();
            List<BlockPos> targets = new ArrayList<>();
            for (int x = -r; x <= r; x++) {
                for (int y = -r; y <= r; y++) {
                    if (onlyAbove.get() && y < 0) continue;
                    for (int z = -r; z <= r; z++) {
                        BlockPos pos = center.add(x, y, z);
                        if (p.getEyePos().squaredDistanceTo(Vec3d.ofCenter(pos)) > max * max) continue;
                        BlockState s = w.getBlockState(pos);
                        if (s.isAir() || !s.getFluidState().isEmpty()) continue;
                        if (s.getHardness(w, pos) < 0) continue; // bedrock etc.
                        targets.add(pos);
                    }
                }
            }
            targets.sort((a, b) -> Double.compare(Vec3d.ofCenter(a).squaredDistanceTo(p.getEyePos()),
                    Vec3d.ofCenter(b).squaredDistanceTo(p.getEyePos())));
            int n = Math.min(perTick.asInt(), targets.size());
            for (int i = 0; i < n; i++) {
                mc.interactionManager.updateBlockBreakingProgress(targets.get(i), Direction.UP);
            }
            if (n > 0) p.swingHand(Hand.MAIN_HAND);
        }
    }

    // ---------------------------------------------------------------- Movement
    public static final class Speed extends Module {
        public final Setting.Num speed = add(new Setting.Num("Speed", 1.4, 1.0, 4.0, 0.1));
        public final Setting.Bool allowServers = add(new Setting.Bool("Allow on servers", false));

        public Speed() {
            super("Speed", "Moves faster on the ground and in the air.", Category.MOVEMENT);
        }

        @Override
        public void onTick() {
            ClientPlayerEntity p = mc.player;
            if (p == null || blocked(allowServers) || p.isSneaking() || p.hasVehicle()) return;
            double forward = (mc.options.forwardKey.isPressed() ? 1 : 0) - (mc.options.backKey.isPressed() ? 1 : 0);
            double strafe = (mc.options.leftKey.isPressed() ? 1 : 0) - (mc.options.rightKey.isPressed() ? 1 : 0);
            if (forward == 0 && strafe == 0) return;
            double yaw = Math.toRadians(p.getYaw());
            double dx = forward * -Math.sin(yaw) + strafe * Math.cos(yaw);
            double dz = forward * Math.cos(yaw) + strafe * Math.sin(yaw);
            double len = Math.sqrt(dx * dx + dz * dz);
            double s = 0.28 * speed.get();
            Vec3d v = p.getVelocity();
            p.setVelocity(dx / len * s, v.y, dz / len * s);
        }
    }

    public static final class Flight extends Module {
        public final Setting.Num speed = add(new Setting.Num("Fly speed", 0.1, 0.05, 0.5, 0.05));
        public final Setting.Bool allowServers = add(new Setting.Bool("Allow on servers", false));

        public Flight() {
            super("Flight", "Creative-style flying.", Category.MOVEMENT);
        }

        @Override
        public void onTick() {
            ClientPlayerEntity p = mc.player;
            if (p == null || blocked(allowServers)) return;
            p.getAbilities().allowFlying = true;
            p.getAbilities().setFlySpeed(speed.get().floatValue());
        }

        @Override
        public void onDisable() {
            ClientPlayerEntity p = mc.player;
            if (p == null) return;
            if (!p.isCreative() && !p.isSpectator()) {
                p.getAbilities().allowFlying = false;
                p.getAbilities().flying = false;
            }
            p.getAbilities().setFlySpeed(0.05f);
        }
    }

    public static final class Step extends Module {
        public final Setting.Num height = add(new Setting.Num("Height", 1.0, 1.0, 2.5, 0.5));
        public final Setting.Bool allowServers = add(new Setting.Bool("Allow on servers", false));

        public Step() {
            super("Step", "Walk up blocks without jumping.", Category.MOVEMENT);
        }

        @Override
        public void onTick() {
            ClientPlayerEntity p = mc.player;
            if (p == null) return;
            EntityAttributeInstance a = p.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
            if (a != null) a.setBaseValue(blocked(allowServers) ? 0.6 : height.get());
        }

        @Override
        public void onDisable() {
            ClientPlayerEntity p = mc.player;
            if (p == null) return;
            EntityAttributeInstance a = p.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
            if (a != null) a.setBaseValue(0.6);
        }
    }
}
