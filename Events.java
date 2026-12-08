package dev.vantix.event;

import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Prosta szyna zdarzen klienta; Fabric dostarcza zdarzenia, reszta kodu tylko sie podpina. */
public final class Events {
    private Events() { }

    private static final List<Consumer<Minecraft>> TICK = new ArrayList<>();
    private static final List<Runnable> STOP = new ArrayList<>();

    public static void onTick(Consumer<Minecraft> c) { TICK.add(c); }
    public static void onStop(Runnable r) { STOP.add(r); }

    public static void fireTick(Minecraft mc) {
        for (Consumer<Minecraft> c : TICK) {
            try { c.accept(mc); } catch (RuntimeException e) { dev.vantix.core.Vantix.LOGGER.error("Blad w zdarzeniu tick", e); }
        }
    }

    public static void fireStop() {
        for (Runnable r : STOP) {
            try { r.run(); } catch (RuntimeException e) { dev.vantix.core.Vantix.LOGGER.error("Blad w zdarzeniu stop", e); }
        }
    }
}
