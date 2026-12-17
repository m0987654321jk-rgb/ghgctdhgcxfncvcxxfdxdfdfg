package dev.sakura;

import dev.sakura.Config.Feature;
import dev.sakura.Config.Panel;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

public final class Hud {
    static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET};
    static double speed;
    static boolean hidden;
    private static long markerUntil;
    private static final ArrayDeque<Long> CLICKS = new ArrayDeque<>();
    private static final long START = System.currentTimeMillis();
    private static final int BACK = 0x90120A16, TEXT = 0xFFFFF3F8;
    private static String message = "";
    private static long messageUntil, comboUntil;
    private static int combo;
    private static float reach;

    static void click() {
        CLICKS.add(System.currentTimeMillis());
    }

    static void hit(float distance) {
        long now = System.currentTimeMillis();
        combo = now < comboUntil ? combo + 1 : 1;
        comboUntil = now + 2000;
        reach = distance;
        markerUntil = now + 200;
    }

    static void notice(String text) {
        message = text;
        messageUntil = System.currentTimeMillis() + 3000;
    }

    static void draw(GuiGraphics g) {
        Minecraft client = Minecraft.getInstance();
        if (hidden || client.player == null || client.level == null) return;
        int w = g.guiWidth(), h = g.guiHeight(), accent = Config.accent();
        long now = System.currentTimeMillis();
        while (!CLICKS.isEmpty() && now - CLICKS.peek() > 1000) CLICKS.poll();

        screenEffects(g, client, w, h, accent, now);
        if (Feature.WATERMARK.on) tag(g, client, "✿ Sakura Launcher", 4, 3, accent);
        panels(g, client, false);

        if (Feature.COMPASS.on) {
            String[] names = {"Ю", "ЮЗ", "З", "СЗ", "С", "СВ", "В", "ЮВ"};
            float yaw = ((client.player.getYRot() % 360) + 360) % 360;
            g.fill(w / 2 - 90, 24, w / 2 + 90, 36, BACK);
            g.fill(w / 2, 22, w / 2 + 1, 38, accent);
            for (int i = 0; i < 8; i++) {
                float diff = ((i * 45 - yaw + 540) % 360) - 180;
                if (Math.abs(diff) < 80) {
                    g.drawString(client.font, names[i], w / 2 + (int) diff - client.font.width(names[i]) / 2, 26, TEXT);
                }
            }
        }

        if (Feature.TARGET.on && client.hitResult instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity target) {
            int x = w / 2 + 14, y = h / 2 + 10;
            float part = Math.max(0, Math.min(1, target.getHealth() / target.getMaxHealth()));
            g.fill(x, y, x + 112, y + 30, BACK);
            g.fill(x, y, x + 2, y + 30, accent);
            g.drawString(client.font, target.getName().getString(), x + 7, y + 4, TEXT);
            g.drawString(client.font, String.format("%.1f HP", target.getHealth()), x + 7, y + 14, accent);
            g.fill(x + 7, y + 24, x + 105, y + 27, 0xFF4A2A52);
            g.fill(x + 7, y + 24, x + 7 + (int) (98 * part), y + 27, accent);
        }

        if (Feature.ARMOR.on) {
            int x = w / 2 + 96;
            for (EquipmentSlot slot : ARMOR_SLOTS) {
                ItemStack stack = client.player.getItemBySlot(slot);
                if (stack.isEmpty()) continue;
                g.renderItem(stack, x + 2, h - 18);
                g.renderItemDecorations(client.font, stack, x + 2, h - 18);
                if (stack.isDamageableItem()) {
                    int percent = 100 * (stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage();
                    String label = Integer.toString(percent);
                    g.drawString(client.font, label, x + 10 - client.font.width(label) / 2, h - 28,
                            percent > 50 ? 0xFF8FF0A0 : percent > 20 ? 0xFFFFD166 : 0xFFFF6B6B);
                }
                x += 20;
            }
        }

        if (Feature.COMBO.on && combo > 1 && now < comboUntil) {
            center(g, client, "Комбо x" + combo, w / 2, h / 2 - 28, accent);
        }
        if (Feature.REACH.on && now < comboUntil) {
            center(g, client, String.format("%.2f м", reach), w / 2, h / 2 - 16, TEXT);
        }
        if (Feature.COOLDOWNS.on) {
            int row = h / 2 + 50;
            for (ItemStack stack : new ItemStack[] {new ItemStack(Items.ENDER_PEARL),
                    new ItemStack(Items.CHORUS_FRUIT), new ItemStack(Items.SHIELD),
                    new ItemStack(Items.GOLDEN_APPLE)}) {
                float left = client.player.getCooldowns().getCooldownPercent(stack.getItem(), 0f);
                if (left <= 0) continue;
                g.renderItem(stack, w / 2 - 38, row);
                g.fill(w / 2 - 18, row + 6, w / 2 + 38, row + 10, BACK);
                g.fill(w / 2 - 18, row + 6, w / 2 - 18 + (int) (56 * left), row + 10, accent);
                row += 18;
            }
        }
        if (Feature.NOTIFY.on && now < messageUntil) {
            tag(g, client, message, w / 2 - client.font.width(message) / 2 - 6, 44, TEXT);
        }
        if (Feature.MARKER.on && now < markerUntil) {
            for (int i = 3; i < 8; i++) {
                for (int dx : new int[] {-i, i}) {
                    for (int dy : new int[] {-i, i}) g.fill(w / 2 + dx, h / 2 + dy, w / 2 + dx + 1, h / 2 + dy + 1, TEXT);
                }
            }
        }
        if (Feature.BOW.on && client.player.isUsingItem() && client.player.getUseItem().is(Items.BOW)) {
            float charge = Math.min(1f, client.player.getTicksUsingItem() / 20f);
            g.fill(w / 2 - 30, h / 2 + 14, w / 2 + 30, h / 2 + 18, BACK);
            g.fill(w / 2 - 30, h / 2 + 14, w / 2 - 30 + (int) (60 * charge), h / 2 + 18, charge >= 1f ? 0xFF8FF0A0 : accent);
        }

        if (Feature.CROSSHAIR.on) {
            for (int i = 0; i < 5; i++) {
                double a = Math.PI * 2 * i / 5 + now / 900.0;
                int px = w / 2 + (int) Math.round(Math.cos(a) * 9), py = h / 2 + (int) Math.round(Math.sin(a) * 9);
                g.fill(px - 1, py - 1, px + 2, py + 2, accent);
            }
        }
    }

    private static void screenEffects(GuiGraphics g, Minecraft client, int w, int h, int accent, long now) {
        if (Feature.TINT.on) g.fill(0, 0, w, h, (accent & 0x00FFFFFF) | 0x18000000);
        if (Feature.PETALS.on) petals(g, w, h, 14);
        if (Feature.CINEMA.on) {
            g.fill(0, 0, w, h / 12, 0xFF000000);
            g.fill(0, h - h / 12, w, h, 0xFF000000);
        }
        if (Feature.LOWHP.on && client.player.getHealth() <= 8 && !client.player.isCreative()) {
            int alpha = 50 + (int) (40 * Math.sin(now / 200.0));
            for (int i = 0; i < 5; i++) {
                int color = (alpha * (5 - i) / 5 << 24) | 0xFF3355;
                g.fill(i * 5, 0, i * 5 + 5, h, color);
                g.fill(w - i * 5 - 5, 0, w - i * 5, h, color);
            }
        }
    }

    /** Окна HUD. В редакторе (editing) показываются все включённые и всегда с заголовком. */
    static void panels(GuiGraphics g, Minecraft client, boolean editing) {
        int w = g.guiWidth(), h = g.guiHeight(), accent = Config.accent();
        for (Panel p : Panel.values()) {
            p.width = 0;
            if (!p.feature.on) continue;
            List<String> lines = new ArrayList<>();
            int bodyWidth = 0, bodyHeight = 0;
            switch (p) {
                case INFO -> info(client, lines);
                case LIST -> {
                    for (Feature f : Feature.values()) if (f.on && lines.size() < 12) lines.add(f.title);
                }
                case NEAR -> near(client, lines);
                case POTIONS -> potions(client, lines);
                case KEYS -> { bodyWidth = 64; bodyHeight = 62; }
                case INVENTORY -> { bodyWidth = 164; bodyHeight = 56; }
                case COUNTER -> { bodyWidth = 112; bodyHeight = 20; }
            }
            if (!lines.isEmpty()) {
                for (String line : lines) bodyWidth = Math.max(bodyWidth, client.font.width(line) + 8);
                bodyHeight = lines.size() * 10 + 2;
            }
            boolean header = editing || Feature.HEADERS.on || p.collapsed;
            boolean empty = bodyHeight == 0;
            if (empty && !editing) continue;
            int titleWidth = client.font.width(p.title) + 24;
            p.width = header ? Math.max(bodyWidth, titleWidth) : bodyWidth;
            p.height = (header ? 12 : 0) + (p.collapsed ? 0 : bodyHeight);
            p.x = Math.round(Math.max(0, Math.min(1, p.fx)) * (w - p.width));
            p.y = Math.round(Math.max(0, Math.min(1, p.fy)) * (h - p.height));
            int y = p.y;
            if (header) {
                g.fill(p.x, y, p.x + p.width, y + 12, 0xC02D1A38);
                g.fill(p.x, y, p.x + 2, y + 12, accent);
                g.drawString(client.font, p.title, p.x + 6, y + 2, accent);
                g.drawString(client.font, p.collapsed ? "+" : "-", p.x + p.width - 10, y + 2, TEXT);
                y += 12;
            }
            if (p.collapsed || empty) continue;
            g.fill(p.x, y, p.x + p.width, y + bodyHeight, BACK);
            for (int i = 0; i < lines.size(); i++) {
                g.drawString(client.font, lines.get(i), p.x + 4, y + 2 + i * 10, TEXT);
            }
            if (p == Panel.KEYS) keys(g, client, p.x, y + 1);
            if (p == Panel.INVENTORY) inventory(g, client, p.x + 1, y + 1);
            if (p == Panel.COUNTER) counter(g, client, p.x + 2, y + 2);
        }
    }

    private static void info(Minecraft client, List<String> lines) {
        var info = client.getConnection() == null ? null
                : client.getConnection().getPlayerInfo(client.player.getUUID());
        lines.add("FPS " + client.getFps() + (info == null ? "" : "  Пинг " + info.getLatency()));
        lines.add("XYZ " + client.player.blockPosition().getX() + " "
                + client.player.blockPosition().getY() + " " + client.player.blockPosition().getZ());
        lines.add(String.format("CPS %d  %.1f б/с", CLICKS.size(), speed));
        long s = (System.currentTimeMillis() - START) / 1000;
        lines.add(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
                + String.format("  в игре %d:%02d", s / 3600, s / 60 % 60));
    }

    private static void near(Minecraft client, List<String> lines) {
        for (var other : client.level.players()) {
            if (other == client.player || other.isInvisible() || other.isCrouching()
                    || lines.size() >= 5 || !client.player.hasLineOfSight(other)) continue;
            float distance = client.player.distanceTo(other);
            if (distance <= 48) lines.add(String.format("%s %.0f м", other.getName().getString(), distance));
        }
    }

    private static void potions(Minecraft client, List<String> lines) {
        for (MobEffectInstance effect : client.player.getActiveEffects()) {
            String time = effect.isInfiniteDuration() ? "∞"
                    : String.format("%d:%02d", effect.getDuration() / 1200, effect.getDuration() / 20 % 60);
            lines.add(effect.getEffect().value().getDisplayName().getString()
                    + " " + (effect.getAmplifier() + 1) + "  " + time);
        }
    }

    private static void keys(GuiGraphics g, Minecraft client, int x, int y) {
        key(g, client, client.options.keyUp, "W", x + 22, y, 20);
        key(g, client, client.options.keyLeft, "A", x, y + 16, 20);
        key(g, client, client.options.keyDown, "S", x + 22, y + 16, 20);
        key(g, client, client.options.keyRight, "D", x + 44, y + 16, 20);
        key(g, client, client.options.keyAttack, "ЛКМ", x, y + 32, 31);
        key(g, client, client.options.keyUse, "ПКМ", x + 33, y + 32, 31);
        key(g, client, client.options.keyJump, "___", x, y + 48, 64);
    }

    private static void key(GuiGraphics g, Minecraft client, KeyMapping key, String label,
                            int x, int y, int width) {
        boolean down = key.isDown();
        g.fill(x, y, x + width, y + 14, down ? Config.accent() : BACK);
        g.drawString(client.font, label, x + (width - client.font.width(label)) / 2, y + 3,
                down ? 0xFF2A0B1A : TEXT);
    }

    private static void inventory(GuiGraphics g, Minecraft client, int x, int y) {
        for (int i = 0; i < 27; i++) {
            ItemStack stack = client.player.getInventory().getItem(i + 9);
            if (stack.isEmpty()) continue;
            int ix = x + i % 9 * 18, iy = y + i / 9 * 18;
            g.renderItem(stack, ix, iy);
            g.renderItemDecorations(client.font, stack, ix, iy);
        }
    }

    private static void counter(GuiGraphics g, Minecraft client, int x, int y) {
        Item[] items = {Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.ARROW};
        for (Item type : items) {
            int count = 0;
            for (int i = 0; i < client.player.getInventory().getContainerSize(); i++) {
                ItemStack stack = client.player.getInventory().getItem(i);
                if (stack.is(type)) count += stack.getCount();
            }
            g.renderItem(new ItemStack(type), x, y);
            g.drawString(client.font, Integer.toString(count), x + 16, y + 8, TEXT);
            x += 28;
        }
    }

    static void petals(GuiGraphics g, int w, int h, int count) {
        long time = System.currentTimeMillis();
        int color = (Config.accent() & 0x00FFFFFF) | 0x99000000;
        for (int i = 0; i < count; i++) {
            int y = (int) ((time / (30 + i % 5 * 8) + i * 97L) % h);
            int x = (int) Math.floorMod(i * 137L - time / 90, (long) w);
            g.fill(x, y, x + 3, y + 2, color);
            g.fill(x + 1, y + 2, x + 4, y + 3, color);
        }
    }

    private static void center(GuiGraphics g, Minecraft client, String text, int x, int y, int color) {
        g.drawString(client.font, text, x - client.font.width(text) / 2, y, color);
    }

    private static void tag(GuiGraphics g, Minecraft client, String text, int x, int y, int color) {
        g.fill(x, y, x + client.font.width(text) + 12, y + 13, BACK);
        g.fill(x, y, x + 2, y + 13, Config.accent());
        g.drawString(client.font, text, x + 7, y + 3, color);
    }
}
