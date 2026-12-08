package dev.vantix.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.vantix.core.Vantix;
import dev.vantix.gui.GuiSettings;
import dev.vantix.module.Module;
import dev.vantix.module.ModuleManager;
import dev.vantix.settings.Setting;
import dev.vantix.util.Keys;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Zapis i odczyt konfiguracji (JSON): biezaca, profile, eksport/import przez schowek, reset. */
public final class ConfigManager {
    private ConfigManager() { }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path root() { return FabricLoader.getInstance().getConfigDir().resolve("vantix"); }

    private static Path profiles() { return root().resolve("profiles"); }

    private static Path current() { return root().resolve("current.json"); }

    private static String clean(String name) { return name.replaceAll("[^A-Za-z0-9_\\-]", "").toLowerCase(java.util.Locale.ROOT); }

    // ---------- serializacja ----------

    public static JsonObject snapshot() {
        ModuleManager mm = Vantix.modules();
        JsonObject root = new JsonObject();
        root.addProperty("client", Vantix.NAME);
        root.addProperty("version", Vantix.VERSION);

        JsonObject gui = new JsonObject();
        for (Setting s : GuiSettings.all()) gui.add(s.name, s.save());
        root.add("gui", gui);

        JsonObject mods = new JsonObject();
        for (Module m : mm.all()) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.enabled() && !m.action);
            o.add("bind", m.bind.save());
            JsonObject st = new JsonObject();
            for (Setting s : m.settings()) st.add(s.name, s.save());
            o.add("settings", st);
            mods.add(m.name(), o);
        }
        root.add("modules", mods);

        JsonArray fav = new JsonArray();
        for (String f : mm.favorites()) fav.add(f);
        root.add("favorites", fav);
        JsonArray rec = new JsonArray();
        for (String r : mm.recent()) rec.add(r);
        root.add("recent", rec);
        return root;
    }

    public static void apply(JsonObject root) {
        ModuleManager mm = Vantix.modules();
        if (root.has("gui") && root.get("gui").isJsonObject()) {
            JsonObject gui = root.getAsJsonObject("gui");
            for (Setting s : GuiSettings.all()) if (gui.has(s.name)) s.load(gui.get(s.name));
            GuiSettings.applied = (float) GuiSettings.SCALE.get();
        }
        if (root.has("modules") && root.get("modules").isJsonObject()) {
            JsonObject mods = root.getAsJsonObject("modules");
            for (Module m : mm.all()) {
                if (!mods.has(m.name()) || !mods.get(m.name()).isJsonObject()) continue;
                JsonObject o = mods.getAsJsonObject(m.name());
                if (o.has("bind")) m.bind.load(o.get("bind"));
                if (o.has("settings") && o.get("settings").isJsonObject()) {
                    JsonObject st = o.getAsJsonObject("settings");
                    for (Setting s : m.settings()) if (st.has(s.name)) s.load(st.get(s.name));
                }
                if (o.has("enabled") && !m.action) m.setEnabled(o.get("enabled").getAsBoolean());
            }
        }
        mm.favorites().clear();
        mm.recent().clear();
        if (root.has("favorites")) for (JsonElement e : root.getAsJsonArray("favorites")) mm.favorites().add(e.getAsString());
        if (root.has("recent")) for (JsonElement e : root.getAsJsonArray("recent")) mm.recent().add(e.getAsString());
    }

    // ---------- pliki ----------

    private static void write(Path p, JsonObject o) throws IOException {
        Files.createDirectories(p.getParent());
        Files.writeString(p, GSON.toJson(o), StandardCharsets.UTF_8);
    }

    private static JsonObject read(Path p) throws IOException {
        return JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    public static void saveCurrent() {
        try { write(current(), snapshot()); } catch (IOException | RuntimeException e) { Vantix.LOGGER.warn("Nie udalo sie zapisac konfiguracji", e); }
    }

    public static void loadCurrent() {
        try { if (Files.exists(current())) apply(read(current())); } catch (IOException | RuntimeException e) { Vantix.LOGGER.warn("Nie udalo sie wczytac konfiguracji", e); }
    }

    public static String saveProfile(String name) {
        String n = clean(name);
        if (n.isEmpty()) return "Podaj nazwę profilu (litery, cyfry, - _).";
        try { write(profiles().resolve(n + ".json"), snapshot()); return "Zapisano profil: " + n; }
        catch (IOException | RuntimeException e) { return "Błąd zapisu: " + e.getMessage(); }
    }

    public static String loadProfile(String name) {
        try { apply(read(profiles().resolve(clean(name) + ".json"))); saveCurrent(); return "Wczytano profil: " + name; }
        catch (IOException | RuntimeException e) { return "Błąd wczytywania: " + e.getMessage(); }
    }

    public static String deleteProfile(String name) {
        try { Files.deleteIfExists(profiles().resolve(clean(name) + ".json")); return "Usunięto profil: " + name; }
        catch (IOException e) { return "Błąd usuwania: " + e.getMessage(); }
    }

    public static List<String> listProfiles() {
        List<String> out = new ArrayList<>();
        try (Stream<Path> s = Files.exists(profiles()) ? Files.list(profiles()) : Stream.empty()) {
            s.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".json"))
                .map(n -> n.substring(0, n.length() - 5)).sorted().forEach(out::add);
        } catch (IOException e) { Vantix.LOGGER.warn("Nie udalo sie wylistowac profili", e); }
        return out;
    }

    // ---------- eksport / import / reset ----------

    public static String exportToClipboard() {
        long w = Keys.window();
        if (w == 0L) return "Brak okna.";
        GLFW.glfwSetClipboardString(w, GSON.toJson(snapshot()));
        return "Skopiowano konfigurację do schowka.";
    }

    public static String importFromClipboard() {
        long w = Keys.window();
        if (w == 0L) return "Brak okna.";
        String text = GLFW.glfwGetClipboardString(w);
        if (text == null || text.isBlank()) return "Schowek jest pusty.";
        try { apply(JsonParser.parseString(text).getAsJsonObject()); saveCurrent(); return "Zaimportowano konfigurację ze schowka."; }
        catch (RuntimeException e) { return "To nie jest poprawna konfiguracja."; }
    }

    public static String resetAll() {
        Vantix.modules().resetAll();
        GuiSettings.resetAll();
        saveCurrent();
        return "Zresetowano wszystkie ustawienia.";
    }
}
