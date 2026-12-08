package dev.vantix.modules;

import dev.vantix.module.Category;
import dev.vantix.module.Module;
import dev.vantix.module.ModuleManager;
import dev.vantix.settings.BoolSetting;
import dev.vantix.settings.ModeSetting;
import dev.vantix.settings.SliderSetting;
import dev.vantix.util.Game;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

public final class CombatExtraModules {
    private CombatExtraModules() { }

    public static void register(ModuleManager m) {
        m.register(new AutoGapple(), new Offhand(), new AutoWeapon());
    }

    /** Je zlote jablko z hotbaru, gdy zdrowie spadnie ponizej progu. */
    public static final class AutoGapple extends Module {
        private final SliderSetting health = slider("Jedz poniżej (HP)", 10, 2, 19, 1);
        private final ModeSetting type = mode("Rodzaj", "Golden Apple", "Golden Apple", "Enchanted");
        private int previousSlot = -1;

        public AutoGapple() { super("AutoGapple", Category.COMBAT, "Zjada złote jabłko z hotbaru, gdy zdrowie jest niskie."); }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (!Game.ready(mc)) return;
            Item item = type.is("Enchanted") ? Items.ENCHANTED_GOLDEN_APPLE : Items.GOLDEN_APPLE;
            boolean need = p.getHealth() <= health.get();
            if (!need) { stop(mc); return; }
            if (previousSlot == -1) {
                int slot = Game.Hotbar.find(p, item);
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

        @Override protected void onDisable(Minecraft mc) { stop(mc); }

        @Override public String info() { return type.get(); }
    }

    /** Trzyma wybrany przedmiot w drugiej rece. */
    public static final class Offhand extends Module {
        private final ModeSetting item = mode("Przedmiot", "Totem", "Totem", "Shield", "Golden Apple", "Crystal");
        private final SliderSetting delay = slider("Opóźnienie (ticki)", 3, 0, 20, 1);
        private int cooldown;

        public Offhand() { super("Offhand", Category.COMBAT, "Utrzymuje wybrany przedmiot w drugiej ręce."); }

        private Item wanted() {
            return switch (item.get()) {
                case "Shield" -> Items.SHIELD;
                case "Golden Apple" -> Items.GOLDEN_APPLE;
                case "Crystal" -> Items.END_CRYSTAL;
                default -> Items.TOTEM_OF_UNDYING;
            };
        }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (!Game.ready(mc)) return;
            if (cooldown > 0) { cooldown--; return; }
            Item w = wanted();
            if (p.getOffhandItem().is(w)) return;
            var menu = p.inventoryMenu;
            for (int slot = 9; slot <= 44; slot++) {
                if (menu.getSlot(slot).getItem().is(w)) {
                    mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 40, ClickType.SWAP, p);
                    cooldown = delay.getInt();
                    return;
                }
            }
        }

        @Override public String info() { return item.get(); }
    }

    /** Przy ataku wybiera najlepsza bron z hotbaru (miecz, potem topor). */
    public static final class AutoWeapon extends Module {
        private final BoolSetting axes = bool("Używaj toporów", true);

        public AutoWeapon() { super("AutoWeapon", Category.COMBAT, "Przy ataku na cel wybiera miecz lub topór z hotbaru."); }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (!Game.ready(mc) || mc.screen != null || !mc.options.keyAttack.isDown()) return;
            if (!(mc.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof Player)) return;
            int slot = Game.Hotbar.find(p, (ItemStack s) -> s.is(ItemTags.SWORDS));
            if (slot < 0 && axes.get()) slot = Game.Hotbar.find(p, (ItemStack s) -> s.is(ItemTags.AXES));
            if (slot >= 0 && slot != Game.Hotbar.current(p)) Game.Hotbar.select(p, slot);
        }
    }
}
