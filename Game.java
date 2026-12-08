package dev.vantix.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public final class Game {
    private Game() { }

    public static boolean ready(Minecraft mc) {
        return mc.player != null && mc.level != null && mc.gameMode != null;
    }

    public static void chat(Minecraft mc, String text) {
        if (mc.player != null) mc.player.displayClientMessage(Component.literal(text), false);
    }

    public static void actionBar(Minecraft mc, String text) {
        if (mc.player != null) mc.player.displayClientMessage(Component.literal(text), true);
    }

    /** Wszystkie nazwy API zwiazane z hotbarem sa tylko tutaj - jedno miejsce do poprawki. */
    public static final class Hotbar {
        private Hotbar() { }

        public static int current(LocalPlayer p) { return p.getInventory().getSelectedSlot(); }

        public static void select(LocalPlayer p, int slot) { p.getInventory().setSelectedSlot(slot); }

        public static int find(LocalPlayer p, Predicate<ItemStack> test) {
            for (int i = 0; i < 9; i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (!s.isEmpty() && test.test(s)) return i;
            }
            return -1;
        }

        public static int find(LocalPlayer p, Item item) { return find(p, s -> s.is(item)); }
    }

    public static final class Rot {
        private Rot() { }

        /** Zwraca {yaw, pitch} w stopniach (yaw 0 = +Z, jak w Minecrafcie). */
        public static float[] to(Vec3 from, Vec3 target) {
            double dx = target.x - from.x, dy = target.y - from.y, dz = target.z - from.z;
            double h = Math.sqrt(dx * dx + dz * dz);
            float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
            float pitch = (float) -Math.toDegrees(Math.atan2(dy, h));
            return new float[]{yaw, pitch};
        }

        public static float diff(float from, float to) { return Mth.wrapDegrees(to - from); }

        public static double angleTo(LocalPlayer p, Vec3 target) {
            float[] t = to(p.getEyePosition(), target);
            double dy = diff(p.getYRot(), t[0]);
            double dp = t[1] - p.getXRot();
            return Math.sqrt(dy * dy + dp * dp);
        }

        public static void smooth(LocalPlayer p, float[] target, float maxStep) {
            float dy = Mth.clamp(diff(p.getYRot(), target[0]), -maxStep, maxStep);
            float dp = Mth.clamp(target[1] - p.getXRot(), -maxStep, maxStep);
            p.setYRot(p.getYRot() + dy);
            p.setXRot(Mth.clamp(p.getXRot() + dp, -90.0f, 90.0f));
        }
    }

    public static final class Move {
        private Move() { }

        public static boolean moving(Options o) {
            return o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown() || o.keyRight.isDown();
        }

        /** Jednostkowy wektor poziomy zgodny z wcisnietymi klawiszami, albo null gdy brak ruchu. */
        public static Vec3 dir(LocalPlayer p, Options o) {
            double f = (o.keyUp.isDown() ? 1 : 0) - (o.keyDown.isDown() ? 1 : 0);
            double s = (o.keyLeft.isDown() ? 1 : 0) - (o.keyRight.isDown() ? 1 : 0);
            if (f == 0 && s == 0) return null;
            double len = Math.sqrt(f * f + s * s);
            f /= len; s /= len;
            double r = Math.toRadians(p.getYRot());
            double sin = Math.sin(r), cos = Math.cos(r);
            return new Vec3(s * cos - f * sin, 0.0, f * cos + s * sin);
        }
    }

    public static final class Targets {
        private Targets() { }

        public static List<LivingEntity> living(Minecraft mc, double range) {
            LocalPlayer p = mc.player;
            List<LivingEntity> out = new ArrayList<>();
            AABB box = p.getBoundingBox().inflate(range);
            for (Entity e : mc.level.getEntities(p, box, x -> x instanceof LivingEntity)) {
                LivingEntity l = (LivingEntity) e;
                if (l == p || !l.isAlive() || l.isSpectator()) continue;
                if (p.distanceTo(l) > range) continue;
                out.add(l);
            }
            return out;
        }

        /** Najblizszy cel; halfFov to polowa kata widzenia w stopniach (yaw), 180+ = bez ograniczenia. */
        public static LivingEntity best(Minecraft mc, double range, boolean players, boolean mobs, double halfFov) {
            LocalPlayer p = mc.player;
            LivingEntity best = null;
            double bestDist = Double.MAX_VALUE;
            for (LivingEntity l : living(mc, range)) {
                boolean ok = (players && l instanceof Player) || (mobs && l instanceof Enemy);
                if (!ok) continue;
                if (halfFov < 180.0) {
                    float yaw = Rot.to(p.getEyePosition(), l.getBoundingBox().getCenter())[0];
                    if (Math.abs(Rot.diff(p.getYRot(), yaw)) > halfFov) continue;
                }
                double d = p.distanceTo(l);
                if (d < bestDist) { bestDist = d; best = l; }
            }
            return best;
        }

        public static Player nearestPlayer(Minecraft mc, double range) {
            return (Player) best(mc, range, true, false, 360.0);
        }
    }

    public static final class Placer {
        private Placer() { }

        public static boolean tryPlace(Minecraft mc, BlockPos pos) {
            LocalPlayer p = mc.player;
            BlockState here = mc.level.getBlockState(pos);
            if (!here.canBeReplaced()) return false;
            if (p.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos)) > 36.0) return false;
            for (Direction d : Direction.values()) {
                BlockPos n = pos.relative(d);
                BlockState ns = mc.level.getBlockState(n);
                if (ns.isAir() || ns.canBeReplaced()) continue;
                Direction face = d.getOpposite();
                Vec3 hit = Vec3.atCenterOf(n).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
                InteractionResult r = mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, n, false));
                if (r.consumesAction()) {
                    p.swing(InteractionHand.MAIN_HAND);
                    return true;
                }
                return false;
            }
            return false;
        }

        public static boolean place(Minecraft mc, BlockPos pos, Predicate<ItemStack> item) {
            LocalPlayer p = mc.player;
            int slot = Hotbar.find(p, item);
            if (slot < 0) return false;
            int prev = Hotbar.current(p);
            if (slot != prev) Hotbar.select(p, slot);
            boolean ok = tryPlace(mc, pos);
            if (slot != prev) Hotbar.select(p, prev);
            return ok;
        }

        public static boolean place(Minecraft mc, BlockPos pos, Item item) { return place(mc, pos, s -> s.is(item)); }
    }
}
