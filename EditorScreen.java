package dev.sakura;

import dev.sakura.Config.Panel;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Редактор: тащи окно за заголовок, «-» сворачивает, «+» разворачивает. */
public class EditorScreen extends Screen {
    private Panel dragged;
    private double offsetX, offsetY;

    public EditorScreen() {
        super(Component.literal("Окна HUD"));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0x60100814);
        if (minecraft.player != null) Hud.panels(g, minecraft, true);
        String hint = "Тащи за заголовок • «-» свернуть • Esc — готово";
        g.text(font, hint, width / 2 - font.width(hint) / 2, height / 2, Config.accent());
    }

    private boolean click(double mx, double my) {
        for (Panel p : Panel.values()) {
            if (p.width == 0 || mx < p.x || mx >= p.x + p.width || my < p.y || my >= p.y + 12) continue;
            if (mx >= p.x + p.width - 14) {
                p.collapsed = !p.collapsed;
                Config.save();
            } else {
                dragged = p;
                offsetX = mx - p.x;
                offsetY = my - p.y;
            }
            return true;
        }
        return false;
    }

    private void drag(double mx, double my) {
        if (dragged == null) return;
        dragged.fx = (float) Math.max(0, Math.min(1, (mx - offsetX) / Math.max(1, width - dragged.width)));
        dragged.fy = (float) Math.max(0, Math.min(1, (my - offsetY) / Math.max(1, height - dragged.height)));
    }

    private void release() {
        if (dragged != null) Config.save();
        dragged = null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return click(event.x(), event.y()) || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        drag(event.x(), event.y());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        release();
        return super.mouseReleased(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
