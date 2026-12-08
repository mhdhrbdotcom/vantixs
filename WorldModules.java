package dev.vantix.modules;

import dev.vantix.module.Category;
import dev.vantix.module.Module;
import dev.vantix.module.ModuleManager;
import dev.vantix.settings.BoolSetting;
import dev.vantix.settings.MultiSetting;
import dev.vantix.settings.SliderSetting;
import dev.vantix.util.Game;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.HashSet;
import java.util.Set;

/** Scaffold, Tower i Nuker znajduja sie w PlayerModules (kategoria World); tu sa pozostale moduly swiata. */
public final class WorldModules {
    private WorldModules() { }

    public static void register(ModuleManager m) {
        m.register(new AutoPlace(), new BlockFinder(), new SpawnerFinder(), new LavaAlert());
    }

    public static final class AutoPlace extends Module {
        private final SliderSetting delay = slider("Opóźnienie (ticki)", 2, 1, 10, 1);
        private int ticks;

        public AutoPlace() { super("AutoPlace", Category.WORLD, "Trzymając prawy przycisk, stawia blok na blok, na który patrzysz, szybciej niż w grze."); }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (!Game.ready(mc) || mc.screen != null || !mc.options.keyUse.isDown()) return;
            if (++ticks < delay.getInt()) return;
            ticks = 0;
            if (mc.hitResult instanceof BlockHitResult hit && !mc.level.getBlockState(hit.getBlockPos()).isAir()) {
                var r = mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, hit);
                if (r.consumesAction()) p.swing(InteractionHand.MAIN_HAND);
            }
        }
    }

    /** Skanuje okolice i wypisuje na czacie wybrane bloki (rudy, spawner, skrzynie...). */
    public static final class BlockFinder extends Module {
        private static final String[] OPTIONS = {"Diamond Ore", "Ancient Debris", "Spawner", "Chest", "Ender Chest", "Nether Portal", "Obsidian"};
        private final MultiSetting what = multi("Szukaj", OPTIONS, "Diamond Ore", "Ancient Debris", "Spawner");
        private final SliderSetting radius = slider("Promień", 12, 4, 24, 1);
        private final SliderSetting interval = slider("Odstęp (sekundy)", 3, 1, 20, 1);
        private final SliderSetting maxLines = slider("Maks. wpisów na skan", 5, 1, 15, 1);
        private final Set<Long> seen = new HashSet<>();
        private int ticks;

        public BlockFinder() { super("BlockFinder", Category.WORLD, "Wypisuje na czacie współrzędne wybranych bloków w pobliżu."); }

        private boolean matches(BlockState s) {
            if (what.has("Diamond Ore") && (s.is(Blocks.DIAMOND_ORE) || s.is(Blocks.DEEPSLATE_DIAMOND_ORE))) return true;
            if (what.has("Ancient Debris") && s.is(Blocks.ANCIENT_DEBRIS)) return true;
            if (what.has("Spawner") && s.is(Blocks.SPAWNER)) return true;
            if (what.has("Chest") && s.is(Blocks.CHEST)) return true;
            if (what.has("Ender Chest") && s.is(Blocks.ENDER_CHEST)) return true;
            if (what.has("Nether Portal") && s.is(Blocks.NETHER_PORTAL)) return true;
            return what.has("Obsidian") && s.is(Blocks.OBSIDIAN);
        }

        @Override
        public void onTick(Minecraft mc) {
            if (++ticks < interval.getInt() * 20) return;
            ticks = 0;
            LocalPlayer p = mc.player;
            int r = radius.getInt(), lines = 0;
            BlockPos o = p.blockPosition();
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int dx = -r; dx <= r && lines < maxLines.getInt(); dx++) {
                for (int dy = -r; dy <= r && lines < maxLines.getInt(); dy++) {
                    for (int dz = -r; dz <= r && lines < maxLines.getInt(); dz++) {
                        pos.set(o.getX() + dx, o.getY() + dy, o.getZ() + dz);
                        BlockState s = mc.level.getBlockState(pos);
                        if (s.isAir() || !matches(s)) continue;
                        if (!seen.add(pos.asLong())) continue;
                        Game.chat(mc, "§b[Vantix] §f" + s.getBlock().getName().getString() + " §7@ " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
                        lines++;
                    }
                }
            }
            if (seen.size() > 4000) seen.clear();
        }

        @Override protected void onDisable(Minecraft mc) { seen.clear(); }
    }

    public static final class SpawnerFinder extends Module {
        private final SliderSetting radius = slider("Promień", 16, 4, 32, 1);
        private final Set<Long> seen = new HashSet<>();
        private int ticks;

        public SpawnerFinder() { super("SpawnerFinder", Category.WORLD, "Powiadamia o spawnerach w promieniu (przydatne w kopalniach i lochach)."); }

        @Override
        public void onTick(Minecraft mc) {
            if (++ticks < 60) return;
            ticks = 0;
            int r = radius.getInt();
            BlockPos o = mc.player.blockPosition();
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) for (int dz = -r; dz <= r; dz++) {
                pos.set(o.getX() + dx, o.getY() + dy, o.getZ() + dz);
                if (mc.level.getBlockState(pos).is(Blocks.SPAWNER) && seen.add(pos.asLong())) {
                    Game.actionBar(mc, "§eSpawner: " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
                    Game.chat(mc, "§e[Vantix] Spawner @ " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
                }
            }
        }

        @Override protected void onDisable(Minecraft mc) { seen.clear(); }
    }

    public static final class LavaAlert extends Module {
        private final SliderSetting radius = slider("Promień", 3, 1, 6, 1);
        private int cooldown;

        public LavaAlert() { super("LavaAlert", Category.WORLD, "Ostrzega, gdy w pobliżu jest lawa."); }

        @Override
        public void onTick(Minecraft mc) {
            if (cooldown > 0) { cooldown--; return; }
            int r = radius.getInt();
            BlockPos o = mc.player.blockPosition();
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) for (int dz = -r; dz <= r; dz++) {
                pos.set(o.getX() + dx, o.getY() + dy, o.getZ() + dz);
                if (mc.level.getBlockState(pos).getFluidState().is(FluidTags.LAVA)) {
                    Game.actionBar(mc, "§c⚠ Lawa w pobliżu!");
                    cooldown = 40;
                    return;
                }
            }
        }
    }
}
