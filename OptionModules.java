package dev.vantix.modules;

import dev.vantix.module.Category;
import dev.vantix.module.Module;
import dev.vantix.module.ModuleManager;
import dev.vantix.settings.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.sounds.SoundSource;

/**
 * Moduly zmieniajace opcje gry (po stronie klienta) z automatycznym przywroceniem poprzedniej wartosci.
 * Plik jest ladowany refleksyjnie - w razie bledu kompilacji mozna go usunac bez wplywu na reszte klienta.
 */
public final class OptionModules {
    private OptionModules() { }

    public static void register(ModuleManager m) {
        m.register(new NoHurtCam(), new NoFovEffects(), new NoScreenEffects(), new FarView(), new LowParticles(),
            new FpsLimiter(), new VSyncOff(), new ChatTweaks(), new Brightness(), new NoMenuBlur(),
            new MuteMusic(), new MuteWeather());
    }

    public static final class NoHurtCam extends Module {
        private double prev = 1.0;
        public NoHurtCam() { super("NoHurtCam", Category.RENDER, "Wyłącza kołysanie kamery po otrzymaniu obrażeń."); }
        @Override protected void onEnable(Minecraft mc) { prev = mc.options.damageTiltStrength().get(); }
        @Override public void onTick(Minecraft mc) { mc.options.damageTiltStrength().set(0.0); }
        @Override protected void onDisable(Minecraft mc) { mc.options.damageTiltStrength().set(prev); }
    }

    public static final class NoFovEffects extends Module {
        private double prev = 1.0;
        public NoFovEffects() { super("NoFovEffects", Category.RENDER, "Wyłącza zmiany FOV od sprintu, mikstur i łuku."); }
        @Override protected void onEnable(Minecraft mc) { prev = mc.options.fovEffectScale().get(); }
        @Override public void onTick(Minecraft mc) { mc.options.fovEffectScale().set(0.0); }
        @Override protected void onDisable(Minecraft mc) { mc.options.fovEffectScale().set(prev); }
    }

    public static final class NoScreenEffects extends Module {
        private double prev = 1.0;
        public NoScreenEffects() { super("NoScreenEffects", Category.RENDER, "Wyłącza efekty na ekranie (mdłości, portal)."); }
        @Override protected void onEnable(Minecraft mc) { prev = mc.options.screenEffectScale().get(); }
        @Override public void onTick(Minecraft mc) { mc.options.screenEffectScale().set(0.0); }
        @Override protected void onDisable(Minecraft mc) { mc.options.screenEffectScale().set(prev); }
    }

    public static final class FarView extends Module {
        private final SliderSetting chunks = slider("Chunki", 16, 2, 32, 1);
        private int prev = 12;
        public FarView() { super("FarView", Category.RENDER, "Ustawia własną odległość renderowania."); }
        @Override protected void onEnable(Minecraft mc) { prev = mc.options.renderDistance().get(); }
        @Override public void onTick(Minecraft mc) { if (mc.options.renderDistance().get() != chunks.getInt()) mc.options.renderDistance().set(chunks.getInt()); }
        @Override protected void onDisable(Minecraft mc) { mc.options.renderDistance().set(prev); }
    }

    public static final class LowParticles extends Module {
        private ParticleStatus prev = ParticleStatus.ALL;
        public LowParticles() { super("LowParticles", Category.RENDER, "Ogranicza cząsteczki do minimum (więcej FPS)."); }
        @Override protected void onEnable(Minecraft mc) { prev = mc.options.particles().get(); }
        @Override public void onTick(Minecraft mc) { if (mc.options.particles().get() != ParticleStatus.MINIMAL) mc.options.particles().set(ParticleStatus.MINIMAL); }
        @Override protected void onDisable(Minecraft mc) { mc.options.particles().set(prev); }
    }

    public static final class FpsLimiter extends Module {
        private final SliderSetting fps = slider("Limit FPS", 120, 10, 260, 10);
        private int prev = 120;
        public FpsLimiter() { super("FpsLimiter", Category.RENDER, "Ustawia własny limit klatek na sekundę."); }
        @Override protected void onEnable(Minecraft mc) { prev = mc.options.framerateLimit().get(); }
        @Override public void onTick(Minecraft mc) { if (mc.options.framerateLimit().get() != fps.getInt()) mc.options.framerateLimit().set(fps.getInt()); }
        @Override protected void onDisable(Minecraft mc) { mc.options.framerateLimit().set(prev); }
    }

    public static final class VSyncOff extends Module {
        private boolean prev = true;
        public VSyncOff() { super("VSyncOff", Category.RENDER, "Wyłącza synchronizację pionową."); }
        @Override protected void onEnable(Minecraft mc) { prev = mc.options.enableVsync().get(); mc.options.enableVsync().set(false); }
        @Override protected void onDisable(Minecraft mc) { mc.options.enableVsync().set(prev); }
    }

    public static final class ChatTweaks extends Module {
        private final SliderSetting opacity = slider("Przezroczystość czatu", 0.6, 0.0, 1.0, 0.05);
        private final SliderSetting background = slider("Tło tekstu", 0.2, 0.0, 1.0, 0.05);
        private double prevO = 1.0, prevB = 0.5;
        public ChatTweaks() { super("ChatTweaks", Category.RENDER, "Własna przezroczystość czatu i tła tekstu."); }
        @Override protected void onEnable(Minecraft mc) { prevO = mc.options.chatOpacity().get(); prevB = mc.options.textBackgroundOpacity().get(); }
        @Override public void onTick(Minecraft mc) { mc.options.chatOpacity().set(opacity.get()); mc.options.textBackgroundOpacity().set(background.get()); }
        @Override protected void onDisable(Minecraft mc) { mc.options.chatOpacity().set(prevO); mc.options.textBackgroundOpacity().set(prevB); }
    }

    public static final class Brightness extends Module {
        private final SliderSetting level = slider("Jasność", 1.0, 0.0, 1.0, 0.05);
        private double prev = 0.5;
        public Brightness() { super("Brightness", Category.RENDER, "Ustawia suwak jasności (gamma) w grze."); }
        @Override protected void onEnable(Minecraft mc) { prev = mc.options.gamma().get(); }
        @Override public void onTick(Minecraft mc) { mc.options.gamma().set(level.get()); }
        @Override protected void onDisable(Minecraft mc) { mc.options.gamma().set(prev); }
    }

    public static final class NoMenuBlur extends Module {
        private int prev = 5;
        public NoMenuBlur() { super("NoMenuBlur", Category.RENDER, "Wyłącza rozmycie tła w menu."); }
        @Override protected void onEnable(Minecraft mc) { prev = mc.options.menuBackgroundBlurriness().get(); mc.options.menuBackgroundBlurriness().set(0); }
        @Override protected void onDisable(Minecraft mc) { mc.options.menuBackgroundBlurriness().set(prev); }
    }

    public static final class MuteMusic extends Module {
        private double prev = 1.0;
        public MuteMusic() { super("MuteMusic", Category.MISC, "Wycisza muzykę w grze."); }
        @Override protected void onEnable(Minecraft mc) { prev = mc.options.getSoundSourceOptionInstance(SoundSource.MUSIC).get(); }
        @Override public void onTick(Minecraft mc) { mc.options.getSoundSourceOptionInstance(SoundSource.MUSIC).set(0.0); }
        @Override protected void onDisable(Minecraft mc) { mc.options.getSoundSourceOptionInstance(SoundSource.MUSIC).set(prev); }
    }

    public static final class MuteWeather extends Module {
        private double prev = 1.0;
        public MuteWeather() { super("MuteWeather", Category.MISC, "Wycisza dźwięki pogody (deszcz, burza)."); }
        @Override protected void onEnable(Minecraft mc) { prev = mc.options.getSoundSourceOptionInstance(SoundSource.WEATHER).get(); }
        @Override public void onTick(Minecraft mc) { mc.options.getSoundSourceOptionInstance(SoundSource.WEATHER).set(0.0); }
        @Override protected void onDisable(Minecraft mc) { mc.options.getSoundSourceOptionInstance(SoundSource.WEATHER).set(prev); }
    }
}
