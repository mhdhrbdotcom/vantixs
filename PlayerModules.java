package dev.vantix.modules;

import dev.vantix.module.Category;
import dev.vantix.module.Module;
import dev.vantix.module.ModuleManager;
import dev.vantix.settings.BoolSetting;
import dev.vantix.settings.SliderSetting;
import dev.vantix.util.Game;


import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;

public final class PlayerModules {
    private PlayerModules() { }

    public static void register(ModuleManager m) {
        m.register(new AutoEat(), new AutoRespawn(), new ChestStealer(), new AntiAFK(), new Scaffold(),
            new Tower(), new Nuker(), new AutoTool(), new AutoXP());
    }

    public static final class AutoEat extends Module {
        private final SliderSetting threshold = slider("Jedz gdy głód ≤", 14, 1, 19, 1);
        private int previousSlot = -1;

        public AutoEat() { super("AutoEat", Category.PLAYER, "Je jedzenie z hotbaru, gdy głód spadnie do progu."); }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (!Game.ready(mc)) return;
            boolean hungry = p.getFoodData().getFoodLevel() <= threshold.getInt() && p.getFoodData().needsFood();
            if (!hungry) { stop(mc); return; }
            if (previousSlot == -1) {
                int slot = Game.Hotbar.find(p, s -> s.has(DataComponents.FOOD)
                    && !s.is(Items.ROTTEN_FLESH) && !s.is(Items.SPIDER_EYE) && !s.is(Items.POISONOUS_POTATO)
                    && !s.is(Items.PUFFERFISH) && !s.is(Items.CHORUS_FRUIT));
                if (slot < 0) return;
                previousSlot = Game.Hotbar.current(p);
                Game.Hotbar.select(p, slot);
            }
            mc.options.keyUse.setDown(true);
        }

        private void stop(Minecraft mc) {
            if (previousSlot == -1) return;
            mc.options.keyUse.setDown(false);
            if (mc.player != null) Game.Hotbar.select(mc.player, previousSlot);
            previousSlot = -1;
        }

        @Override
        protected void onDisable(Minecraft mc) { stop(mc); }
    }

    public static final class AutoRespawn extends Module {
        public AutoRespawn() { super("AutoRespawn", Category.PLAYER, "Automatycznie odradza się po śmierci."); }

        @Override
        public void onTick(Minecraft mc) {
            if (mc.screen instanceof DeathScreen && mc.player != null) mc.player.respawn();
        }
    }

    public static final class ChestStealer extends Module {
        private final SliderSetting delay = slider("Opóźnienie (ticki)", 2, 0, 10, 1);
        private int cooldown;

        public ChestStealer() { super("ChestStealer", Category.PLAYER, "Po otwarciu skrzyni szybko przenosi z niej wszystko do ekwipunku."); }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (!Game.ready(mc) || !(p.containerMenu instanceof ChestMenu menu)) return;
            if (cooldown > 0) { cooldown--; return; }
            int chestSlots = menu.getRowCount() * 9;
            for (int i = 0; i < chestSlots; i++) {
                if (menu.getSlot(i).hasItem()) {
                    mc.gameMode.handleInventoryMouseClick(menu.containerId, i, 0, ClickType.QUICK_MOVE, p);
                    cooldown = delay.getInt();
                    return;
                }
            }
        }
    }

    public static final class AntiAFK extends Module {
        private final SliderSetting interval = slider("Co ile sekund", 20, 5, 120, 5);
        private int ticks;

        public AntiAFK() { super("AntiAFK", Category.PLAYER, "Co jakiś czas lekko obraca kamerę i macha ręką, żeby nie wyrzuciło za AFK."); }

        @Override
        public void onTick(Minecraft mc) {
            if (++ticks < interval.getInt() * 20) return;
            ticks = 0;
            LocalPlayer p = mc.player;
            p.setYRot(p.getYRot() + ThreadLocalRandom.current().nextFloat(-25f, 25f));
            p.swing(InteractionHand.MAIN_HAND);
        }
    }

    public static final class Scaffold extends Module {
        public Scaffold() { super("Scaffold", Category.WORLD, "Stawia blok pod Tobą podczas chodzenia (blok z hotbaru)."); }

        @Override
        public void onTick(Minecraft mc) {
            if (!Game.ready(mc) || mc.screen != null) return;
            LocalPlayer p = mc.player;
            if (!Game.Move.moving(mc.options) && !mc.options.keyJump.isDown()) return;
            BlockPos below = p.blockPosition().below();
            if (!mc.level.getBlockState(below).canBeReplaced()) return;
            Game.Placer.place(mc, below, s -> s.getItem() instanceof BlockItem);
        }
    }

    public static final class Tower extends Module {
        private final SliderSetting lift = slider("Siła wznoszenia", 0.42, 0.2, 0.6, 0.02);

        public Tower() { super("Tower", Category.WORLD, "Trzymając spację, budujesz słup pod sobą."); }

        @Override
        public void onTick(Minecraft mc) {
            if (!Game.ready(mc) || mc.screen != null || !mc.options.keyJump.isDown()) return;
            LocalPlayer p = mc.player;
            BlockPos below = p.blockPosition().below();
            if (mc.level.getBlockState(below).canBeReplaced()) {
                Game.Placer.place(mc, below, s -> s.getItem() instanceof BlockItem);
            } else if (p.onGround()) {
                Vec3 d = p.getDeltaMovement();
                p.setDeltaMovement(d.x, lift.get(), d.z);
            }
        }
    }

    public static final class Nuker extends Module {
        private final SliderSetting radius = slider("Promień", 3, 1, 5, 1);
        private BlockPos current;

        public Nuker() { super("Nuker", Category.WORLD, "Kopie najbliższe bloki wokół Ciebie (tryb przetrwania, bez bedrocka)."); }

        @Override
        public void onTick(Minecraft mc) {
            if (!Game.ready(mc) || mc.screen != null) return;
            LocalPlayer p = mc.player;
            int r = radius.getInt();
            BlockPos origin = p.blockPosition();
            BlockPos best = null;
            double bestDist = Double.MAX_VALUE;
            for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) for (int dz = -r; dz <= r; dz++) {
                BlockPos bp = origin.offset(dx, dy, dz);
                BlockState st = mc.level.getBlockState(bp);
                if (st.isAir() || !st.getFluidState().isEmpty()) continue;
                if (st.getDestroySpeed(mc.level, bp) < 0.0f) continue;
                double d = Vec3.atCenterOf(bp).distanceToSqr(p.getEyePosition());
                if (d > (double) r * r + 4.0) continue;
                if (d < bestDist) { bestDist = d; best = bp; }
            }
            if (best == null) { current = null; return; }
            if (!best.equals(current)) {
                mc.gameMode.startDestroyBlock(best, Direction.UP);
                current = best;
            } else {
                mc.gameMode.continueDestroyBlock(best, Direction.UP);
            }
            p.swing(InteractionHand.MAIN_HAND);
        }

        @Override
        protected void onDisable(Minecraft mc) { current = null; }
    }

    public static final class AutoTool extends Module {
        public AutoTool() { super("AutoTool", Category.PLAYER, "Przełącza na najszybsze narzędzie do bloku, który kopiesz."); }

        @Override
        public void onTick(Minecraft mc) {
            if (!Game.ready(mc) || !mc.options.keyAttack.isDown()) return;
            if (!(mc.hitResult instanceof BlockHitResult hit)) return;
            LocalPlayer p = mc.player;
            BlockState st = mc.level.getBlockState(hit.getBlockPos());
            if (st.isAir()) return;
            int bestSlot = Game.Hotbar.current(p);
            float bestSpeed = p.getInventory().getItem(bestSlot).getDestroySpeed(st);
            for (int i = 0; i < 9; i++) {
                float sp = p.getInventory().getItem(i).getDestroySpeed(st);
                if (sp > bestSpeed) { bestSpeed = sp; bestSlot = i; }
            }
            if (bestSlot != Game.Hotbar.current(p)) Game.Hotbar.select(p, bestSlot);
        }
    }

    public static final class AutoXP extends Module {
        private int previousSlot = -1;
        private int ticks;

        public AutoXP() { super("AutoXP", Category.PLAYER, "Rzuca butelki doświadczenia w dół, dopóki zbroja jest uszkodzona (naprawa)."); }

        private static boolean damaged(LocalPlayer p) {
            for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack st = p.getItemBySlot(s);
                if (!st.isEmpty() && st.isDamaged()) return true;
            }
            return false;
        }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (!Game.ready(mc) || mc.screen != null) return;
            int slot = Game.Hotbar.find(p, Items.EXPERIENCE_BOTTLE);
            if (slot < 0 || !damaged(p)) { restore(p); return; }
            if (previousSlot == -1) previousSlot = Game.Hotbar.current(p);
            Game.Hotbar.select(p, slot);
            p.setXRot(90.0f);
            if (++ticks >= 2) {
                ticks = 0;
                mc.gameMode.useItem(p, InteractionHand.MAIN_HAND);
            }
        }

        private void restore(LocalPlayer p) {
            if (previousSlot != -1 && p != null) Game.Hotbar.select(p, previousSlot);
            previousSlot = -1;
        }

        @Override
        protected void onDisable(Minecraft mc) { restore(mc.player); }
    }
}
