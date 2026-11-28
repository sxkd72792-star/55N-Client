package dev.n55.client.gui;

import dev.n55.client.N55Client;
import dev.n55.client.core.Category;
import dev.n55.client.core.Config;
import dev.n55.client.core.Module;
import dev.n55.client.core.Setting;
import dev.n55.client.core.Theme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.EnumMap;
import java.util.Map;

/**
 * Meteor-style click GUI.
 * Left click: toggle / edit. Right click: expand settings. Middle click: bind a key
 * (then press a key; Backspace/Delete clears the bind). Drag headers to move panels.
 */
public class ClickGuiScreen extends Screen {
    private static final Map<Category, int[]> POS = new EnumMap<>(Category.class);
    private static final int W = 124, HEAD = 18, ROW = 16, SROW = 14;

    private boolean lDown, rDown, mDown;
    private Category dragging;
    private int dx, dy;
    private Setting.Num sliding;
    private Module binding;

    public ClickGuiScreen() {
        super(Text.literal("55N Client"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static String keyName(int key) {
        if (key < 0) return "";
        String n = GLFW.glfwGetKeyName(key, 0);
        if (n != null) return n.toUpperCase();
        if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F12) return "F" + (key - GLFW.GLFW_KEY_F1 + 1);
        return switch (key) {
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_TAB -> "TAB";
            case GLFW.GLFW_KEY_ENTER -> "ENTER";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCTRL";
            case GLFW.GLFW_KEY_LEFT_ALT -> "LALT";
            case GLFW.GLFW_KEY_UP -> "UP";
            case GLFW.GLFW_KEY_DOWN -> "DOWN";
            case GLFW.GLFW_KEY_LEFT -> "LEFT";
            case GLFW.GLFW_KEY_RIGHT -> "RIGHT";
            default -> "K" + key;
        };
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        Theme t = Theme.current;
        ctx.fill(0, 0, width, height, 0x99000000);
        Gfx.logo(ctx, 10, 8, 2, t.accent(), t.accent2());
        Gfx.text(ctx, "Left: toggle  |  Right: settings  |  Middle: bind key  |  Right Shift: close",
                10, 26, Gfx.alpha(t.text(), 0.6f));

        long win = client.getWindow().getHandle();
        boolean l = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        boolean mid = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_MIDDLE) == GLFW.GLFW_PRESS;
        boolean lPress = l && !lDown, rPress = r && !rDown, mPress = mid && !mDown;
        lDown = l;
        rDown = r;
        mDown = mid;
        if (!l) {
            dragging = null;
            sliding = null;
        }

        if (binding != null) {
            for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
                if (k == GLFW.GLFW_KEY_RIGHT_SHIFT) continue;
                if (GLFW.glfwGetKey(win, k) != GLFW.GLFW_PRESS) continue;
                if (k == GLFW.GLFW_KEY_BACKSPACE || k == GLFW.GLFW_KEY_DELETE) binding.key = -1;
                else if (k != GLFW.GLFW_KEY_ESCAPE) binding.key = k;
                binding.keyDown = true; // don't toggle immediately
                binding = null;
                Config.save();
                break;
            }
        }

        Module hovered = null;
        for (Category cat : Category.values()) {
            int[] p = POS.computeIfAbsent(cat, k -> new int[]{10 + k.ordinal() * (W + 6), 44});
            if (lPress && Gfx.in(mx, my, p[0], p[1], W, HEAD) && dragging == null) {
                dragging = cat;
                dx = mx - p[0];
                dy = my - p[1];
            }
            if (dragging == cat && l) {
                p[0] = mx - dx;
                p[1] = my - dy;
            }
            int x = p[0], y = p[1];
            ctx.fill(x, y, x + W, y + HEAD, t.panel());
            ctx.fill(x, y + HEAD - 1, x + W, y + HEAD, t.accent());
            Gfx.text(ctx, cat.label, x + 6, y + 5, t.accent());

            int cy = y + HEAD;
            for (Module m : N55Client.MODULES.in(cat)) {
                boolean over = Gfx.in(mx, my, x, cy, W, ROW);
                boolean on = m.toggleable() && m.isEnabled();
                m.anim += ((on ? 1f : 0f) - m.anim) * 0.25f;

                int bg = Gfx.lerp(t.panel(), t.accent(), 0.22f * m.anim);
                if (over) bg = Gfx.lerp(bg, 0xFFFFFFFF, 0.08f);
                ctx.fill(x, cy, x + W, cy + ROW, bg);
                ctx.fill(x, cy, x + 1 + (int) (2 * m.anim), cy + ROW, Gfx.alpha(t.accent(), m.anim));
                Gfx.text(ctx, m.name, x + 7, cy + 4, Gfx.lerp(Gfx.alpha(t.text(), 0.6f), t.text(), m.anim));

                String right = binding == m ? "..." : m.key >= 0 ? "[" + keyName(m.key) + "]"
                        : m.getSettings().isEmpty() ? "" : (m.expanded ? "-" : "+");
                if (!right.isEmpty()) {
                    Gfx.text(ctx, right, x + W - Gfx.width(right) - 5, cy + 4, Gfx.alpha(t.text(), 0.5f));
                }

                if (over) {
                    hovered = m;
                    if (lPress) {
                        if (m.toggleable()) m.toggle();
                        else m.expanded = !m.expanded;
                    }
                    if (rPress && !m.getSettings().isEmpty()) m.expanded = !m.expanded;
                    if (mPress && m.toggleable()) binding = m;
                }
                cy += ROW;

                if (m.expanded) {
                    for (Setting<?> s : m.getSettings()) {
                        cy = drawSetting(ctx, t, s, x, cy, mx, my, lPress, l);
                    }
                }
            }
            ctx.fill(x, cy, x + W, cy + 1, t.accent2());
        }

        if (hovered != null) {
            String d = hovered.description;
            int w = Gfx.width(d) + 8;
            int tx = Math.min(mx + 10, width - w - 2), ty = my + 10;
            ctx.fill(tx, ty, tx + w, ty + 14, 0xF0101010);
            ctx.fill(tx, ty, tx + w, ty + 1, t.accent());
            Gfx.text(ctx, d, tx + 4, ty + 3, t.text());
        }
    }

    private int drawSetting(DrawContext ctx, Theme t, Setting<?> s, int x, int cy, int mx, int my, boolean lPress, boolean l) {
        int bg = Gfx.lerp(t.panel(), 0xFF000000, 0.25f);
        ctx.fill(x, cy, x + W, cy + SROW, bg);
        ctx.fill(x, cy, x + 1, cy + SROW, t.accent2());
        boolean over = Gfx.in(mx, my, x, cy, W, SROW);
        if (s instanceof Setting.Bool b) {
            Gfx.text(ctx, b.name, x + 8, cy + 3, t.text());
            int bx = x + W - 16;
            ctx.fill(bx, cy + 3, bx + 8, cy + 11, 0xFF303030);
            if (b.get()) ctx.fill(bx + 1, cy + 4, bx + 7, cy + 10, t.accent());
            if (over && lPress) b.toggle();
        } else if (s instanceof Setting.Num n) {
            Gfx.text(ctx, n.name, x + 8, cy + 1, t.text());
            String v = n.display();
            Gfx.text(ctx, v, x + W - Gfx.width(v) - 6, cy + 1, t.accent());
            int bx = x + 8, bw = W - 16;
            ctx.fill(bx, cy + 11, bx + bw, cy + 13, 0xFF303030);
            double frac = (n.get() - n.min) / (n.max - n.min);
            ctx.fill(bx, cy + 11, bx + (int) (bw * frac), cy + 13, t.accent());
            if (over && lPress) sliding = n;
            if (sliding == n && l) {
                double f = Math.max(0, Math.min(1, (mx - bx) / (double) bw));
                n.set(n.min + f * (n.max - n.min));
            }
        } else if (s instanceof Setting.Mode m) {
            Gfx.text(ctx, m.name + ": ", x + 8, cy + 3, t.text());
            Gfx.text(ctx, m.get(), x + 8 + Gfx.width(m.name + ": "), cy + 3, t.accent());
            if (over && lPress) m.cycle();
        }
        return cy + SROW;
    }
}
