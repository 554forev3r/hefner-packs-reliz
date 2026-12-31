package texmenu;

import java.nio.file.Files;
import java.nio.file.Path;
import java.io.Reader;
import java.io.Writer;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

final class UiSettings {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("hefner-ui.properties");
    static int opacity = 80, size = 100, snow = 100, radius = 12, theme = 0, fontStyle = 0, cardSize = 100;
    static boolean glow = true, classic = false, secretTotem = false;
    static final String[] THEMES = {"Фиолетовая","Голубая","Красная","Белая","Зелёная","Оранжевая","Розовая","Золотая","Бирюзовая","Лайм","Синяя","Тёмная"};
    static final String[] FONTS = {"Manrope", "Minecraft", "Noto Sans"};
    static final int[] COLORS = {0xFFB347FF,0xFF39B8FF,0xFFFF506D,0xFFE1F3FF,0xFF4BD987,0xFFFF9843,0xFFFF75C8,0xFFFFCC44,0xFF36D9C9,0xFFB3ED42,0xFF527AFF,0xFF73728B};

    static {
        Properties p = new Properties();
        if (Files.isRegularFile(FILE)) {
            try (Reader in = Files.newBufferedReader(FILE)) {
                p.load(in);
                opacity = number(p, "opacity", 80, 50, 100);
                size = number(p, "size", 100, 75, 120);
                snow = number(p, "snow", 100, 0, 100);
                cardSize = number(p, "cardSize", 100, 75, 160);
                radius = number(p, "radius", 12, 0, 20);
                theme = number(p, "theme", 0, 0, THEMES.length - 1);
                fontStyle = number(p, "fontStyle", 0, 0, FONTS.length - 1);
                glow = Boolean.parseBoolean(p.getProperty("glow", "true"));
                classic = Boolean.parseBoolean(p.getProperty("classic", "false"));
                secretTotem = Boolean.parseBoolean(p.getProperty("secretTotem", "false"));
            } catch (Exception e) { e.printStackTrace(); }
        }
    }

    private static int number(Properties p, String key, int fallback, int min, int max) {
        try { return Math.max(min, Math.min(max, Integer.parseInt(p.getProperty(key, "" + fallback)))); }
        catch (NumberFormatException e) { return fallback; }
    }

    static void reset() {
        opacity = 80; size = 100; cardSize = 100; snow = 100; radius = 12; theme = 0; fontStyle = 0; glow = true; classic = false;
    }

    static boolean save() {
        Properties p = new Properties();
        p.setProperty("opacity", "" + opacity);
        p.setProperty("size", "" + size);
        p.setProperty("cardSize", "" + cardSize);
        p.setProperty("snow", "" + snow);
        p.setProperty("radius", "" + radius);
        p.setProperty("theme", "" + theme);
        p.setProperty("fontStyle", "" + fontStyle);
        p.setProperty("glow", "" + glow);
        p.setProperty("classic", "" + classic);
        p.setProperty("secretTotem", "" + secretTotem);
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer out = Files.newBufferedWriter(FILE)) { p.store(out, "Hefner packs UI"); }
            return true;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }
}
