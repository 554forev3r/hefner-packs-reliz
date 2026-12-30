package texmenu;

import java.nio.file.Files;
import java.nio.file.Path;
import java.io.Reader;
import java.io.Writer;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

final class UiSettings {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("hefner-ui.properties");
    static int opacity = 80, size = 100, snow = 100, radius = 12, theme = 0;
    static boolean glow = true, classic = false, secretTotem = false;
    static int weatherCity = 1;
    static final String[] THEMES = {"Фиолетовая", "Голубая", "Красная", "Белая"};
    static final int[] COLORS = {0xFFB347FF, 0xFF39B8FF, 0xFFFF506D, 0xFFE1F3FF};

    static {
        Properties p = new Properties();
        if (Files.isRegularFile(FILE)) {
            try (Reader in = Files.newBufferedReader(FILE)) {
                p.load(in);
                opacity = number(p, "opacity", 80, 50, 100);
                size = number(p, "size", 100, 75, 120);
                snow = number(p, "snow", 100, 0, 100);
                radius = number(p, "radius", 12, 0, 20);
                theme = number(p, "theme", 0, 0, THEMES.length - 1);
                glow = Boolean.parseBoolean(p.getProperty("glow", "true"));
                classic = Boolean.parseBoolean(p.getProperty("classic", "false"));
                secretTotem = Boolean.parseBoolean(p.getProperty("secretTotem", "false"));
                weatherCity = number(p, "weatherCity", 1, 0, WeatherService.CITIES.length - 1);
            } catch (Exception e) { e.printStackTrace(); }
        }
    }

    private static int number(Properties p, String key, int fallback, int min, int max) {
        try { return Math.max(min, Math.min(max, Integer.parseInt(p.getProperty(key, "" + fallback)))); }
        catch (NumberFormatException e) { return fallback; }
    }

    static void reset() {
        opacity = 80; size = 100; snow = 100; radius = 12; theme = 0; glow = true; classic = false; weatherCity = 1;
    }

    static boolean save() {
        Properties p = new Properties();
        p.setProperty("opacity", "" + opacity);
        p.setProperty("size", "" + size);
        p.setProperty("snow", "" + snow);
        p.setProperty("radius", "" + radius);
        p.setProperty("theme", "" + theme);
        p.setProperty("glow", "" + glow);
        p.setProperty("classic", "" + classic);
        p.setProperty("secretTotem", "" + secretTotem);
        p.setProperty("weatherCity", "" + weatherCity);
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer out = Files.newBufferedWriter(FILE)) { p.store(out, "Hefner packs UI"); }
            return true;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }
}
