package dev.n55.client.hud;

import dev.n55.client.N55Client;
import dev.n55.client.core.Module;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Drag enabled HUD elements to reposition them. ESC saves and closes. */
public final class HudEditorScreen extends Screen {
    private final Module owner;
    private HudModule dragging;
    private int grabX, grabY;

    public HudEditorScreen(Module owner) {
        super(Text.literal("55N HUD Editor"));
        this.owner = owner;
    }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void removed() {
        owner.setEnabled(false);
        N55Client.config().save();
    }

    private List<HudModule> elements() {
        List<HudModule> out = new ArrayList<>();
        for (Module m : N55Client.modules().all()) {
            if (m instanceof HudModule h && h.isEnabled()) out.add(h);
        }
        return out;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x66000000);
        for (HudModule h : elements()) {
            int x = h.x(), y = h.y();
            boolean hot = h == dragging || (mouseX >= x && mouseX < x + h.width && mouseY >= y && mouseY < y + h.height);
            int c = hot ? 0xFF2E8BFF : 0xFFA020F0;
            ctx.fill(x - 1, y - 1, x + h.width + 1, y, c);
            ctx.fill(x - 1, y + h.height, x + h.width + 1, y + h.height + 1, c);
            ctx.fill(x - 1, y - 1, x, y + h.height + 1, c);
            ctx.fill(x + h.width, y - 1, x + h.width + 1, y + h.height + 1, c);
            ctx.drawText(textRenderer, h.getName(), x, y - 11, 0xFFC0C8D4, true);
        }
        String hint = "HUD Editor - drag elements, ESC to save";
        ctx.drawText(textRenderer, hint, (width - textRenderer.getWidth(hint)) / 2, height - 20, 0xFFFFFFFF, true);
        String hint2 = "Enable more elements in the ClickGUI (Render / Player / World / Client)";
        ctx.drawText(textRenderer, hint2, (width - textRenderer.getWidth(hint2)) / 2, height - 10, 0xFF7C8494, true);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        List<HudModule> list = elements();
        for (int i = list.size() - 1; i >= 0; i--) {
            HudModule h = list.get(i);
            if (mx >= h.x() && mx < h.x() + h.width && my >= h.y() && my < h.y() + h.height) {
                dragging = h;
                grabX = (int) mx - h.x();
                grabY = (int) my - h.y();
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragging == null) return false;
        int nx = (int) click.x() - grabX;
        int ny = (int) click.y() - grabY;
        nx = Math.max(0, Math.min(nx, Math.max(0, width - dragging.width)));
        ny = Math.max(0, Math.min(ny, Math.max(0, height - dragging.height)));
        dragging.setPos(nx, ny);
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null;
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
            close();
            return true;
        }
        return true;
    }
}
