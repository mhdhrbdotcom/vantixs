package dev.vantix.modules;

import dev.vantix.module.Category;
import dev.vantix.module.Module;
import dev.vantix.module.ModuleManager;
import dev.vantix.settings.SliderSetting;
import dev.vantix.settings.BoolSetting;
import dev.vantix.util.Game;
import dev.vantix.hud.Notifications;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

public final class MovementExtraModules {
    private MovementExtraModules() { }

    public static void register(ModuleManager m) {
        m.register(new ElytraBoost(), new Parkour(), new Hover(), new WaterSpeed(), new Dash(), new LongJump(),
            new AntiLevitation(), new SneakSpeed(), new EdgeSneak());
    }

    public static final class ElytraBoost extends Module {
        private final SliderSetting power = slider("Siła", 0.05, 0.01, 0.3, 0.01);
        private final SliderSetting max = slider("Maks. prędkość", 1.8, 0.5, 4.0, 0.1);

        public ElytraBoost() { super("ElytraBoost", Category.MOVEMENT, "Podczas lotu na elytrach, trzymając spację, przyspiesza w kierunku patrzenia."); }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (!p.isFallFlying() || !mc.options.keyJump.isDown()) return;
            Vec3 d = p.getDeltaMovement();
            if (d.length() >= max.get()) return;
            Vec3 look = p.getLookAngle();
            p.setDeltaMovement(d.add(look.x * power.get(), look.y * power.get(), look.z * power.get()));
        }
    }

    public static final class Parkour extends Module {
        public Parkour() { super("Parkour", Category.MOVEMENT, "Automatycznie skacze na krawędzi bloku."); }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (!p.onGround() || !Game.Move.moving(mc.options) || mc.options.keyShift.isDown()) return;
            Vec3 d = p.getDeltaMovement();
            BlockPos ahead = BlockPos.containing(p.getX() + d.x * 4.0, p.getY() - 0.5, p.getZ() + d.z * 4.0);
            if (mc.level.getBlockState(ahead).isAir()) p.jumpFromGround();
        }
    }

    public static final class Hover extends Module {
        public Hover() { super("Hover", Category.MOVEMENT, "W powietrzu zatrzymuje opadanie (bez spacji i shifta)."); }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (p.onGround() || mc.options.keyJump.isDown() || mc.options.keyShift.isDown()) return;
            Vec3 d = p.getDeltaMovement();
            p.setDeltaMovement(d.x, 0.0, d.z);
        }
    }

    public static final class WaterSpeed extends Module {
        private final SliderSetting mult = slider("Mnożnik", 1.5, 1.0, 3.0, 0.1);

        public WaterSpeed() { super("WaterSpeed", Category.MOVEMENT, "Szybsze pływanie."); }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (!p.isInWater()) return;
            Vec3 h = Game.Move.dir(p, mc.options);
            if (h == null) return;
            Vec3 d = p.getDeltaMovement();
            double sp = Math.max(0.12, Math.sqrt(d.x * d.x + d.z * d.z)) * mult.get();
            sp = Math.min(sp, 0.6);
            p.setDeltaMovement(h.x * sp, d.y, h.z * sp);
        }
    }

    /** Jednorazowy zryw do przodu (przypisz bind). */
    public static final class Dash extends Module {
        private final SliderSetting power = slider("Siła", 1.0, 0.3, 3.0, 0.1);

        public Dash() { super("Dash", Category.MOVEMENT, "Jednorazowy zryw w kierunku patrzenia (przypisz bind)."); action = true; }

        @Override
        protected void onEnable(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (p == null) return;
            Vec3 look = p.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0.0, look.z);
            if (flat.lengthSqr() < 1.0E-4) return;
            flat = flat.normalize().scale(power.get());
            Vec3 d = p.getDeltaMovement();
            p.setDeltaMovement(flat.x, Math.max(d.y, 0.15), flat.z);
        }
    }

    public static final class LongJump extends Module {
        private final SliderSetting boost = slider("Siła", 0.45, 0.1, 1.5, 0.05);

        public LongJump() { super("LongJump", Category.MOVEMENT, "Skok do przodu: przy wybiciu dodaje poziomy rozpęd."); }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (!p.onGround() || !mc.options.keyJump.isDown()) return;
            Vec3 h = Game.Move.dir(p, mc.options);
            if (h == null) return;
            Vec3 d = p.getDeltaMovement();
            p.setDeltaMovement(d.x + h.x * boost.get(), d.y, d.z + h.z * boost.get());
        }
    }

    public static final class AntiLevitation extends Module {
        public AntiLevitation() { super("AntiLevitation", Category.MOVEMENT, "Usuwa efekt lewitacji po stronie klienta."); }

        @Override
        public void onTick(Minecraft mc) {
            if (mc.player.hasEffect(MobEffects.LEVITATION)) mc.player.removeEffect(MobEffects.LEVITATION);
        }
    }

    public static final class SneakSpeed extends Module {
        private final SliderSetting mult = slider("Mnożnik", 2.5, 1.0, 5.0, 0.1);

        public SneakSpeed() { super("SneakSpeed", Category.MOVEMENT, "Szybsze skradanie się."); }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (!mc.options.keyShift.isDown() || !p.onGround()) return;
            Vec3 h = Game.Move.dir(p, mc.options);
            if (h == null) return;
            double sp = 0.065 * mult.get();
            Vec3 d = p.getDeltaMovement();
            p.setDeltaMovement(h.x * sp, d.y, h.z * sp);
        }
    }

    /** Sam kuca przy krawedzi bloku, zeby nie spasc. */
    public static final class EdgeSneak extends Module {
        private boolean held;

        public EdgeSneak() { super("EdgeSneak", Category.MOVEMENT, "Automatycznie kuca przy krawędzi bloku."); }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            Vec3 d = p.getDeltaMovement();
            BlockPos ahead = BlockPos.containing(p.getX() + d.x * 4.0, p.getY() - 0.5, p.getZ() + d.z * 4.0);
            boolean edge = p.onGround() && Game.Move.moving(mc.options) && mc.level.getBlockState(ahead).isAir();
            if (edge) { mc.options.keyShift.setDown(true); held = true; }
            else if (held) { mc.options.keyShift.setDown(false); held = false; }
        }

        @Override protected void onDisable(Minecraft mc) { if (held) mc.options.keyShift.setDown(false); held = false; }
    }
}
