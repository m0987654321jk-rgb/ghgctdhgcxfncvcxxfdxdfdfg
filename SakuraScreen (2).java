package dev.sakura;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sakura.Config.Feature;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.HumanoidArm;

/** Своё ClickGUI: окна категорий, которые можно таскать и сворачивать. */
public class SakuraScreen extends Screen {
    private static final int HEAD = 15, ROW = 13, STYLE = 4, BINDS = 5;
    private final EditBox[] boxes = new EditBox[4];
    private KeyMapping waiting;
    private int dragged = -1;
    private double offsetX, offsetY;
    private String status = "";

    public SakuraScreen() {
        super(Component.literal("Sakura Visuals"));
    }

    @Override
    protected void init() {
        for (int i = 0; i < boxes.length; i++) {
            final int index = i;
            boxes[i] = new EditBox(font, 0, 0, 118, 12, Component.literal("Команда " + (i + 1)));
            boxes[i].setMaxLength(100);
            boxes[i].setValue(Config.commands[i]);
            boxes[i].setResponder(value -> Config.commands[index] = value);
            addRenderableWidget(boxes[i]);
        }
    }

    @Override
    public void removed() {
        Config.save();
        super.removed();
    }

    private int windowWidth(int w) {
        return w == BINDS ? 187 : 92;
    }

    private int rows(int w) {
        if (w == BINDS) return 7;
        int n = w == STYLE ? 6 : 0;
        for (Feature f : Feature.values()) if (f.category == w) n++;
        return n;
    }

    private int windowHeight(int w) {
        return HEAD + (Config.windowMin[w] ? 0 : rows(w) * ROW + 3);
    }

    private int windowX(int w) {
        int x = Config.windowX[w] >= 0 ? Config.windowX[w] : 4 + (w == BINDS ? 3 : w) * 95;
        return Math.max(0, Math.min(x, width - windowWidth(w)));
    }

    private int windowY(int w) {
        int y = Config.windowY[w] >= 0 ? Config.windowY[w] : (w == BINDS ? 162 : 22);
        return Math.max(0, Math.min(y, height - HEAD));
    }

    private String styleLabel(int i) {
        return switch (i) {
            case 0 -> "Цвет: " + Config.THEMES[Config.theme];
            case 1 -> "Вид: " + Config.STYLES[Config.style];
            case 2 -> "Частиц: " + Config.AMOUNTS[Config.amount];
            case 3 -> "Рука: " + (minecraft.options.mainHand().get() == HumanoidArm.LEFT ? "левая" : "правая");
            case 4 -> "Копировать код";
            default -> "Вставить код";
        };
    }

    private void styleClick(int i) {
        if (i == 0) Config.theme = (Config.theme + 1) % Config.THEMES.length;
        if (i == 1) Config.style = (Config.style + 1) % Config.STYLES.length;
        if (i == 2) Config.amount = (Config.amount + 1) % Config.AMOUNTS.length;
        if (i == 3) {
            var hand = minecraft.options.mainHand();
            hand.set(hand.get() == HumanoidArm.LEFT ? HumanoidArm.RIGHT : HumanoidArm.LEFT);
            minecraft.options.save();
        }
        if (i == 4) {
            minecraft.keyboardHandler.setClipboard(Config.export());
            status = "Код скопирован";
        }
        if (i == 5) {
            status = Config.apply(minecraft.keyboardHandler.getClipboard()) ? "Код применён" : "В буфере нет кода";
        }
        Config.save();
    }

    private static KeyMapping bind(int row) {
        return switch (row) {
            case 0 -> Keys.menu;
            case 1 -> Keys.zoom;
            case 2 -> Keys.hideHud;
            default -> Keys.COMMANDS[row - 3];
        };
    }

    private String keyName(KeyMapping key) {
        if (waiting == key) return "> ? <";
        if (key.isUnbound()) return "нет";
        return font.plainSubstrByWidth(key.getTranslatedKeyMessage().getString(), 52);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int accent = Config.accent();
        g.fill(0, 0, width, height, 0x90100814);
        Hud.petals(g, width, height, 45);

        button(g, mouseX, mouseY, "Окна HUD", 4, 3, 70);
        g.drawString(font, "✿ SAKURA VISUALS 3.0", 82, 8, accent);
        g.drawString(font, status, 220, 8, 0xFFFFF3F8);

        for (int w = 0; w <= BINDS; w++) {
            int x = windowX(w), y = windowY(w), wide = windowWidth(w);
            boolean min = Config.windowMin[w];
            g.fill(x - 1, y - 1, x + wide + 1, y + windowHeight(w) + 1, (accent & 0x00FFFFFF) | 0x80000000);
            g.fill(x, y, x + wide, y + windowHeight(w), 0xF0170D1A);
            g.fill(x, y, x + wide, y + HEAD, 0xFF2D1A38);
            g.fill(x, y + HEAD - 1, x + wide, y + HEAD, accent);
            g.drawString(font, w == BINDS ? "Бинды" : Config.CATEGORIES[w], x + 5, y + 4, accent);
            g.drawString(font, min ? "+" : "-", x + wide - 9, y + 4, 0xFFFFF3F8);
            if (min) continue;

            int row = y + HEAD + 2;
            if (w == BINDS) {
                String[] names = {"Меню", "Зум", "Скрыть HUD"};
                for (int i = 0; i < 7; i++, row += ROW) {
                    if (i < 3) g.drawString(font, names[i], x + 5, row + 2, 0xFFFFF3F8);
                    button(g, mouseX, mouseY, keyName(bind(i)), x + 128, row, 56);
                }
                continue;
            }
            for (Feature f : Feature.values()) {
                if (f.category != w) continue;
                boolean hover = inside(mouseX, mouseY, x, row, wide, ROW);
                if (f.on) g.fill(x + 1, row, x + wide - 1, row + ROW - 1, (accent & 0x00FFFFFF) | 0x50000000);
                else if (hover) g.fill(x + 1, row, x + wide - 1, row + ROW - 1, 0xFF3A2146);
                if (f.on) g.fill(x + 1, row, x + 3, row + ROW - 1, accent);
                g.drawString(font, f.title, x + 6, row + 2, f.on ? 0xFFFFF3F8 : 0xFFA98C9F);
                row += ROW;
            }
            if (w == STYLE) {
                for (int i = 0; i < 6; i++, row += ROW) button(g, mouseX, mouseY, styleLabel(i), x + 2, row, wide - 4);
            }
        }

        for (int i = 0; i < boxes.length; i++) {
            boxes[i].visible = !Config.windowMin[BINDS];
            boxes[i].setX(windowX(BINDS) + 5);
            boxes[i].setY(windowY(BINDS) + HEAD + 2 + (3 + i) * ROW);
        }

        String ad = "✿ Скачайте Sakura Launcher — крутые визуалы ✿";
        int adWidth = font.width(ad) + 14;
        g.fill(width / 2 - adWidth / 2, height - 15, width / 2 + adWidth / 2, height - 1, 0xE02D1A38);
        g.fill(width / 2 - adWidth / 2, height - 15, width / 2 + adWidth / 2, height - 14, accent);
        g.drawString(font, ad, width / 2 - font.width(ad) / 2, height - 11, accent);
    }

    private boolean click(double mx, double my) {
        if (inside(mx, my, 4, 3, 70, 14)) {
            minecraft.setScreen(new EditorScreen());
            return true;
        }
        for (int w = BINDS; w >= 0; w--) {
            int x = windowX(w), y = windowY(w), wide = windowWidth(w);
            if (!inside(mx, my, x, y, wide, windowHeight(w))) continue;
            if (my < y + HEAD) {
                if (mx >= x + wide - 14) Config.windowMin[w] = !Config.windowMin[w];
                else {
                    dragged = w;
                    offsetX = mx - x;
                    offsetY = my - y;
                }
                return true;
            }
            int index = (int) (my - y - HEAD - 2) / ROW;
            if (w == BINDS) {
                if (index < 0 || index >= 7 || mx < x + 128) return false;
                waiting = bind(index);
                return true;
            }
            for (Feature f : Feature.values()) {
                if (f.category != w) continue;
                if (index-- == 0) {
                    f.on = !f.on;
                    Config.save();
                    return true;
                }
            }
            if (w == STYLE && index >= 0 && index < 6) styleClick(index);
            return true;
        }
        return false;
    }

    private void drag(double mx, double my) {
        if (dragged < 0) return;
        Config.windowX[dragged] = (int) Math.max(0, mx - offsetX);
        Config.windowY[dragged] = (int) Math.max(0, my - offsetY);
    }

    private void release() {
        if (dragged >= 0) Config.save();
        dragged = -1;
    }

    private boolean assign(InputConstants.Key key) {
        waiting.setKey(key);
        waiting = null;
        KeyMapping.resetMapping();
        minecraft.options.save();
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return click(mouseX, mouseY) || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        drag(mouseX, mouseY);
        return dragged >= 0 || super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        release();
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (waiting != null) {
            return assign(keyCode == InputConstants.KEY_ESCAPE ? InputConstants.UNKNOWN
                    : InputConstants.getKey(keyCode, scanCode));
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void button(GuiGraphics g, int mouseX, int mouseY, String label, int x, int y, int w) {
        g.fill(x, y, x + w, y + 12, inside(mouseX, mouseY, x, y, w, 12) ? 0xFF5A3268 : 0xFF3A2146);
        g.drawString(font, label, x + (w - font.width(label)) / 2, y + 2, 0xFFFFF3F8);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
