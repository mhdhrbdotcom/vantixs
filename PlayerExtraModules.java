package dev.vantix.modules;

import dev.vantix.module.Category;
import dev.vantix.module.Module;
import dev.vantix.module.ModuleManager;
import dev.vantix.settings.MultiSetting;
import dev.vantix.settings.SliderSetting;
import dev.vantix.util.Game;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;

public final class PlayerExtraModules {
    private PlayerExtraModules() { }

    public static void register(ModuleManager m) {
        m.register(new TrashDropper(), new Refill(), new AutoMine(), new AutoUse());
    }

    /** Wyrzuca wybrane, niepotrzebne przedmioty z ekwipunku. */
    public static final class TrashDropper extends Module {
        private static final String[] NAMES = {"Rotten Flesh", "Spider Eye", "Bone", "Poisonous Potato", "Cobblestone", "Dirt", "Gravel"};
        private final MultiSetting junk = multi("Wyrzucaj", NAMES, "Rotten Flesh", "Spider Eye", "Poisonous Potato");
        private final SliderSetting delay = slider("Opóźnienie (ticki)", 4, 1, 20, 1);
        private int cooldown;

        public TrashDropper() { super("TrashDropper", Category.PLAYER, "Wyrzuca zaznaczone śmieci z plecaka (ekran musi być zamknięty)."); }

        private Item item(String n) {
            return switch (n) {
                case "Rotten Flesh" -> Items.ROTTEN_FLESH;
                case "Spider Eye" -> Items.SPIDER_EYE;
                case "Bone" -> Items.BONE;
                case "Poisonous Potato" -> Items.POISONOUS_POTATO;
                case "Cobblestone" -> Items.COBBLESTONE;
                case "Dirt" -> Items.DIRT;
                default -> Items.GRAVEL;
            };
        }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (!Game.ready(mc) || mc.screen != null) return;
            if (cooldown > 0) { cooldown--; return; }
            var menu = p.inventoryMenu;
            for (int slot = 9; slot <= 44; slot++) {
                ItemStack s = menu.getSlot(slot).getItem();
                if (s.isEmpty()) continue;
                for (String n : NAMES) {
                    if (junk.has(n) && s.is(item(n))) {
                        mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 1, ClickType.THROW, p);
                        cooldown = delay.getInt();
                        return;
                    }
                }
            }
        }

        @Override public String info() { return String.valueOf(junk.count()); }
    }

    /** Dokłada przedmioty do hotbaru z plecaka, gdy zostaje ich mało. */
    public static final class Refill extends Module {
        private final SliderSetting threshold = slider("Uzupełnij gdy ≤", 2, 1, 16, 1);
        private final SliderSetting delay = slider("Opóźnienie (ticki)", 4, 1, 20, 1);
        private int cooldown;

        public Refill() { super("Refill", Category.PLAYER, "Uzupełnia stos w hotbarze identycznym przedmiotem z plecaka."); }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (!Game.ready(mc) || mc.screen != null) return;
            if (cooldown > 0) { cooldown--; return; }
            var menu = p.inventoryMenu;
            for (int i = 0; i < 9; i++) {
                ItemStack hot = p.getInventory().getItem(i);
                if (hot.isEmpty() || hot.getMaxStackSize() <= 1 || hot.getCount() > threshold.getInt()) continue;
                for (int slot = 9; slot <= 35; slot++) {
                    ItemStack src = menu.getSlot(slot).getItem();
                    if (!src.isEmpty() && ItemStack.isSameItemSameComponents(hot, src)) {
                        mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, i, ClickType.SWAP, p);
                        cooldown = delay.getInt();
                        return;
                    }
                }
            }
        }
    }

    /** Trzyma atak, gdy patrzysz na blok - kopanie bez klikania. */
    public static final class AutoMine extends Module {
        private boolean held;

        public AutoMine() { super("AutoMine", Category.PLAYER, "Automatycznie kopie blok, na który patrzysz."); }

        @Override
        public void onTick(Minecraft mc) {
            boolean block = mc.screen == null && mc.hitResult instanceof BlockHitResult b
                && !mc.level.getBlockState(b.getBlockPos()).isAir();
            if (block) { mc.options.keyAttack.setDown(true); held = true; }
            else if (held) { mc.options.keyAttack.setDown(false); held = false; }
        }

        @Override protected void onDisable(Minecraft mc) { if (held) mc.options.keyAttack.setDown(false); held = false; }
    }

    /** Trzyma prawy przycisk myszy (np. do łuku, jedzenia, łowienia). */
    public static final class AutoUse extends Module {
        public AutoUse() { super("AutoUse", Category.PLAYER, "Trzyma przycisk użycia przedmiotu (prawy przycisk myszy)."); }

        @Override public void onTick(Minecraft mc) { if (mc.screen == null) mc.options.keyUse.setDown(true); }

        @Override protected void onDisable(Minecraft mc) { mc.options.keyUse.setDown(false); }
    }
}
