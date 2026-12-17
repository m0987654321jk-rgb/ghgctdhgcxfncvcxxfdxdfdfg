package dev.sakura;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
    public static final String[] CATEGORIES = {"Эффекты", "Бой", "HUD", "Экран", "Стиль"};

    public enum Feature {
        JUMP(0, "Круги прыжка", true), LAND(0, "Приземление", true),
        TRAIL(0, "Трейл", false), AURA(0, "Аура", false),
        SPIRAL(0, "Спираль", false), HALO(0, "Нимб", false),
        FIREFLIES(0, "Светлячки", false), SNOW(0, "Снежинки", false),
        CRUMBS(0, "След пути", false), WINGS(0, "Крылья", false),

        HIT(1, "Эффект удара", true), HEARTS(1, "Сердечки", false),
        KILL(1, "Эффект победы", true), SOUND(1, "Звук удара", false),
        TARGET(1, "Target HUD", true), COMBO(1, "Комбо", true),
        REACH(1, "Дистанция удара", false), COOLDOWNS(1, "Перезарядки", true),
        LOWHP(1, "Мало здоровья", true), NOTIFY(1, "Уведомления", true),
        BOW(1, "Заряд лука", true), MARKER(1, "Хитмаркер", true),

        INFO(2, "Инфо-панель", true), LIST(2, "Список визуалов", false),
        NEAR(2, "Игроки на виду", true), KEYS(2, "Клавиши", true),
        INVENTORY(2, "Инвентарь", false), ARMOR(2, "Броня", true),
        POTIONS(2, "Эффекты зелий", true), COUNTER(2, "Расходники", true),
        COMPASS(2, "Компас", false), WATERMARK(2, "Логотип", true),

        CROSSHAIR(3, "Прицел-цветок", false), PETALS(3, "Лепестки", false),
        TINT(3, "Цветной фильтр", false), CINEMA(3, "Кино-полосы", false),
        BRIGHT(3, "Макс. яркость", false), ZOOM(3, "Зум на C", true),

        RAINBOW(4, "Радуга", false), HEADERS(4, "Заголовки окон", true),
        SMART(4, "Не мешать обзору", true);

        public final int category;
        public final String title;
        public boolean on;

        Feature(int category, String title, boolean on) {
            this.category = category;
            this.title = title;
            this.on = on;
        }
    }

    /** Перетаскиваемое окно HUD. fx, fy — положение в долях свободного места на экране. */
    public enum Panel {
        INFO("Инфо", Feature.INFO, 0f, 0.05f), LIST("Визуалы", Feature.LIST, 1f, 0f),
        NEAR("Рядом", Feature.NEAR, 0f, 0.45f), KEYS("Клавиши", Feature.KEYS, 1f, 0.82f),
        INVENTORY("Инвентарь", Feature.INVENTORY, 0f, 0.75f), POTIONS("Зелья", Feature.POTIONS, 0.7f, 0.05f),
        COUNTER("Расходники", Feature.COUNTER, 0.22f, 0.9f);

        public final String title;
        public final Feature feature;
        public float fx, fy;
        public boolean collapsed;
        public int x, y, width, height;

        Panel(String title, Feature feature, float fx, float fy) {
            this.title = title;
            this.feature = feature;
            this.fx = fx;
            this.fy = fy;
        }
    }

    public static final String[] THEMES = {"Сакура", "Лаванда", "Мята", "Закат", "Лёд"};
    private static final int[] COLORS = {0xFFFF9EC4, 0xFFC9A0FF, 0xFF8FF0C4, 0xFFFFA36B, 0xFF9ED8FF};
    public static final String[] STYLES = {"Сакура", "Звёзды", "Сердца", "Ноты", "Искры"};
    public static final String[] AMOUNTS = {"мало", "средне", "много"};
    public static int theme, style, amount = 1;
    public static final int[] windowX = {-1, -1, -1, -1, -1, -1}, windowY = {-1, -1, -1, -1, -1, -1};
    public static final boolean[] windowMin = new boolean[6];
    public static final String[] commands = {"home", "spawn", "", ""};

    public static int accent() {
        if (Feature.RAINBOW.on) {
            float hue = (System.currentTimeMillis() % 4000) / 4000f;
            return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.55f, 1f);
        }
        return COLORS[theme];
    }

    public static String export() {
        StringBuilder bits = new StringBuilder();
        for (Feature f : Feature.values()) bits.append(f.on ? '1' : '0');
        return "SAKURA2:" + theme + ":" + style + ":" + amount + ":" + bits;
    }

    public static boolean apply(String code) {
        String[] parts = code.trim().split(":");
        Feature[] all = Feature.values();
        if (parts.length != 5 || !parts[0].equals("SAKURA2") || !parts[1].matches("[0-4]")
                || !parts[2].matches("[0-4]") || !parts[3].matches("[0-2]")
                || !parts[4].matches("[01]{" + all.length + "}")) return false;
        theme = Integer.parseInt(parts[1]);
        style = Integer.parseInt(parts[2]);
        amount = Integer.parseInt(parts[3]);
        for (int i = 0; i < all.length; i++) all[i].on = parts[4].charAt(i) == '1';
        save();
        return true;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("sakuravisuals.properties");
    }

    private static int number(Properties p, String key, int fallback, int size) {
        return Math.floorMod(Integer.parseInt(p.getProperty(key, Integer.toString(fallback))), size);
    }

    public static void load() {
        if (!Files.exists(file())) return;
        Properties p = new Properties();
        try (Reader reader = Files.newBufferedReader(file())) {
            p.load(reader);
            for (Feature f : Feature.values()) {
                f.on = Boolean.parseBoolean(p.getProperty(f.name(), Boolean.toString(f.on)));
            }
            theme = number(p, "theme", 0, THEMES.length);
            style = number(p, "style", 0, STYLES.length);
            amount = number(p, "amount", 1, AMOUNTS.length);
            for (int i = 0; i < 6; i++) {
                windowX[i] = Integer.parseInt(p.getProperty("window." + i + ".x", "-1"));
                windowY[i] = Integer.parseInt(p.getProperty("window." + i + ".y", "-1"));
                windowMin[i] = Boolean.parseBoolean(p.getProperty("window." + i + ".min", "false"));
            }
            for (int i = 0; i < commands.length; i++) commands[i] = p.getProperty("command." + i, commands[i]);
            for (Panel panel : Panel.values()) {
                String key = "panel." + panel.name();
                panel.fx = Float.parseFloat(p.getProperty(key + ".x", Float.toString(panel.fx)));
                panel.fy = Float.parseFloat(p.getProperty(key + ".y", Float.toString(panel.fy)));
                panel.collapsed = Boolean.parseBoolean(p.getProperty(key + ".min", "false"));
            }
        } catch (IOException | NumberFormatException e) {
            System.err.println("[Sakura] не удалось прочитать настройки: " + e);
        }
    }

    public static void save() {
        Properties p = new Properties();
        for (Feature f : Feature.values()) p.setProperty(f.name(), Boolean.toString(f.on));
        p.setProperty("theme", Integer.toString(theme));
        p.setProperty("style", Integer.toString(style));
        p.setProperty("amount", Integer.toString(amount));
        for (int i = 0; i < 6; i++) {
            p.setProperty("window." + i + ".x", Integer.toString(windowX[i]));
            p.setProperty("window." + i + ".y", Integer.toString(windowY[i]));
            p.setProperty("window." + i + ".min", Boolean.toString(windowMin[i]));
        }
        for (int i = 0; i < commands.length; i++) p.setProperty("command." + i, commands[i]);
        for (Panel panel : Panel.values()) {
            String key = "panel." + panel.name();
            p.setProperty(key + ".x", Float.toString(panel.fx));
            p.setProperty(key + ".y", Float.toString(panel.fy));
            p.setProperty(key + ".min", Boolean.toString(panel.collapsed));
        }
        try (Writer writer = Files.newBufferedWriter(file())) {
            p.store(writer, "Sakura Visuals");
        } catch (IOException e) {
            System.err.println("[Sakura] не удалось сохранить настройки: " + e);
        }
    }
}
