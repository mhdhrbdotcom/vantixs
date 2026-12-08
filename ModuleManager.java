package dev.vantix.module;

import dev.vantix.core.Vantix;
import dev.vantix.hud.Notifications;
import dev.vantix.util.Keys;
import net.minecraft.client.Minecraft;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class ModuleManager {
    private final List<Module> modules = new ArrayList<>();
    private final Set<String> favorites = new LinkedHashSet<>();
    private final Deque<String> recent = new ArrayDeque<>();
    private final Map<Module, Boolean> bindState = new HashMap<>();

    public void register(Module... list) { modules.addAll(List.of(list)); }

    public List<Module> all() { return List.copyOf(modules); }

    public Set<String> favorites() { return favorites; }

    public Deque<String> recent() { return recent; }

    public boolean isFavorite(Module m) { return favorites.contains(m.name()); }

    public void toggleFavorite(Module m) { if (!favorites.remove(m.name())) favorites.add(m.name()); }

    public List<Module> byCategory(Category c) {
        List<Module> out = new ArrayList<>();
        for (Module m : modules) if (m.category() == c) out.add(m);
        return out;
    }

    public Optional<Module> find(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        return modules.stream().filter(m -> m.name().toLowerCase(Locale.ROOT).equals(n)).findFirst();
    }

    public List<Module> search(String query, Category category, boolean onlyFavorites) {
        String q = query.toLowerCase(Locale.ROOT).trim();
        List<Module> out = new ArrayList<>();
        for (Module m : modules) {
            if (category != null && m.category() != category) continue;
            if (onlyFavorites && !isFavorite(m)) continue;
            if (!q.isEmpty() && !m.name().toLowerCase(Locale.ROOT).contains(q)
                && !m.description().toLowerCase(Locale.ROOT).contains(q)) continue;
            out.add(m);
        }
        return out;
    }

    public int enabledCount() {
        int n = 0;
        for (Module m : modules) if (m.enabled()) n++;
        return n;
    }

    /** Przelacza modul, zapamietuje go jako ostatnio uzywany i pokazuje powiadomienie. */
    public void toggle(Module m) {
        m.toggle();
        recent.remove(m.name());
        recent.addFirst(m.name());
        while (recent.size() > 8) recent.removeLast();
        if (m.action) { m.setEnabled(false); return; }
        Notifications.module(m);
    }

    public void tick(Minecraft mc) {
        pollBinds(mc);
        if (mc.player == null || mc.level == null) return;
        for (Module m : modules) {
            if (!m.enabled()) continue;
            try {
                m.onTick(mc);
            } catch (RuntimeException e) {
                m.error = e.getClass().getSimpleName();
                m.setEnabled(false);
                Vantix.LOGGER.error("Modul {} wylaczony po bledzie", m.name(), e);
                Notifications.push(m.name(), "Wyłączony po błędzie: " + m.error, 0xFFE0344A);
            }
        }
    }

    private void pollBinds(Minecraft mc) {
        if (mc.player == null) return;
        for (Module m : modules) {
            int key = m.bind.key;
            if (key < 0) continue;
            boolean down = Keys.down(key);
            boolean was = bindState.getOrDefault(m, false);
            bindState.put(m, down);
            if (down && !was && mc.screen == null) toggle(m);
        }
    }

    public void resetAll() {
        for (Module m : modules) {
            m.setEnabled(false);
            for (var s : m.settings()) s.reset();
            m.bind.reset();
        }
        favorites.clear();
        recent.clear();
    }
}
