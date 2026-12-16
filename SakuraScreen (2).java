package dev.sakura;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SakuraScreen extends Screen {
    public SakuraScreen() {
        super(Component.literal("Sakura Visuals"));
    }

    @Override
    protected void init() {
        int y = height / 2 - 60;
        addRenderableWidget(Button.builder(Component.literal("✿ Sakura Visuals ✿"), b -> {})
                .bounds(width / 2 - 100, y - 30, 200, 20).build()).active = false;
        for (String name : SakuraVisuals.ON.keySet()) {
            addRenderableWidget(Button.builder(label(name), button -> {
                SakuraVisuals.ON.put(name, !SakuraVisuals.ON.get(name));
                button.setMessage(label(name));
            }).bounds(width / 2 - 100, y, 200, 20).build());
            y += 24;
        }
    }

    private static Component label(String name) {
        return Component.literal(name + (SakuraVisuals.ON.get(name) ? ": §dВКЛ" : ": §7выкл"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
