package dev.vantix.core;

import com.mojang.brigadier.arguments.StringArgumentType;
import dev.vantix.config.ConfigManager;
import dev.vantix.event.Events;
import dev.vantix.gui.GuiSettings;
import dev.vantix.gui.VantixScreen;
import dev.vantix.hud.HudRenderer;
import dev.vantix.module.ModuleManager;
import dev.vantix.module.Registry;
import dev.vantix.util.Keys;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Vantix implements ClientModInitializer {
    public static final String NAME = "Vantix";
    public static final String VERSION = "1.0.0";
    public static final Logger LOGGER = LoggerFactory.getLogger(NAME);

    private static final ModuleManager MODULES = new ModuleManager();

    private static volatile boolean openGui;
    private static boolean prevOpenKey;

    public static ModuleManager modules() { return MODULES; }

    @Override
    public void onInitializeClient() {
        Registry.registerAll(MODULES);
        ConfigManager.loadCurrent();
        GuiSettings.applied = (float) GuiSettings.SCALE.get();
        LOGGER.info("{} {}: zaladowano {} modulow", NAME, VERSION, MODULES.all().size());

        Events.onTick(MODULES::tick);
        Events.onStop(ConfigManager::saveCurrent);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            handleOpen(mc);
            Events.fireTick(mc);
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> Events.fireStop());
        HudRenderCallback.EVENT.register((graphics, tickCounter) -> HudRenderer.render(graphics));

        registerCommands();
    }

    /** Klawisz menu (domyslnie O, zmiana w SETTINGS) lub komenda /vx otwiera menu. */
    private static void handleOpen(Minecraft mc) {
        boolean down = Keys.down(GuiSettings.OPEN_KEY.key);
        boolean pressed = down && !prevOpenKey;
        prevOpenKey = down;
        if ((pressed && mc.screen == null && mc.player != null) || openGui) {
            openGui = false;
            mc.setScreen(new VantixScreen());
        }
    }

    private static void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("vx")
                .executes(ctx -> { openGui = true; return 1; })
                .then(ClientCommandManager.literal("list").executes(ctx -> {
                    StringBuilder sb = new StringBuilder("Aktywne: ");
                    MODULES.all().forEach(m -> { if (m.enabled()) sb.append(m.name()).append(' '); });
                    ctx.getSource().sendFeedback(Component.literal(sb.toString()));
                    return 1;
                }))
                .then(ClientCommandManager.literal("toggle")
                    .then(ClientCommandManager.argument("modul", StringArgumentType.word())
                        .suggests((c, b) -> { MODULES.all().forEach(m -> b.suggest(m.name())); return b.buildFuture(); })
                        .executes(ctx -> {
                            String n = StringArgumentType.getString(ctx, "modul");
                            var found = MODULES.find(n);
                            if (found.isEmpty()) { ctx.getSource().sendFeedback(Component.literal("Nie ma modułu: " + n)); return 0; }
                            MODULES.toggle(found.get());
                            return 1;
                        })))
                .then(ClientCommandManager.literal("save")
                    .then(ClientCommandManager.argument("profil", StringArgumentType.word()).executes(ctx -> {
                        ctx.getSource().sendFeedback(Component.literal(ConfigManager.saveProfile(StringArgumentType.getString(ctx, "profil"))));
                        return 1;
                    })))
                .then(ClientCommandManager.literal("load")
                    .then(ClientCommandManager.argument("profil", StringArgumentType.word()).executes(ctx -> {
                        ctx.getSource().sendFeedback(Component.literal(ConfigManager.loadProfile(StringArgumentType.getString(ctx, "profil"))));
                        return 1;
                    })))));
    }
}
