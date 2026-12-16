package dev.sakura;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import java.util.LinkedHashMap;
import java.util.Map;

public class SakuraVisuals implements ClientModInitializer {
    static final Map<String, Boolean> ON = new LinkedHashMap<>();
    static {
        ON.put("Круги прыжка", true);
        ON.put("Лепестки на экране", true);
        ON.put("Инфо HUD", true);
        ON.put("Аура сакуры", false);
    }

    private boolean wasOnGround;
    private int ticks;

    @Override
    public void onInitializeClient() {
        KeyMapping menu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "Меню Sakura", InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("sakuravisuals", "main"))));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.consumeClick()) {
                client.gui.setScreen(new SakuraScreen());
            }
            tick(client);
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("sakuravisuals", "hud"),
                (g, delta) -> drawHud(g));
    }

    private void tick(Minecraft client) {
        if (client.player == null || client.level == null) return;
        ticks++;
        boolean onGround = client.player.onGround();
        if (ON.get("Круги прыжка") && wasOnGround && !onGround && client.player.getDeltaMovement().y > 0) {
            ring(client, 1.2, 28, 0.05);
        }
        if (ON.get("Аура сакуры") && ticks % 4 == 0) {
            ring(client, 0.8, 3, 1.6);
        }
        wasOnGround = onGround;
    }

    private void ring(Minecraft client, double radius, int count, double height) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count + ticks * 0.1;
            client.level.addParticle(ParticleTypes.CHERRY_LEAVES,
                    client.player.getX() + Math.cos(angle) * radius,
                    client.player.getY() + height,
                    client.player.getZ() + Math.sin(angle) * radius,
                    0, 0, 0);
        }
    }

    private static void drawHud(GuiGraphicsExtractor g) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;
        if (ON.get("Лепестки на экране")) {
            long time = System.currentTimeMillis();
            int w = g.guiWidth(), h = g.guiHeight();
            for (int i = 0; i < 18; i++) {
                int y = (int) ((time / (30 + i % 5 * 8) + i * 97L) % h);
                int x = (int) Math.floorMod(i * 137L - time / 90, (long) w);
                g.fill(x, y, x + 3, y + 2, 0xAAFF9EC4);
                g.fill(x + 1, y + 2, x + 4, y + 3, 0xAAFFC9DD);
            }
        }
        if (ON.get("Инфо HUD")) {
            String[] lines = {
                "Sakura Visuals",
                "FPS: " + client.getFps(),
                "XYZ: " + client.player.blockPosition().getX() + " "
                        + client.player.blockPosition().getY() + " "
                        + client.player.blockPosition().getZ()
            };
            g.fill(4, 4, 124, 40, 0xB0170D1A);
            g.fill(4, 4, 6, 40, 0xFFFF9EC4);
            for (int i = 0; i < lines.length; i++) {
                g.text(client.font, lines[i], 10, 8 + i * 11, i == 0 ? 0xFFFF9EC4 : 0xFFFFF3F8);
            }
        }
    }
}
