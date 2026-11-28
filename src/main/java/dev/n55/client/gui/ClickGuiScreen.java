package dev.n55.client.gui;

import dev.n55.client.N55Client;
import dev.n55.client.config.ConfigManager;
import dev.n55.client.core.Category;
import dev.n55.client.core.KeybindManager;
import dev.n55.client.core.Module;
import dev.n55.client.module.ClickGuiModule;
import dev.n55.client.setting.Setting;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;

/** 55N ClickGUI: tabs, category sidebar, two-column module cards, settings popup, profiles. */
public final class ClickGuiScreen extends Screen {
    private enum Tab { MODULES, CONFIGS, SETTINGS }

    private record Hit(int x, int y, int w, int h, boolean clipped, IntConsumer onClick, DoubleConsumer onDrag) {
        boolean contains(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private static final int WHITE = 0xFFFFFFFF;
    private static final int SILVER = 0xFFC0C8D4;
    private static final int DIM = 0xFF7C8494;
    private static final int CARD = 0xFF12121C;
    private static final int OFF = 0xFF2A2A3A;
    private static final int EDGE = 0xFF23233A;
    private static final int GOLD = 0xFFE8B04B;

    private final ClickGuiModule owner;
    private final List<Hit> hits = new ArrayList<>();
    private Tab tab = Tab.MODULES;
    private Category selected = Category.RENDER;
    private String search = "";
    private Module modal;
    private Module listening;
    private Hit dragging;
    private int scroll;
    private int contentY, contentH;
    private double lastMouseX;
    private float open;

    public ClickGuiScreen(ClickGuiModule owner) {
        super(Text.literal("55N Client"));
        this.owner = owner;
    }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void removed() {
        owner.setEnabled(false);
        N55Client.config().save();
    }

    // ------------------------------------------------------------------ render

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        hits.clear();
        open += (1f - open) * Math.min(1f, 0.2f * owner.animSpeed());
        int pw = Math.min(760, width - 20), ph = Math.min(430, height - 20);
        int px = (width - pw) / 2;
        int py = (height - ph) / 2 + Math.round((1f - open) * 26);
        int a1 = ClickGuiModule.primary(), a2 = ClickGuiModule.secondary();
        int side = 150;

        ctx.fill(0, 0, width, height, 0xAA000000);
        Gfx.glow(ctx, px, py, pw, ph, a1, a2);
        Gfx.rrect(ctx, px, py, pw, ph, 6, 0xF00A0A12);
        Gfx.rrect(ctx, px, py, side, ph, 6, 0xFF07070C);
        ctx.fill(px + side - 6, py, px + side, py + ph, 0xFF07070C);
        ctx.fill(px + side, py + 41, px + side + 1, py + ph, EDGE);
        ctx.fill(px, py + 40, px + pw, py + 41, EDGE);

        // logo: pyramid + pixel 55N
        Gfx.pyramid(ctx, px + 22, py + 9, 11, 21, 0xFFF0C766, 0xFFB8862F, 0xFF8A5F1E, 0xFF4A2F0E, 0xFFFFE08A);
        Gfx.logo(ctx, px + 42, py + 8, 2, a1, a2);
        ctx.drawText(textRenderer, "C L I E N T", px + 42, py + 27, SILVER, false);

        // tabs
        int tx = px + side + 14;
        String[] names = {"Modules", "HUD", "Configs", "Settings"};
        for (int i = 0; i < names.length; i++) {
            int w = textRenderer.getWidth(names[i]) + 22;
            boolean sel = (i == 0 && tab == Tab.MODULES) || (i == 2 && tab == Tab.CONFIGS) || (i == 3 && tab == Tab.SETTINGS);
            boolean hov = mouseX >= tx && mouseX < tx + w && mouseY >= py + 10 && mouseY < py + 30;
            if (sel) Gfx.rrect(ctx, tx, py + 10, w, 20, 10, WHITE);
            else if (hov) Gfx.rrect(ctx, tx, py + 10, w, 20, 10, 0x30FFFFFF);
            ctx.drawText(textRenderer, names[i], tx + 11, py + 16, sel ? 0xFF000000 : SILVER, false);
            final int idx = i;
            hits.add(new Hit(tx, py + 10, w, 20, false, b -> {
                if (b != 0) return;
                scroll = 0;
                if (idx == 0) tab = Tab.MODULES;
                else if (idx == 1) { Module ed = N55Client.modules().byName("HUD Editor"); if (ed != null) ed.setEnabled(true); }
                else if (idx == 2) tab = Tab.CONFIGS;
                else tab = Tab.SETTINGS;
            }, null));
            tx += w + 6;
        }
        ctx.drawText(textRenderer, "x", px + pw - 18, py + 16, DIM, false);
        hits.add(new Hit(px + pw - 26, py + 8, 22, 24, false, b -> close(), null));

        // sidebar categories
        int cy = py + 54;
        for (Category cat : N55Client.categories().all()) {
            boolean sel = tab == Tab.MODULES && search.isEmpty() && cat == selected;
            boolean hov = mouseX >= px + 10 && mouseX < px + side - 10 && mouseY >= cy && mouseY < cy + 26;
            if (sel) {
                Gfx.rrectBorder(ctx, px + 10, cy, side - 20, 26, 6, Gfx.alpha(a1, 0x38), a1);
            } else if (hov) {
                Gfx.rrect(ctx, px + 10, cy, side - 20, 26, 6, 0x20FFFFFF);
            }
            ctx.drawText(textRenderer, cat.displayName, px + 22, cy + 9, sel ? WHITE : SILVER, false);
            String count = String.valueOf(countFor(cat));
            ctx.drawText(textRenderer, count, px + side - 22 - textRenderer.getWidth(count), cy + 9, sel ? a2 : DIM, false);
            final Category c = cat;
            hits.add(new Hit(px + 10, cy, side - 20, 26, false, b -> { tab = Tab.MODULES; selected = c; search = ""; scroll = 0; }, null));
            cy += 30;
        }
        ctx.drawText(textRenderer, "Profile: " + textRenderer.trimToWidth(N55Client.config().getActive(), 90), px + 14, py + ph - 20, DIM, false);

        // content
        int cx = px + side + 16, cw = pw - side - 32;
        int ty = py + 52;
        contentY = ty + 30;
        contentH = py + ph - 26 - contentY;
        int total = 0;
        switch (tab) {
            case MODULES -> total = drawModules(ctx, cx, ty, cw, a1, a2);
            case CONFIGS -> total = drawConfigs(ctx, cx, ty, cw, mouseX, mouseY, a1, a2);
            case SETTINGS -> total = drawClientSettings(ctx, cx, ty, cw, a1, a2);
        }
        scroll = Math.max(0, Math.min(scroll, Math.max(0, total - contentH)));
        ctx.drawText(textRenderer, "Left click toggles  -  Right click opens settings  -  Middle click binds a key",
                cx, py + ph - 16, DIM, false);

        if (modal != null) drawModal(ctx, mouseX, mouseY, a1, a2);
    }

    private int countFor(Category cat) {
        int n = 0;
        for (Module m : N55Client.modules().ofCategory(cat)) if (m != owner) n++;
        return n;
    }

    private int drawModules(DrawContext ctx, int cx, int ty, int cw, int a1, int a2) {
        Gfx.rrectBorder(ctx, cx, ty, 230, 20, 10, 0xFF0E0E16, search.isEmpty() ? OFF : a1);
        boolean caret = (System.currentTimeMillis() / 500) % 2 == 0;
        String shown = search.isEmpty() ? "Search modules..." : search + (caret ? "_" : "");
        ctx.drawText(textRenderer, shown, cx + 12, ty + 6, search.isEmpty() ? DIM : WHITE, false);

        List<Module> list = visibleModules();
        String cnt = list.size() + " modules";
        ctx.drawText(textRenderer, cnt, cx + cw - textRenderer.getWidth(cnt), ty + 6, DIM, false);

        int colW = (cw - 8) / 2, cardH = 30;
        ctx.enableScissor(cx - 4, contentY, cx + cw + 4, contentY + contentH);
        for (int i = 0; i < list.size(); i++) {
            int x = cx + (i % 2) * (colW + 8);
            int y = contentY + (i / 2) * (cardH + 8) - scroll;
            if (y + cardH < contentY || y > contentY + contentH) continue;
            drawCard(ctx, list.get(i), x, y, colW, cardH, a1);
        }
        ctx.disableScissor();
        if (list.isEmpty()) ctx.drawText(textRenderer, "No modules found.", cx + 4, contentY + 6, DIM, false);
        int rows = (list.size() + 1) / 2;
        return rows * (cardH + 8);
    }

    private void drawCard(DrawContext ctx, Module m, int x, int y, int w, int h, int a1) {
        m.guiAnim += ((m.isEnabled() ? 1f : 0f) - m.guiAnim) * Math.min(1f, 0.25f * owner.animSpeed());
        float a = m.guiAnim;
        Gfx.rrectBorder(ctx, x, y, w, h, 6, CARD, Gfx.lerp(0xFF2A2A38, a1, a));

        ctx.drawText(textRenderer, m.getName(), x + 12, y + 6, WHITE, false);
        ctx.drawText(textRenderer, textRenderer.trimToWidth(m.getDescription(), w - 100), x + 12, y + 17, DIM, false);

        int sx = x + w - 42, sy = y + 9;
        Gfx.rrect(ctx, sx, sy, 30, 12, 6, Gfx.lerp(OFF, a1, a));
        int kx = sx + 1 + Math.round(a * 18);
        Gfx.rrect(ctx, kx, sy + 1, 10, 10, 5, Gfx.lerp(SILVER, WHITE, a));

        String label = m == listening ? "[...]" : (m.getKey() > 0 ? "[" + KeybindManager.keyName(m.getKey()) + "]" : "");
        if (!label.isEmpty()) {
            ctx.drawText(textRenderer, label, sx - 8 - textRenderer.getWidth(label), y + 11, m == listening ? WHITE : DIM, false);
        }

        hits.add(new Hit(x, y, w, h, true, b -> {
            if (b == 0) m.toggle();
            else if (b == 1) modal = m;
            else if (b == 2) listening = m;
        }, null));
    }

    private int drawConfigs(DrawContext ctx, int cx, int ty, int cw, int mx, int my, int a1, int a2) {
        ctx.drawText(textRenderer, "Config profiles", cx, ty + 6, WHITE, false);
        int bx = cx + cw;
        bx -= 80; button(ctx, bx, ty, 80, 20, "New profile", mx, my, a1, () -> newProfile());
        bx -= 64; button(ctx, bx, ty, 60, 20, "Save", mx, my, a1, () -> N55Client.config().save());

        ConfigManager cfg = N55Client.config();
        List<String> names = cfg.listProfiles();
        ctx.enableScissor(cx - 4, contentY, cx + cw + 4, contentY + contentH);
        int y = contentY - scroll;
        for (String name : names) {
            boolean active = name.equals(cfg.getActive());
            Gfx.rrectBorder(ctx, cx, y, cw, 28, 6, CARD, active ? a1 : 0xFF2A2A38);
            ctx.drawText(textRenderer, name, cx + 12, y + 10, WHITE, false);
            if (active) ctx.drawText(textRenderer, "ACTIVE", cx + 12 + textRenderer.getWidth(name) + 10, y + 10, a2, false);
            int rx = cx + cw - 10;
            if (!name.equals(ConfigManager.DEFAULT_PROFILE)) {
                rx -= 54; clippedButton(ctx, rx, y + 4, 50, 20, "Delete", mx, my, a1, () -> {
                    if (name.equals(cfg.getActive())) cfg.deleteActiveProfile();
                    else { cfg.switchProfile(name); cfg.deleteActiveProfile(); }
                });
            }
            rx -= 54; clippedButton(ctx, rx, y + 4, 50, 20, "Load", mx, my, a1, () -> cfg.switchProfile(name));
            y += 34;
        }
        ctx.disableScissor();
        return names.size() * 34;
    }

    private int drawClientSettings(DrawContext ctx, int cx, int ty, int cw, int a1, int a2) {
        ctx.drawText(textRenderer, "Client settings", cx, ty + 6, WHITE, false);
        int y = contentY - scroll;
        ctx.enableScissor(cx - 4, contentY, cx + cw + 4, contentY + contentH);
        int used = 0;
        for (Setting<?> s : owner.getSettings()) {
            Gfx.rrectBorder(ctx, cx, y + used, cw, settingHeight(s) + 6, 6, CARD, 0xFF2A2A38);
            used += drawSetting(ctx, s, cx + 8, y + used + 3, cw - 16, true, a1, a2) + 10;
        }
        ctx.disableScissor();
        return used;
    }

    private void drawModal(DrawContext ctx, int mx, int my, int a1, int a2) {
        hits.clear();
        ctx.fill(0, 0, width, height, 0xC0000000);
        int mw = Math.min(380, width - 20);
        int body = 0;
        for (Setting<?> s : modal.getSettings()) if (!s.hidden) body += settingHeight(s) + 4;
        if (body == 0) body = 18;
        int mh = Math.min(height - 20, 54 + body + 30 + 36);
        int x = (width - mw) / 2, y = (height - mh) / 2;

        Gfx.glow(ctx, x, y, mw, mh, a1, a2);
        Gfx.rrectBorder(ctx, x, y, mw, mh, 8, 0xFF0C0C14, a1);
        hits.add(new Hit(x, y, mw, mh, false, b -> {}, null));

        ctx.drawText(textRenderer, modal.getName(), x + 14, y + 12, WHITE, false);
        ctx.drawText(textRenderer, textRenderer.trimToWidth(modal.getDescription(), mw - 28), x + 14, y + 24, DIM, false);
        ctx.fill(x + 10, y + 40, x + mw - 10, y + 41, EDGE);

        int ry = y + 48;
        boolean any = false;
        for (Setting<?> s : modal.getSettings()) {
            if (s.hidden) continue;
            any = true;
            ry += drawSetting(ctx, s, x + 14, ry, mw - 28, false, a1, a2) + 4;
        }
        if (!any) ctx.drawText(textRenderer, "This module has no settings.", x + 14, ry + 2, DIM, false);

        int ky = y + mh - 56;
        ctx.fill(x + 10, ky - 6, x + mw - 10, ky - 5, EDGE);
        ctx.drawText(textRenderer, "Keybind", x + 14, ky + 6, SILVER, false);
        String kl = modal == listening ? "press a key..." : KeybindManager.keyName(modal.getKey());
        final Module mm = modal;
        button(ctx, x + mw - 14 - 110, ky, 110, 20, kl, mx, my, a1, () -> listening = mm);
        button(ctx, x + mw - 14 - 70, y + mh - 28, 70, 20, "Close", mx, my, a1, () -> modal = null);
    }

    // ---------------------------------------------------------------- settings

    private int settingHeight(Setting<?> s) {
        if (s.hidden) return 0;
        return s instanceof Setting.Num ? 28 : 20;
    }

    private int drawSetting(DrawContext ctx, Setting<?> s, int x, int y, int w, boolean clipped, int a1, int a2) {
        if (s.hidden) return 0;
        if (s instanceof Setting.Bool b) {
            ctx.drawText(textRenderer, b.name, x, y + 6, SILVER, false);
            boolean on = b.get();
            int tx = x + w - 30;
            Gfx.rrect(ctx, tx, y + 4, 28, 12, 6, on ? a1 : OFF);
            Gfx.rrect(ctx, on ? tx + 17 : tx + 1, y + 5, 10, 10, 5, on ? WHITE : SILVER);
            hits.add(new Hit(x, y, w, 20, clipped, btn -> { if (btn == 0) b.set(!b.get()); }, null));
            return 20;
        }
        if (s instanceof Setting.Num n) {
            String val = n.step >= 1 ? String.valueOf(Math.round(n.get())) : String.format(Locale.ROOT, "%.2f", n.get());
            ctx.drawText(textRenderer, n.name, x, y + 3, SILVER, false);
            ctx.drawText(textRenderer, val, x + w - textRenderer.getWidth(val), y + 3, a2, false);
            int bx = x, bw = w, by = y + 18;
            double frac = (n.get() - n.min) / (n.max - n.min);
            int fill = (int) (bw * frac);
            Gfx.rrect(ctx, bx, by, bw, 4, 2, OFF);
            Gfx.rrect(ctx, bx, by, Math.max(4, fill), 4, 2, a2);
            Gfx.rrect(ctx, bx + fill - 3, by - 2, 7, 8, 3, WHITE);
            DoubleConsumer set = mouse -> {
                double f = Math.max(0, Math.min(1, (mouse - bx) / bw));
                n.set(n.min + f * (n.max - n.min));
            };
            hits.add(new Hit(bx - 3, y + 12, bw + 6, 16, clipped, btn -> { if (btn == 0) set.accept(lastMouseX); }, set));
            return 28;
        }
        if (s instanceof Setting.Mode md) {
            ctx.drawText(textRenderer, md.name, x, y + 6, SILVER, false);
            int bw = 90;
            Gfx.rrectBorder(ctx, x + w - bw, y + 1, bw, 18, 6, 0xFF0E0E16, a1);
            String val = md.get();
            ctx.drawText(textRenderer, val, x + w - bw + (bw - textRenderer.getWidth(val)) / 2, y + 6, a2, false);
            hits.add(new Hit(x + w - bw, y + 1, bw, 18, clipped, btn -> { if (btn == 0) md.cycle(); }, null));
            return 20;
        }
        return 0;
    }

    private List<Module> visibleModules() {
        List<Module> out = new ArrayList<>();
        String q = search.toLowerCase(Locale.ROOT);
        for (Module m : N55Client.modules().all()) {
            if (m == owner) continue;
            if (search.isEmpty() ? m.getCategory() == selected : m.getName().toLowerCase(Locale.ROOT).contains(q)) out.add(m);
        }
        return out;
    }

    // ---------------------------------------------------------------- profiles

    private void newProfile() {
        ConfigManager cfg = N55Client.config();
        List<String> names = cfg.listProfiles();
        int n = 1;
        while (names.contains("profile-" + n)) n++;
        cfg.createProfile("profile-" + n);
    }

    // ------------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int btn = click.button();
        lastMouseX = mx;
        Module wasListening = listening;
        listening = null;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!h.contains(mx, my)) continue;
            if (h.clipped() && (my < contentY || my >= contentY + contentH)) continue;
            h.onClick().accept(btn);
            if (h.onDrag() != null && btn == 0) dragging = h;
            return true;
        }
        if (modal != null) modal = null;
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragging != null && dragging.onDrag() != null) {
            dragging.onDrag().accept(click.x());
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (modal == null) scroll = Math.max(0, scroll - (int) (verticalAmount * 22));
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (listening != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                // cancel
            } else if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) {
                listening.setKey(-1);
            } else {
                listening.setKey(key);
            }
            listening = null;
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (modal != null) modal = null; else close();
            return true;
        }
        if (key == owner.getKey() && key >= GLFW.GLFW_KEY_LEFT_SHIFT) { close(); return true; }
        if (key == GLFW.GLFW_KEY_BACKSPACE && tab == Tab.MODULES && modal == null && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            scroll = 0;
        }
        return true;
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (tab != Tab.MODULES || modal != null) return true;
        int cp = input.codepoint();
        if (Character.isISOControl(cp) || search.length() >= 24) return true;
        search += new String(Character.toChars(cp));
        scroll = 0;
        return true;
    }

    // ----------------------------------------------------------------- drawing

    private void button(DrawContext ctx, int x, int y, int w, int h, String label, int mx, int my, int accent, Runnable action) {
        drawButton(ctx, x, y, w, h, label, mx, my, accent);
        hits.add(new Hit(x, y, w, h, false, b -> { if (b == 0) action.run(); }, null));
    }

    private void clippedButton(DrawContext ctx, int x, int y, int w, int h, String label, int mx, int my, int accent, Runnable action) {
        drawButton(ctx, x, y, w, h, label, mx, my, accent);
        hits.add(new Hit(x, y, w, h, true, b -> { if (b == 0) action.run(); }, null));
    }

    private void drawButton(DrawContext ctx, int x, int y, int w, int h, String label, int mx, int my, int accent) {
        boolean hov = mx >= x && mx < x + w && my >= y && my < y + h;
        Gfx.rrectBorder(ctx, x, y, w, h, 6, hov ? 0xFF1E1A30 : 0xFF14141F, hov ? accent : 0xFF34344A);
        ctx.drawText(textRenderer, label, x + (w - textRenderer.getWidth(label)) / 2, y + (h - 8) / 2, SILVER, false);
    }
}
