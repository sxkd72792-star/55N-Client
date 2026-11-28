package dev.n55.client.gui;

import dev.n55.client.N55Client;
import dev.n55.client.config.ConfigManager;
import dev.n55.client.core.Category;
import dev.n55.client.core.KeybindManager;
import dev.n55.client.core.Module;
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

/** Phase 1 ClickGUI: sidebar, search, module cards, switches, settings, keybinds, profiles. */
public final class ClickGuiScreen extends Screen {
    private static final int PURPLE = 0xFFA020F0;
    private static final int BLUE = 0xFF2E8BFF;
    private static final int SILVER = 0xFFC0C8D4;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int DIM = 0xFF7C8494;
    private static final int PANEL = 0xEE0B0B12;
    private static final int SIDEBAR = 0xFF08080D;
    private static final int CARD = 0xFF151521;
    private static final int OFF = 0xFF2A2A3A;
    private static final int HEAD = 28;

    private record Hit(int x, int y, int w, int h, boolean clipped, IntConsumer onClick, DoubleConsumer onDrag) {
        boolean contains(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private final Module owner;
    private final List<Hit> hits = new ArrayList<>();
    private Category selected = Category.RENDER;
    private String search = "";
    private Module expanded;
    private Module listening;
    private Hit dragging;
    private int scroll;
    private int contentY, contentH;
    private double lastMouseX;
    private float open;

    public ClickGuiScreen(Module owner) {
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
        open += (1f - open) * 0.2f;
        int pw = Math.min(580, width - 16), ph = Math.min(360, height - 16);
        int px = (width - pw) / 2;
        int py = (height - ph) / 2 + Math.round((1f - open) * 24);
        int side = 110;
        int cx = px + side, cw = pw - side;

        ctx.fill(0, 0, width, height, 0x99000000);
        glow(ctx, px, py, pw, ph);
        ctx.fill(px, py, px + pw, py + ph, PANEL);
        ctx.fill(px, py, px + side, py + ph, SIDEBAR);
        ctx.fill(px + side - 1, py, px + side, py + ph, 0xFF23233A);

        // logo
        drawLogo(ctx, px + 16, py + 12);
        ctx.drawText(textRenderer, "C L I E N T", px + 16, py + 38, SILVER, false);
        ctx.fill(px + 12, py + 52, px + side - 12, py + 53, 0xFF23233A);

        // categories
        int cy = py + 62;
        for (Category cat : N55Client.categories().all()) {
            boolean sel = cat == selected && search.isEmpty();
            boolean hov = mouseX >= px + 6 && mouseX < px + side - 6 && mouseY >= cy && mouseY < cy + 20;
            if (sel) {
                ctx.fill(px + 6, cy, px + side - 6, cy + 20, 0x40A020F0);
                ctx.fill(px + 6, cy, px + 8, cy + 20, BLUE);
            } else if (hov) {
                ctx.fill(px + 6, cy, px + side - 6, cy + 20, 0x20FFFFFF);
            }
            ctx.drawText(textRenderer, cat.displayName, px + 16, cy + 6, sel ? WHITE : SILVER, false);
            String count = String.valueOf(N55Client.categories().modulesOf(cat).size());
            ctx.drawText(textRenderer, count, px + side - 14 - textRenderer.getWidth(count), cy + 6, sel ? BLUE : DIM, false);
            final Category c = cat;
            hits.add(new Hit(px + 6, cy, side - 12, 20, false, b -> { selected = c; search = ""; scroll = 0; }, null));
            cy += 24;
        }

        // search box
        int sx = cx + 8, sy = py + 8, sw = cw - 16;
        ctx.fill(sx, sy, sx + sw, sy + 18, 0xFF10101A);
        border(ctx, sx, sy, sw, 18, search.isEmpty() ? 0xFF2A2A3A : BLUE);
        boolean caret = (System.currentTimeMillis() / 500) % 2 == 0;
        String shown = search.isEmpty() ? "Search modules..." : search + (caret ? "_" : "");
        ctx.drawText(textRenderer, shown, sx + 6, sy + 5, search.isEmpty() ? DIM : WHITE, false);

        // module list (clipped)
        contentY = py + 32;
        int footerH = 28;
        contentH = ph - 32 - footerH;
        List<Module> list = visibleModules();
        ctx.enableScissor(cx, contentY, cx + cw, contentY + contentH);
        int y = contentY + 6 - scroll;
        int total = 6;
        for (Module m : list) {
            boolean exp = m == expanded && hasVisible(m);
            int h = HEAD + (exp ? settingsHeight(m) + 4 : 0);
            if (y + h >= contentY && y <= contentY + contentH) drawCard(ctx, m, cx + 8, y, cw - 16, h, exp, mouseX, mouseY);
            y += h + 6;
            total += h + 6;
        }
        ctx.disableScissor();
        if (list.isEmpty()) ctx.drawText(textRenderer, "No modules found.", cx + 12, contentY + 12, DIM, false);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, total - contentH)));

        // footer: profiles
        int fy = py + ph - footerH + 4;
        ctx.fill(cx, py + ph - footerH, px + pw, py + ph - footerH + 1, 0xFF23233A);
        String prof = "Profile: " + N55Client.config().getActive();
        ctx.drawText(textRenderer, textRenderer.trimToWidth(prof, 120), cx + 8, fy + 8, SILVER, false);
        int bx = px + pw - 8;
        bx -= 34; button(ctx, bx, fy, 34, 20, "Del", mouseX, mouseY, () -> N55Client.config().deleteActiveProfile());
        bx -= 38; button(ctx, bx, fy, 34, 20, "New", mouseX, mouseY, this::newProfile);
        bx -= 44; button(ctx, bx, fy, 40, 20, "Save", mouseX, mouseY, () -> N55Client.config().save());
        bx -= 24; button(ctx, bx, fy, 20, 20, ">", mouseX, mouseY, () -> stepProfile(1));
        bx -= 24; button(ctx, bx, fy, 20, 20, "<", mouseX, mouseY, () -> stepProfile(-1));
        bx -= 52; button(ctx, bx, fy, 48, 20, "HUD", mouseX, mouseY, () -> {
            Module editor = N55Client.modules().byName("HUD Editor");
            if (editor != null) editor.setEnabled(true);
        });
    }

    private void drawCard(DrawContext ctx, Module m, int x, int y, int w, int h, boolean exp, int mx, int my) {
        m.guiAnim += ((m.isEnabled() ? 1f : 0f) - m.guiAnim) * 0.25f;
        float a = m.guiAnim;
        boolean hasSettings = hasVisible(m);

        ctx.fill(x, y, x + w, y + h, CARD);
        border(ctx, x, y, w, h, lerp(0xFF2A2A3A, PURPLE, a));
        ctx.fill(x, y, x + 3, y + h, lerp(0xFF2A2A3A, BLUE, a));

        if (hasSettings) ctx.drawText(textRenderer, exp ? "v" : ">", x + 6, y + 10, DIM, false);
        int nx = x + (hasSettings ? 16 : 8);
        ctx.drawText(textRenderer, m.getName(), nx, y + 5, WHITE, false);
        ctx.drawText(textRenderer, textRenderer.trimToWidth(m.getDescription(), w - 120), nx, y + 16, DIM, false);

        // switch
        int sx = x + w - 36, sy = y + 8;
        ctx.fill(sx, sy, sx + 28, sy + 12, lerp(OFF, PURPLE, a));
        border(ctx, sx, sy, 28, 12, lerp(0xFF3A3A50, BLUE, a));
        int kx = sx + 1 + Math.round(a * 16);
        ctx.fill(kx, sy + 1, kx + 10, sy + 11, lerp(SILVER, WHITE, a));

        // keybind label
        String label = m == listening ? "[...]" : "[" + KeybindManager.keyName(m.getKey()) + "]";
        int lx = sx - 10 - textRenderer.getWidth(label);
        ctx.drawText(textRenderer, label, lx, y + 10, m == listening ? BLUE : DIM, false);

        hits.add(new Hit(x, y, w, HEAD, true, b -> { if (hasSettings) expanded = (expanded == m) ? null : m; }, null));
        hits.add(new Hit(lx - 2, y + 4, textRenderer.getWidth(label) + 4, 20, true, b -> { if (b == 0) listening = m; }, null));
        hits.add(new Hit(sx, sy, 28, 12, true, b -> { if (b == 0) m.toggle(); }, null));

        if (exp) {
            int ry = y + HEAD + 2;
            for (Setting<?> s : m.getSettings()) ry += drawSetting(ctx, s, x, ry, w);
        }
    }

    private int drawSetting(DrawContext ctx, Setting<?> s, int x, int y, int w) {
        if (s.hidden) return 0;
        if (s instanceof Setting.Bool b) {
            ctx.drawText(textRenderer, b.name, x + 10, y + 5, SILVER, false);
            int tx = x + w - 34;
            boolean on = b.get();
            ctx.fill(tx, y + 4, tx + 24, y + 14, on ? PURPLE : OFF);
            ctx.fill(on ? tx + 14 : tx + 1, y + 5, on ? tx + 23 : tx + 10, y + 13, on ? WHITE : SILVER);
            hits.add(new Hit(x, y, w, 18, true, btn -> { if (btn == 0) b.set(!b.get()); }, null));
            return 18;
        }
        if (s instanceof Setting.Num n) {
            String val = n.step >= 1 ? String.valueOf(Math.round(n.get())) : String.format(Locale.ROOT, "%.2f", n.get());
            ctx.drawText(textRenderer, n.name, x + 10, y + 3, SILVER, false);
            ctx.drawText(textRenderer, val, x + w - 10 - textRenderer.getWidth(val), y + 3, BLUE, false);
            int bx = x + 10, bw = w - 20, by = y + 15;
            double frac = (n.get() - n.min) / (n.max - n.min);
            ctx.fill(bx, by, bx + bw, by + 4, OFF);
            ctx.fill(bx, by, bx + (int) (bw * frac), by + 4, BLUE);
            ctx.fill(bx + (int) (bw * frac) - 1, by - 2, bx + (int) (bw * frac) + 2, by + 6, WHITE);
            DoubleConsumer set = mouse -> {
                double f = Math.max(0, Math.min(1, (mouse - bx) / bw));
                n.set(n.min + f * (n.max - n.min));
            };
            hits.add(new Hit(bx - 2, y + 10, bw + 4, 14, true, btn -> { if (btn == 0) set.accept(lastMouseX); }, set));
            return 24;
        }
        if (s instanceof Setting.Mode md) {
            ctx.drawText(textRenderer, md.name, x + 10, y + 5, SILVER, false);
            String val = md.get();
            ctx.drawText(textRenderer, val, x + w - 10 - textRenderer.getWidth(val), y + 5, BLUE, false);
            hits.add(new Hit(x, y, w, 18, true, btn -> { if (btn == 0) md.cycle(); }, null));
            return 18;
        }
        return 0;
    }

    private int settingsHeight(Module m) {
        int h = 0;
        for (Setting<?> s : m.getSettings()) {
            if (s.hidden) continue;
            h += (s instanceof Setting.Num) ? 24 : 18;
        }
        return h;
    }

    private static boolean hasVisible(Module m) {
        for (Setting<?> s : m.getSettings()) if (!s.hidden) return true;
        return false;
    }

    private static final int[][] GLYPH_5 = {{1,1,1,1,1},{1,0,0,0,0},{1,1,1,1,0},{0,0,0,0,1},{0,0,0,0,1},{1,0,0,0,1},{0,1,1,1,0}};
    private static final int[][] GLYPH_N = {{1,0,0,0,1},{1,1,0,0,1},{1,0,1,0,1},{1,0,0,1,1},{1,0,0,0,1},{1,0,0,0,1},{1,0,0,0,1}};

    /** Original pixel-block "55N" logo (purple to blue gradient). */
    private void drawLogo(DrawContext ctx, int x, int y) {
        int px = 3;
        int[][][] glyphs = {GLYPH_5, GLYPH_5, GLYPH_N};
        int gx = x;
        for (int[][] g : glyphs) {
            for (int r = 0; r < g.length; r++) {
                int col = lerp(PURPLE, BLUE, r / 6f);
                for (int c = 0; c < g[r].length; c++) {
                    if (g[r][c] == 0) continue;
                    ctx.fill(gx + c * px + 1, y + r * px + 1, gx + c * px + px + 1, y + r * px + px + 1, 0x60A020F0);
                    ctx.fill(gx + c * px, y + r * px, gx + c * px + px, y + r * px + px, col);
                }
            }
            gx += 5 * px + 4;
        }
    }

    private List<Module> visibleModules() {
        if (search.isEmpty()) return N55Client.categories().modulesOf(selected);
        List<Module> out = new ArrayList<>();
        String q = search.toLowerCase(Locale.ROOT);
        for (Module m : N55Client.modules().all()) {
            if (m.getName().toLowerCase(Locale.ROOT).contains(q)) out.add(m);
        }
        return out;
    }

    // ---------------------------------------------------------------- profiles

    private void stepProfile(int dir) {
        ConfigManager cfg = N55Client.config();
        List<String> names = cfg.listProfiles();
        int i = names.indexOf(cfg.getActive());
        cfg.switchProfile(names.get(Math.floorMod(i + dir, names.size())));
    }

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
        listening = null;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!h.contains(mx, my)) continue;
            if (h.clipped() && (my < contentY || my >= contentY + contentH)) continue;
            h.onClick().accept(btn);
            if (h.onDrag() != null && btn == 0) dragging = h;
            return true;
        }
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
        scroll = Math.max(0, scroll - (int) (verticalAmount * 18));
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
        if (key == GLFW.GLFW_KEY_ESCAPE) { close(); return true; }
        if (key == owner.getKey() && key >= GLFW.GLFW_KEY_LEFT_SHIFT) { close(); return true; }
        if (key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            scroll = 0;
            return true;
        }
        return true;
    }

    @Override
    public boolean charTyped(CharInput input) {
        int cp = input.codepoint();
        if (Character.isISOControl(cp) || search.length() >= 24) return true;
        search += new String(Character.toChars(cp));
        scroll = 0;
        return true;
    }

    // ----------------------------------------------------------------- drawing

    private void button(DrawContext ctx, int x, int y, int w, int h, String label, int mx, int my, Runnable action) {
        boolean hov = mx >= x && mx < x + w && my >= y && my < y + h;
        ctx.fill(x, y, x + w, y + h, hov ? 0xFF2A2440 : 0xFF1B1B28);
        border(ctx, x, y, w, h, hov ? BLUE : 0xFF34344A);
        ctx.drawText(textRenderer, label, x + (w - textRenderer.getWidth(label)) / 2, y + (h - 8) / 2, SILVER, false);
        hits.add(new Hit(x, y, w, h, false, b -> { if (b == 0) action.run(); }, null));
    }

    private static void border(DrawContext c, int x, int y, int w, int h, int col) {
        c.fill(x, y, x + w, y + 1, col);
        c.fill(x, y + h - 1, x + w, y + h, col);
        c.fill(x, y, x + 1, y + h, col);
        c.fill(x + w - 1, y, x + w, y + h, col);
    }

    /** Purple on top/left, blue on bottom/right, fading outward. */
    private static void glow(DrawContext c, int x, int y, int w, int h) {
        for (int i = 1; i <= 5; i++) {
            int a = (0x60 >> (i - 1)) & 0xFF;
            int p = (a << 24) | 0xA020F0, b = (a << 24) | 0x2E8BFF;
            c.fill(x - i, y - i, x + w + i, y - i + 1, p);
            c.fill(x - i, y - i, x - i + 1, y + h + i, p);
            c.fill(x - i, y + h + i - 1, x + w + i, y + h + i, b);
            c.fill(x + w + i - 1, y - i, x + w + i, y + h + i, b);
        }
        border(c, x - 1, y - 1, w + 2, h + 2, PURPLE);
    }

    private static int lerp(int a, int b, float t) {
        int r = 0;
        for (int s = 24; s >= 0; s -= 8) {
            int ca = (a >> s) & 0xFF, cb = (b >> s) & 0xFF;
            r |= (ca + Math.round((cb - ca) * t)) << s;
        }
        return r;
    }
}
