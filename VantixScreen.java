package dev.vantix.gui;

import dev.vantix.config.ConfigManager;
import dev.vantix.core.Vantix;
import dev.vantix.module.Category;
import dev.vantix.module.Module;
import dev.vantix.module.ModuleManager;
import dev.vantix.render.Draw;
import dev.vantix.render.Icons;
import dev.vantix.settings.BindSetting;
import dev.vantix.settings.BoolSetting;
import dev.vantix.settings.ColorSetting;
import dev.vantix.settings.ModeSetting;
import dev.vantix.settings.MultiSetting;
import dev.vantix.settings.Setting;
import dev.vantix.settings.SliderSetting;
import dev.vantix.settings.TextSetting;
import dev.vantix.util.Anim;
import dev.vantix.util.ColorUtil;
import dev.vantix.util.Keys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Glowne menu Vantix: pasek zakladek, karty modulow, panel ustawien, profile, motywy.
 * Wszystkie wejscia (mysz, klawiatura) sa czytane z GLFW, a rysowanie jest w trybie natychmiastowym.
 */
public final class VantixScreen extends Screen {
    private static final int W = 680, H = 410, RAIL = 142, DRAWER = 204, CARD_H = 30, GAP = 5, PER_PAGE = 18;
    private static final String[] TABS = {"HOME", "MODULES", "COMBAT", "MOVEMENT", "RENDER", "PLAYER", "WORLD", "SETTINGS", "CONFIGS"};
    private static final String[][] ICONS = {Icons.HOME, Icons.MODULES, Icons.COMBAT, Icons.MOVEMENT, Icons.RENDER,
        Icons.PLAYER, Icons.WORLD, Icons.SETTINGS, Icons.CONFIGS};
    private static final Category[] TAB_CAT = {null, null, Category.COMBAT, Category.MOVEMENT, Category.RENDER,
        Category.PLAYER, Category.WORLD, null, null};

    // --- stan trwaly miedzy otwarciami ---
    private static int tab, page;
    private static Module selected;
    private static Category filter;
    private static boolean onlyFav;
    private static String search = "", profileName = "default", msg = "", focus, openSetting, listening;
    private static SliderSetting dragSlider;
    private static ColorSetting dragColor;
    private static int dragMode;
    private static boolean confirmReset;
    private static long confirmAt;
    private static List<String> profiles;

    // --- stan klatki ---
    private final Minecraft mc = Minecraft.getInstance();
    private final Keys.Tracker keys = new Keys.Tracker();
    private final Anim.Clock clock = new Anim.Clock();
    private final Map<String, Float> hov = new HashMap<>();
    private GuiGraphics g;
    private int mx, my, x0, y0;
    private boolean left, right, clickL, clickR, prevLeft, prevRight, clickedText, closing;
    private float dt, openAnim, tabAnim = 1f, pillY = -1f;
    private int shownTab = -1;
    private String typedNow = "";

    public VantixScreen() { super(Component.literal("Vantix")); }

    @Override public boolean isPauseScreen() { return false; }

    @Override public boolean shouldCloseOnEsc() { return focus == null && listening == null; }

    @Override public void onClose() { closing = true; }

    @Override public void removed() { ConfigManager.saveCurrent(); }

    // ============================== render ==============================

    @Override
    public void render(GuiGraphics gfx, int mouseXRaw, int mouseYRaw, float partial) {
        super.render(gfx, mouseXRaw, mouseYRaw, partial);
        this.g = gfx;
        dt = clock.tick();
        keys.poll();
        typedNow = keys.typed();
        left = Keys.mouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        right = Keys.mouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);

        openAnim = Anim.approach(openAnim, closing ? 0f : 1f, 14f, dt);
        if (closing && openAnim <= 0.02f) { mc.setScreen(null); return; }
        boolean live = !closing && openAnim > 0.96f;
        clickL = live && left && !prevLeft;
        clickR = live && right && !prevRight;
        prevLeft = left;
        prevRight = right;
        clickedText = false;
        if (!left) { dragSlider = null; dragColor = null; dragMode = 0; }
        if (dragSlider != GuiSettings.SCALE) GuiSettings.applied = (float) GuiSettings.SCALE.get();
        if (tab != shownTab) { shownTab = tab; tabAnim = 0f; if (tab == 8) profiles = null; }
        tabAnim = Anim.approach(tabAnim, 1f, 12f, dt);
        if (confirmReset && System.currentTimeMillis() - confirmAt > 3000) confirmReset = false;

        double s = GuiSettings.applied;
        int lw = (int) (this.width / s), lh = (int) (this.height / s);
        mx = (int) (mouseXRaw / s);
        my = (int) (mouseYRaw / s);
        x0 = Math.max(0, (lw - W) / 2);
        y0 = Math.max(0, (lh - H) / 2);

        float eased = Anim.easeOut(openAnim);
        g.pose().pushMatrix();
        try {
            Draw.alpha = eased;
            g.pose().scale((float) s, (float) s);
            float k = 0.95f + 0.05f * eased;
            float cx = x0 + W / 2.0f, cy = y0 + H / 2.0f;
            g.pose().translate(cx, cy);
            g.pose().scale(k, k);
            g.pose().translate(-cx, -cy);

            drawFrame();
            drawRail();
            drawContent(eased);
            if (clickL && !clickedText) focus = null;
        } finally {
            g.pose().popMatrix();
            Draw.alpha = 1f;
        }
    }

    private void drawFrame() {
        for (int i = 8; i >= 1; i--) Draw.rr(g, x0 - i, y0 - i + 4, W + 2 * i, H + 2 * i, 10 + i, 0x09000000);
        Draw.rr(g, x0, y0, W, H, 10, Theme.BG);
        Draw.gradV(g, x0 + 10, y0 + 2, W - 20, 70, Draw.withAlpha(GuiSettings.a1(), 0x1C), 0x00000000);
        Draw.gradH(g, x0 + 14, y0, W - 28, 2, GuiSettings.a1(), GuiSettings.a2());
    }

    // ============================== pomocnicze widgety ==============================

    private float hv(String id, boolean on) {
        float v = Anim.approach(hov.getOrDefault(id, 0f), on ? 1f : 0f, 18f, dt);
        hov.put(id, v);
        return v;
    }

    private boolean button(String id, String label, int x, int y, int w, int h, boolean accent) {
        boolean over = Draw.inside(mx, my, x, y, w, h);
        float hv = hv(id, over);
        int base = accent ? Draw.lerp(GuiSettings.a1(), GuiSettings.a2(), hv) : Draw.lerp(Theme.PANEL2, Theme.HOVER, hv);
        Draw.rr(g, x, y, w, h, 5, accent ? Draw.withAlpha(base, 0xE6) : base);
        Draw.text(g, label, x + (w - Draw.width(label)) / 2, y + (h - 8) / 2, Theme.TEXT);
        return over && clickL;
    }

    private String edit(String cur, int max) {
        if (!typedNow.isEmpty()) {
            cur += typedNow;
            if (cur.length() > max) cur = cur.substring(0, max);
        }
        if (keys.pressed(GLFW.GLFW_KEY_BACKSPACE) && !cur.isEmpty()) cur = cur.substring(0, cur.length() - 1);
        if (keys.pressed(GLFW.GLFW_KEY_ENTER) || keys.pressed(GLFW.GLFW_KEY_ESCAPE)) focus = null;
        return cur;
    }

    /** Pole tekstowe; zwraca nowa zawartosc. */
    private String textBox(String id, String value, String placeholder, int max, int x, int y, int w, int h) {
        boolean over = Draw.inside(mx, my, x, y, w, h);
        boolean focused = id.equals(focus);
        if (over) clickedText = true;
        if (over && clickL) focus = id;
        if (id.equals(focus)) value = edit(value, max);
        focused = id.equals(focus);
        float f = hv(id, over || focused);
        Draw.rr(g, x, y, w, h, 5, Draw.lerp(Theme.PANEL2, Theme.HOVER, f));
        if (focused) Draw.rr(g, x + 2, y + h - 2, w - 4, 1, 0, GuiSettings.a1());
        String shown = value.isEmpty() && !focused ? placeholder : value;
        boolean caret = focused && (System.currentTimeMillis() / 500) % 2 == 0;
        String t = Draw.fit(shown + (caret ? "_" : ""), w - 10);
        Draw.text(g, t, x + 5, y + (h - 8) / 2, value.isEmpty() && !focused ? Theme.DIM : Theme.TEXT);
        return value;
    }

    private void toggleSwitch(int x, int y, float anim) {
        Draw.rr(g, x, y, 26, 12, 6, Draw.lerp(Theme.HOVER, GuiSettings.a1(), anim));
        Draw.rr(g, x + 2 + Math.round(anim * 14), y + 2, 8, 8, 4, 0xFFFFFFFF);
    }

    private void slider(SliderSetting n, int x, int y, int w) {
        float target = (float) n.fraction();
        n.shown = Float.isNaN(n.shown) ? target : Anim.approach(n.shown, target, 22f, dt);
        Draw.rr(g, x, y, w, 4, 2, Theme.HOVER);
        int fw = Math.max(0, Math.round(w * n.shown));
        if (fw > 1) {
            Draw.rr(g, x, y, fw, 4, 2, GuiSettings.a1());
            Draw.gradH(g, x + 1, y + 1, Math.max(0, fw - 2), 2, GuiSettings.a1(), GuiSettings.a2());
        }
        Draw.rr(g, x + fw - 3, y - 2, 6, 8, 3, 0xFFFFFFFF);
        if (clickL && mx >= x - 4 && mx <= x + w + 4 && my >= y - 6 && my <= y + 10) dragSlider = n;
        if (dragSlider == n && left) n.set(n.min + Mth.clamp((mx - x) / (double) w, 0.0, 1.0) * (n.max - n.min));
    }

    private static String fmt(SliderSetting n) {
        if (n.step >= 1.0) return String.format(Locale.ROOT, "%.0f", n.get());
        if (n.step >= 0.1) return String.format(Locale.ROOT, "%.1f", n.get());
        return String.format(Locale.ROOT, "%.2f", n.get());
    }

    // ============================== pasek boczny ==============================

    private void drawRail() {
        int rx = x0 + 8, ry = y0 + 8, rw = RAIL - 8, rh = H - 16;
        Draw.rr(g, rx, ry, rw, rh, 8, Theme.PANEL);

        g.pose().pushMatrix();
        g.pose().translate(x0 + 22f, y0 + 20f);
        g.pose().scale(1.7f, 1.7f);
        Draw.gradientText(g, "VANTIX", 0, 0, GuiSettings.a1(), GuiSettings.a2());
        g.pose().popMatrix();
        Draw.text(g, "v" + Vantix.VERSION + "  MC 1.21.11", x0 + 22, y0 + 40, Theme.DIM);

        int ty = y0 + 64;
        float target = tab * 28f;
        pillY = pillY < 0 ? target : Anim.approach(pillY, target, 16f, dt);
        int py = ty + Math.round(pillY);
        Draw.rr(g, rx + 6, py, rw - 12, 24, 6, Draw.withAlpha(GuiSettings.a1(), 0x30));
        Draw.rr(g, rx + 6, py + 5, 3, 14, 1, GuiSettings.a1());

        for (int i = 0; i < TABS.length; i++) {
            int y = ty + i * 28;
            boolean over = Draw.inside(mx, my, rx + 6, y, rw - 12, 24);
            float h = hv("tab" + i, over);
            if (h > 0.01f && i != tab) Draw.rr(g, rx + 6, y, rw - 12, 24, 6, Draw.withAlpha(Theme.HOVER, (int) (h * 0xB0)));
            int col = i == tab ? GuiSettings.a1() : Draw.lerp(Theme.DIM, Theme.TEXT, h);
            Icons.draw(g, ICONS[i], rx + 14, y + 4, 2, col);
            Draw.text(g, TABS[i], rx + 38, y + 8, i == tab ? Theme.TEXT : Draw.lerp(Theme.DIM, Theme.TEXT, h));
            if (over && clickL) { tab = i; page = 0; focus = null; openSetting = null; listening = null; }
        }

        Draw.rr(g, x0 + 22, y0 + H - 28, 6, 6, 3, Theme.GOOD);
        Draw.text(g, "Aktywny", x0 + 34, y0 + H - 30, Theme.DIM);
    }

    // ============================== tresc ==============================

    private void drawContent(float eased) {
        int cx = x0 + RAIL + 14, cy = y0 + 14, cw = W - RAIL - 28, ch = H - 28;
        float t = Anim.easeOut(tabAnim);
        int slide = Math.round((1f - t) * 16f);
        float prevAlpha = Draw.alpha;
        Draw.alpha = eased * (0.25f + 0.75f * t);
        int savedMx = mx;
        mx -= slide;
        g.pose().pushMatrix();
        g.pose().translate((float) slide, 0f);
        try {
            switch (tab) {
                case 0 -> drawHome(cx, cy, cw, ch);
                case 7 -> drawSettingsTab(cx, cy, cw, ch);
                case 8 -> drawConfigs(cx, cy, cw, ch);
                default -> drawModuleTab(cx, cy, cw, ch, TAB_CAT[tab]);
            }
        } finally {
            g.pose().popMatrix();
            mx = savedMx;
            Draw.alpha = prevAlpha;
        }
    }

    // ---------- HOME ----------

    private void drawHome(int cx, int cy, int cw, int ch) {
        ModuleManager mm = Vantix.modules();
        g.pose().pushMatrix();
        g.pose().translate((float) cx, (float) (cy + 2));
        g.pose().scale(3.2f, 3.2f);
        Draw.gradientText(g, "VANTIX", 0, 0, GuiSettings.a1(), GuiSettings.a2());
        g.pose().popMatrix();
        Draw.text(g, "Klient Fabric dla Minecraft 1.21.11", cx, cy + 36, Theme.DIM);

        int cardW = (cw - 2 * GAP) / 3, y = cy + 56;
        String[] labels = {"Moduły", "Aktywne", "Ulubione"};
        int[] vals = {mm.all().size(), mm.enabledCount(), mm.favorites().size()};
        for (int i = 0; i < 3; i++) {
            int x = cx + i * (cardW + GAP);
            Draw.rr(g, x, y, cardW, 54, 8, Theme.PANEL2);
            g.pose().pushMatrix();
            g.pose().translate((float) (x + 12), (float) (y + 10));
            g.pose().scale(2f, 2f);
            Draw.gradientText(g, String.valueOf(vals[i]), 0, 0, GuiSettings.a1(), GuiSettings.a2());
            g.pose().popMatrix();
            Draw.text(g, labels[i], x + 12, y + 36, Theme.DIM);
        }

        y += 54 + GAP;
        Draw.rr(g, cx, y, cw, 30, 8, Theme.PANEL2);
        Draw.rr(g, cx + 12, y + 12, 6, 6, 3, Theme.GOOD);
        Draw.text(g, "Status: działa", cx + 26, y + 11, Theme.TEXT);
        String right = "Wersja " + Vantix.VERSION + "  |  Fabric  |  Prawy Shift = menu";
        Draw.text(g, right, cx + cw - 12 - Draw.width(right), y + 11, Theme.DIM);

        y += 30 + 12;
        Draw.shadowText(g, "Ostatnio używane", cx, y, Theme.TEXT);
        y += 14;
        List<Module> recent = new ArrayList<>();
        for (String name : mm.recent()) mm.find(name).ifPresent(recent::add);
        if (recent.isEmpty()) {
            Draw.text(g, "Brak - włącz jakiś moduł, a pojawi się tutaj.", cx, y + 4, Theme.DIM);
        }
        int colW = (cw - GAP) / 2;
        for (int i = 0; i < Math.min(6, recent.size()); i++) {
            int x = cx + (i % 2) * (colW + GAP);
            int yy = y + (i / 2) * (CARD_H + GAP);
            drawCard(recent.get(i), x, yy, colW, false);
        }
        drawSpotlight(cx, cy + ch - 68, cw, 64);
    }

    /** Edytowalna karta: wybrany kraj i osoba wpisana przez uzytkownika (nie jest rankingiem). */
    private void drawSpotlight(int x, int y, int w, int h) {
        Draw.rr(g, x, y, w, h, 8, Theme.PANEL2);
        Draw.gradV(g, x + 1, y + 10, 3, h - 20, GuiSettings.a1(), GuiSettings.a2());
        Draw.text(g, "COUNTRY SPOTLIGHT", x + 14, y + 6, Theme.DIM);
        ModeSetting country = GuiSettings.COUNTRY;
        int bx = x + 14, by = y + 18;
        boolean over = Draw.inside(mx, my, bx, by, 104, 18);
        Draw.rr(g, bx, by, 104, 18, 5, Draw.lerp(Theme.HOVER, GuiSettings.a1(), hv("country", over) * 0.35f));
        Draw.text(g, Draw.fit(country.get(), 92), bx + 7, by + 5, Theme.TEXT);
        if (over && clickL) country.setIndex((country.index() + 1) % country.options.length);
        if (over && clickR) country.setIndex((country.index() + country.options.length - 1) % country.options.length);
        GuiSettings.PERSON.set(textBox("person", GuiSettings.PERSON.get(), "Wpisz osobę...", GuiSettings.PERSON.maxLen(), x + 124, by, w - 138, 18));
        g.pose().pushMatrix();
        g.pose().translate((float) (x + 14), (float) (y + 41));
        g.pose().scale(1.3f, 1.3f);
        Draw.gradientText(g, Draw.fit(country.get() + " - " + GuiSettings.PERSON.get(), (int) ((w - 28) / 1.3f)), 0, 0, GuiSettings.a1(), GuiSettings.a2());
        g.pose().popMatrix();
        Draw.text(g, "Edytowalna prezentacja wskazana przez użytkownika, nie ranking.", x + 14, y + h - 10, Theme.DIM);
    }

    // ---------- MODULES / kategorie ----------

    private void drawModuleTab(int cx, int cy, int cw, int ch, Category fixed) {
        ModuleManager mm = Vantix.modules();
        boolean all = fixed == null;
        int gridW = cw - DRAWER - 10;
        String title = all ? "MODULES" : fixed.label.toUpperCase(Locale.ROOT);
        Draw.shadowText(g, title, cx, cy + 5, Theme.TEXT);

        int hx = cx + Draw.width(title) + 10;
        if (all) {
            search = textBox("search", search, "Szukaj...", 24, hx, cy, 100, 18);
            hx += 104;
            String fl = filter == null ? "Wszystkie" : filter.label;
            if (button("filter", fl, hx, cy, 74, 18, false)) {
                Category[] cs = Category.values();
                int idx = filter == null ? -1 : filter.ordinal();
                idx++;
                filter = idx >= cs.length ? null : cs[idx];
                page = 0;
            }
            hx += 78;
        }
        boolean favOver = Draw.inside(mx, my, hx, cy, 18, 18);
        float fh = hv("favbtn", favOver || onlyFav);
        Draw.rr(g, hx, cy, 18, 18, 5, Draw.lerp(Theme.PANEL2, Theme.HOVER, fh));
        Icons.draw(g, Icons.STAR, hx + 5, cy + 5, 1, onlyFav ? 0xFFFFC857 : Theme.DIM);
        if (favOver && clickL) { onlyFav = !onlyFav; page = 0; }

        List<Module> list = mm.search(all ? search : "", all ? filter : fixed, onlyFav);
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        if (page >= pages) page = pages - 1;

        int colW = (gridW - GAP) / 2, gy = cy + 26;
        int start = page * PER_PAGE;
        for (int n = 0; n < PER_PAGE && start + n < list.size(); n++) {
            int x = cx + (n % 2) * (colW + GAP);
            int y = gy + (n / 2) * (CARD_H + GAP);
            drawCard(list.get(start + n), x, y, colW, true);
        }
        if (list.isEmpty()) Draw.text(g, "Brak modułów dla tego filtra.", cx, gy + 6, Theme.DIM);

        int py = cy + ch - 18;
        String info = (page + 1) + "/" + pages + "   " + list.size() + " modułów";
        Draw.text(g, info, cx + 26, py + 5, Theme.DIM);
        if (button("pgprev", "<", cx, py, 20, 18, false)) page = (page + pages - 1) % pages;
        if (button("pgnext", ">", cx + 26 + Draw.width(info) + 6, py, 20, 18, false)) page = (page + 1) % pages;

        drawDrawer(cx + gridW + 10, cy, DRAWER, ch);
    }

    private void drawCard(Module m, int x, int y, int w, boolean selectable) {
        ModuleManager mm = Vantix.modules();
        m.animation = Anim.approach(m.animation, m.enabled() ? 1f : 0f, 14f, dt);
        boolean over = Draw.inside(mx, my, x, y, w, CARD_H);
        float h = hv("card" + m.name(), over);
        Draw.rr(g, x, y, w, CARD_H, 7, Draw.lerp(Theme.PANEL2, Theme.HOVER, h));
        if (m.animation > 0.02f) {
            Draw.rr(g, x, y, w, CARD_H, 7, Draw.withAlpha(GuiSettings.a1(), (int) (m.animation * 0x2C)));
            Draw.rr(g, x, y + 6, 3, Math.round((CARD_H - 12) * m.animation), 1, GuiSettings.a1());
        }
        if (m == selected && selectable) Draw.rr(g, x + w - 2, y + 6, 2, CARD_H - 12, 1, GuiSettings.a2());

        Draw.text(g, Draw.fit(m.name(), w - 64), x + 10, y + 6, Draw.lerp(Theme.TEXT, 0xFFFFFFFF, m.animation));
        String sub = m.error != null ? "Błąd: " + m.error : (m.bind.key >= 0 ? "[" + Keys.name(m.bind.key) + "] " : "") + m.description();
        Draw.text(g, Draw.fit(sub, w - 64), x + 10, y + 17, m.error != null ? Theme.BAD : Theme.DIM);

        int sx = x + w - 34, sy = y + 9;
        toggleSwitch(sx, sy, m.animation);
        boolean starOver = Draw.inside(mx, my, x + w - 48, y + 9, 10, 12);
        Icons.draw(g, Icons.STAR, x + w - 47, y + 11, 1, mm.isFavorite(m) ? 0xFFFFC857 : (starOver ? Theme.TEXT : Theme.HOVER));

        if (over && starOver && clickL) mm.toggleFavorite(m);
        else if (over && clickL) mm.toggle(m);
        else if (over && clickR && selectable) { selected = m; openSetting = null; listening = null; }
        else if (over && clickR) { selected = m; tab = 1; }
    }

    // ---------- panel ustawien modulu ----------

    private void drawDrawer(int x, int y, int w, int h) {
        Draw.rr(g, x, y, w, h, 8, Theme.PANEL2);
        if (selected == null) {
            Draw.shadowText(g, "Ustawienia modułu", x + 12, y + 12, Theme.TEXT);
            Draw.text(g, "Kliknij prawym przyciskiem", x + 12, y + 30, Theme.DIM);
            Draw.text(g, "na karcie modułu, aby", x + 12, y + 42, Theme.DIM);
            Draw.text(g, "zobaczyć jego opcje, bind", x + 12, y + 54, Theme.DIM);
            Draw.text(g, "i status.", x + 12, y + 66, Theme.DIM);
            return;
        }
        Module m = selected;
        int ix = x + 12, iw = w - 24, yy = y + 12, bottom = y + h - 8;
        Draw.shadowText(g, m.name(), ix, yy, GuiSettings.a1());
        String cat = m.category().label;
        Draw.text(g, cat, x + w - 12 - Draw.width(cat), yy, Theme.DIM);
        yy += 14;
        String d = m.description();
        String l1 = Draw.fit(d, iw);
        Draw.text(g, l1, ix, yy, Theme.DIM);
        yy += 11;
        if (l1.length() < d.length()) {
            Draw.text(g, Draw.fit(d.substring(l1.length()).trim(), iw), ix, yy, Theme.DIM);
            yy += 11;
        }
        yy += 3;
        int dot = m.error != null ? Theme.BAD : (m.enabled() ? Theme.GOOD : Theme.DIM);
        Draw.rr(g, ix, yy + 1, 6, 6, 3, dot);
        Draw.text(g, "Status: " + m.status(), ix + 11, yy, Theme.TEXT);
        yy += 14;
        Draw.fill(g, ix, yy, iw, 1, Theme.LINE);
        yy += 8;

        yy += drawBind(m.name() + "/bind", m.bind, "Bind", ix, yy, iw);
        for (Setting s : m.settings()) {
            if (!s.visible) continue;
            if (yy + 18 > bottom) break;
            yy += drawSetting(m.name(), s, ix, yy, iw, bottom);
        }
    }

    private int drawBind(String id, BindSetting b, String title, int x, int y, int w) {
        boolean wait = id.equals(listening);
        if (wait) {
            int k = keys.anyPressed();
            if (k == GLFW.GLFW_KEY_ESCAPE) listening = null;
            else if (k == GLFW.GLFW_KEY_BACKSPACE || k == GLFW.GLFW_KEY_DELETE) { b.key = -1; listening = null; }
            else if (k >= 0) { b.key = k; listening = null; }
            wait = id.equals(listening);
        }
        Draw.text(g, title, x, y + 3, Theme.TEXT);
        String label = wait ? "naciśnij klawisz..." : (b.key < 0 ? "brak" : Keys.name(b.key));
        int bw = Math.max(52, Draw.width(label) + 14), bx = x + w - bw;
        boolean over = Draw.inside(mx, my, bx, y, bw, 14);
        float f = hv(id, over || wait);
        Draw.rr(g, bx, y, bw, 14, 5, Draw.lerp(Theme.HOVER, GuiSettings.a1(), wait ? 0.6f : f * 0.35f));
        Draw.text(g, label, bx + (bw - Draw.width(label)) / 2, y + 3, Theme.TEXT);
        if (over && clickL) listening = wait ? null : id;
        return 22;
    }

    /** Rysuje jedno ustawienie i zwraca jego wysokosc. */
    private int drawSetting(String owner, Setting s, int x, int y, int w, int bottom) {
        String id = owner + "/" + s.name;
        if (s instanceof BoolSetting b) {
            b.anim = Anim.approach(b.anim, b.get() ? 1f : 0f, 18f, dt);
            Draw.text(g, Draw.fit(s.name, w - 36), x, y + 3, Theme.TEXT);
            toggleSwitch(x + w - 26, y + 1, b.anim);
            if (clickL && Draw.inside(mx, my, x, y - 2, w, 18)) b.toggle();
            return 22;
        }
        if (s instanceof SliderSetting n) {
            Draw.text(g, Draw.fit(s.name, w - 40), x, y, Theme.TEXT);
            String v = fmt(n);
            Draw.text(g, v, x + w - Draw.width(v), y, GuiSettings.a1());
            slider(n, x, y + 15, w);
            return 30;
        }
        if (s instanceof ModeSetting mo) {
            boolean open = id.equals(openSetting);
            Draw.text(g, Draw.fit(s.name, w - 80), x, y + 3, Theme.TEXT);
            String cur = Draw.fit(mo.get(), 70);
            int bw = Math.max(54, Draw.width(cur) + 20), bx = x + w - bw;
            boolean over = Draw.inside(mx, my, bx, y, bw, 14);
            Draw.rr(g, bx, y, bw, 14, 5, Draw.lerp(Theme.HOVER, GuiSettings.a1(), hv(id, over || open) * 0.35f));
            Draw.text(g, cur, bx + 6, y + 3, Theme.TEXT);
            Draw.text(g, open ? "-" : "+", bx + bw - 10, y + 3, Theme.DIM);
            if (over && clickL) openSetting = open ? null : id;
            int used = 22;
            if (open) {
                for (int i = 0; i < mo.options.length; i++) {
                    int oy = y + 18 + i * 16;
                    boolean oo = Draw.inside(mx, my, x, oy, w, 15);
                    Draw.rr(g, x, oy, w, 15, 4, Draw.lerp(Theme.PANEL, Theme.HOVER, hv(id + i, oo)));
                    boolean sel = mo.index() == i;
                    if (sel) Draw.rr(g, x, oy + 3, 2, 9, 1, GuiSettings.a1());
                    Draw.text(g, mo.options[i], x + 8, oy + 4, sel ? GuiSettings.a1() : Theme.TEXT);
                    if (oo && clickL) { mo.setIndex(i); openSetting = null; }
                }
                used += mo.options.length * 16 + 4;
            }
            return used;
        }
        if (s instanceof MultiSetting mu) {
            boolean open = id.equals(openSetting);
            Draw.text(g, Draw.fit(s.name, w - 60), x, y + 3, Theme.TEXT);
            String cur = mu.count() + "/" + mu.options.length;
            int bw = Math.max(44, Draw.width(cur) + 20), bx = x + w - bw;
            boolean over = Draw.inside(mx, my, bx, y, bw, 14);
            Draw.rr(g, bx, y, bw, 14, 5, Draw.lerp(Theme.HOVER, GuiSettings.a1(), hv(id, over || open) * 0.35f));
            Draw.text(g, cur, bx + 6, y + 3, Theme.TEXT);
            Draw.text(g, open ? "-" : "+", bx + bw - 10, y + 3, Theme.DIM);
            if (over && clickL) openSetting = open ? null : id;
            int used = 22;
            if (open) {
                for (int i = 0; i < mu.options.length; i++) {
                    String o = mu.options[i];
                    int oy = y + 18 + i * 16;
                    boolean oo = Draw.inside(mx, my, x, oy, w, 15);
                    Draw.rr(g, x, oy, w, 15, 4, Draw.lerp(Theme.PANEL, Theme.HOVER, hv(id + i, oo)));
                    boolean on = mu.has(o);
                    Draw.rr(g, x + 5, oy + 3, 9, 9, 3, on ? GuiSettings.a1() : Theme.HOVER);
                    if (on) Icons.draw(g, Icons.CHECK, x + 6, oy + 4, 1, 0xFFFFFFFF);
                    Draw.text(g, o, x + 19, oy + 4, Theme.TEXT);
                    if (oo && clickL) mu.toggle(o);
                }
                used += mu.options.length * 16 + 4;
            }
            return used;
        }
        if (s instanceof ColorSetting c) return drawColor(id, c, x, y, w);
        if (s instanceof BindSetting b) return drawBind(id, b, s.name, x, y, w);
        if (s instanceof TextSetting t) {
            Draw.text(g, Draw.fit(s.name, w), x, y, Theme.TEXT);
            t.set(textBox(id, t.get(), "(puste)", t.maxLen(), x, y + 12, w, 16));
            return 34;
        }
        return 0;
    }

    private int drawColor(String id, ColorSetting c, int x, int y, int w) {
        boolean open = id.equals(openSetting);
        Draw.text(g, Draw.fit(c.name, w - 40), x, y + 3, Theme.TEXT);
        boolean over = Draw.inside(mx, my, x + w - 30, y, 30, 14);
        Draw.rr(g, x + w - 30, y, 30, 14, 5, 0xFFFFFFFF);
        Draw.rr(g, x + w - 29, y + 1, 28, 12, 4, c.get());
        if (over && clickL) openSetting = open ? null : id;
        int used = 22;
        if (open) {
            int pw = Math.min(w, 150), ph = 64, py = y + 20;
            for (int i = 0; i < pw; i++) {
                float sat = i / (float) (pw - 1);
                Draw.gradV(g, x + i, py, 1, ph, ColorUtil.hsv(c.h, sat, 1f), 0xFF000000);
            }
            int hy = py + ph + 6;
            for (int i = 0; i < pw; i++) Draw.fill(g, x + i, hy, 1, 8, ColorUtil.hsv(i / (float) pw, 1f, 1f));
            Draw.rr(g, x + Math.round(c.s * (pw - 1)) - 3, py + Math.round((1f - c.v) * (ph - 1)) - 3, 6, 6, 3, 0xFFFFFFFF);
            Draw.fill(g, x + Math.round(c.h * (pw - 1)) - 1, hy - 2, 3, 12, 0xFFFFFFFF);
            if (clickL && Draw.inside(mx, my, x, py, pw, ph)) { dragColor = c; dragMode = 1; }
            if (clickL && Draw.inside(mx, my, x, hy - 2, pw, 12)) { dragColor = c; dragMode = 2; }
            if (dragColor == c && left) {
                if (dragMode == 1) {
                    float sat = Mth.clamp((mx - x) / (float) (pw - 1), 0f, 1f);
                    float val = 1f - Mth.clamp((my - py) / (float) (ph - 1), 0f, 1f);
                    c.setHsv(c.h, sat, val);
                } else if (dragMode == 2) {
                    c.setHsv(Mth.clamp((mx - x) / (float) (pw - 1), 0f, 0.999f), c.s, c.v);
                }
                if (c == GuiSettings.ACCENT1 || c == GuiSettings.ACCENT2) GuiSettings.PRESET.set("Własny");
            }
            Draw.text(g, String.format("#%06X", c.get() & 0xFFFFFF), x + pw + 8, py, Theme.DIM);
            used += ph + 6 + 8 + 10;
        }
        return used;
    }

    // ---------- SETTINGS ----------

    private void drawSettingsTab(int cx, int cy, int cw, int ch) {
        int colW = (cw - 14) / 2;
        Draw.shadowText(g, "SETTINGS", cx, cy + 5, Theme.TEXT);

        int y = cy + 22;
        Draw.text(g, "Motyw kolorystyczny", cx, y, Theme.DIM);
        y += 13;
        int chipW = (colW - 8) / 3;
        for (int i = 0; i < GuiSettings.PRESETS.length; i++) {
            String name = GuiSettings.PRESETS[i];
            int x = cx + (i % 3) * (chipW + 4), yy = y + (i / 3) * 26;
            boolean over = Draw.inside(mx, my, x, yy, chipW, 22);
            boolean sel = GuiSettings.PRESET.is(name);
            float f = hv("pre" + i, over);
            Draw.rr(g, x, yy, chipW, 22, 6, sel ? Draw.withAlpha(GuiSettings.a1(), 0x55) : Draw.lerp(Theme.PANEL2, Theme.HOVER, f));
            int[] cs = GuiSettings.presetColors(i);
            Draw.rr(g, x + 5, yy + 6, 10, 10, 5, cs[0]);
            Draw.rr(g, x + 10, yy + 6, 10, 10, 5, cs[1]);
            Draw.text(g, Draw.fit(name, chipW - 30), x + 25, yy + 7, sel ? Theme.TEXT : Theme.DIM);
            if (over && clickL && i < 8) GuiSettings.applyPreset(name);
        }
        y += 3 * 26 + 8;

        for (Setting s : List.of(GuiSettings.ACCENT1, GuiSettings.ACCENT2, GuiSettings.SCALE, GuiSettings.NOTIFY, GuiSettings.HUD)) {
            y += drawSetting("gui", s, cx, y, colW, cy + ch);
        }
        y += drawBind("gui/openkey", GuiSettings.OPEN_KEY, "Klawisz menu", cx, y, colW);
        if (button("hudedit", "EDYTOR HUD", cx, Math.min(y + 2, cy + ch - 20), colW, 20, true)) mc.setScreen(new HudEditorScreen());

        // edytor bindow
        int rx = cx + colW + 14, ry = cy + 22;
        Draw.text(g, "Edytor bindów", rx, ry, Theme.DIM);
        ry += 13;
        int shown = 0;
        for (Module m : Vantix.modules().all()) {
            if (m.bind.key < 0) continue;
            if (ry + 20 > cy + ch - 30) break;
            Draw.rr(g, rx, ry, colW, 20, 6, Theme.PANEL2);
            Draw.text(g, Draw.fit(m.name(), colW - 90), rx + 8, ry + 6, Theme.TEXT);
            String kn = Keys.name(m.bind.key);
            Draw.text(g, kn, rx + colW - 34 - Draw.width(kn), ry + 6, GuiSettings.a1());
            if (button("unbind" + m.name(), "x", rx + colW - 24, ry + 2, 18, 16, false)) m.bind.key = -1;
            ry += 23;
            shown++;
        }
        if (shown == 0) {
            Draw.text(g, "Brak przypisanych bindów.", rx, ry, Theme.DIM);
            Draw.text(g, "PPM na module -> Bind w panelu", rx, ry + 12, Theme.DIM);
            Draw.text(g, "-> kliknij i naciśnij klawisz.", rx, ry + 24, Theme.DIM);
        }
    }

    // ---------- CONFIGS ----------

    private void drawConfigs(int cx, int cy, int cw, int ch) {
        Draw.shadowText(g, "CONFIGS", cx, cy + 5, Theme.TEXT);
        if (profiles == null) profiles = ConfigManager.listProfiles();

        int y = cy + 24;
        Draw.text(g, "Nazwa profilu", cx, y, Theme.DIM);
        y += 12;
        profileName = textBox("profile", profileName, "nazwa", 20, cx, y, 170, 20);
        if (button("psave", "Zapisz", cx + 176, y, 70, 20, true)) { msg = ConfigManager.saveProfile(profileName); profiles = null; }
        y += 30;

        Draw.text(g, "Zapisane profile (" + profiles.size() + ")", cx, y, Theme.DIM);
        y += 13;
        int rowW = Math.min(cw, 380);
        int max = 7, shown = 0;
        for (String p : new ArrayList<>(profiles)) {
            if (shown++ >= max) break;
            Draw.rr(g, cx, y, rowW, 22, 6, Theme.PANEL2);
            Draw.text(g, Draw.fit(p, rowW - 150), cx + 10, y + 7, Theme.TEXT);
            if (button("pload" + p, "Wczytaj", cx + rowW - 134, y + 2, 64, 18, true)) { msg = ConfigManager.loadProfile(p); }
            if (button("pdel" + p, "Usuń", cx + rowW - 64, y + 2, 56, 18, false)) { msg = ConfigManager.deleteProfile(p); profiles = null; }
            y += 25;
        }
        if (profiles.isEmpty()) {
            Draw.text(g, "Brak profili - wpisz nazwę i kliknij Zapisz.", cx, y + 2, Theme.DIM);
            y += 25;
        }

        int by = cy + ch - 56;
        if (button("export", "Eksport do schowka", cx, by, 130, 20, false)) msg = ConfigManager.exportToClipboard();
        if (button("import", "Import ze schowka", cx + 136, by, 126, 20, false)) { msg = ConfigManager.importFromClipboard(); profiles = null; }
        String resetLabel = confirmReset ? "Kliknij ponownie!" : "Reset ustawień";
        if (button("reset", resetLabel, cx + 268, by, 110, 20, confirmReset)) {
            if (confirmReset) { msg = ConfigManager.resetAll(); confirmReset = false; }
            else { confirmReset = true; confirmAt = System.currentTimeMillis(); }
        }
        if (!msg.isEmpty()) Draw.text(g, Draw.fit(msg, cw), cx, by + 28, GuiSettings.a1());
        Draw.text(g, "Folder: .minecraft/config/vantix/", cx, cy + ch - 10, Theme.DIM);
    }
}
