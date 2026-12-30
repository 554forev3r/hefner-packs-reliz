package texmenu;

import java.io.InputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;

final class Skins {
    static final String[] SLOTS = Catalog.SLOT_KEYS;
    private static final java.util.List<java.util.List<String>> NAMES = loadNames();

    private static java.util.List<java.util.List<String>> loadNames() {
        java.util.List<java.util.List<String>> list = new java.util.ArrayList<>();
        for (int i = 0; i < SLOTS.length; i++) list.add(new java.util.ArrayList<>());
        for (String line : read("/variants/index.txt").split("\n")) {
            String[] p = line.trim().split("\\|", 3);
            if (p.length != 3) continue;
            int slot = Integer.parseInt(p[0]);
            int index = Integer.parseInt(p[1]);
            if (slot < 0 || slot >= SLOTS.length || index != list.get(slot).size())
                throw new IllegalStateException("Invalid variant index: " + line);
            list.get(slot).add(p[2]);
        }
        return list;
    }

    private static String read(String resource) {
        try (InputStream in = Skins.class.getResourceAsStream(resource)) {
            if (in == null) throw new java.io.IOException("Missing resource: " + resource);
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }

    static String name(int slot, int i) {
        return NAMES.get(slot).get(i);
    }
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("texturemenu.properties");
    private static final Properties CHOICE = new Properties();

    static {
        if (Files.exists(CONFIG)) {
            try (Reader in = Files.newBufferedReader(CONFIG)) {
                CHOICE.load(in);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    static int count(int slot) {
        return NAMES.get(slot).size() - (slot == 3 && !UiSettings.secretTotem ? 1 : 0);
    }

    /** -1 означает обычную текстуру. */
    static int chosen(int slot) {
        if (!Catalog.visibleSlot(slot)) return -1;
        try {
            int v = Integer.parseInt(CHOICE.getProperty(SLOTS[slot], "-1"));
            return v >= 0 && v < count(slot) ? v : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    static void choose(int slot, int skin) {
        if (Catalog.visibleSlot(slot) && skin >= -1 && skin < count(slot)) CHOICE.setProperty(SLOTS[slot], Integer.toString(skin));
    }

    static boolean needsRefresh() {
        for (int slot=0; slot<SLOTS.length; slot++)
            if (!Catalog.visibleSlot(slot) && !"-1".equals(CHOICE.getProperty(SLOTS[slot], "-1"))) return true;
        return false;
    }

    static void apply(Minecraft client) {
        try {
            for (int slot=0; slot<SLOTS.length; slot++)
                if (!Catalog.visibleSlot(slot)) CHOICE.remove(SLOTS[slot]);
            Files.createDirectories(CONFIG.getParent());
            try (Writer out = Files.newBufferedWriter(CONFIG)) {
                CHOICE.store(out, null);
            }
            Path pack = FabricLoader.getInstance().getGameDir().resolve("resourcepacks").resolve("texturemenu");
            Files.createDirectories(pack);
            if (Files.exists(pack.resolve("assets"))) {
                try (java.util.stream.Stream<Path> walk = Files.walk(pack.resolve("assets"))) {
                    for (Path p : walk.sorted(java.util.Comparator.reverseOrder()).toList()) Files.delete(p);
                }
            }
            Files.writeString(pack.resolve("pack.mcmeta"),
                    "{\"pack\":{\"description\":\"Hefner Packs\",\"min_format\":[75,0],\"max_format\":[75,0]}}");
            for (int slot = 0; slot < SLOTS.length; slot++) {
                int skin = chosen(slot);
                if (skin < 0) continue;
                String base = "/variants/" + slot + "/" + skin;
                for (String line : read(base + ".txt").split("\n")) {
                    if (line.isBlank()) continue;
                    Path file = pack.resolve(line.trim()).normalize();
                    if (!file.startsWith(pack.resolve("assets"))) throw new java.io.IOException("Invalid asset path: " + line);
                    Files.createDirectories(file.getParent());
                    try (InputStream in = Skins.class.getResourceAsStream(base + "/" + line.trim())) {
                        if (in == null) throw new java.io.IOException("Missing asset: " + base + "/" + line.trim());
                        Files.copy(in, file, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
            if (chosen(7) >= 0) {
                Files.writeString(pack.resolve("assets/nuit/sky/menu.json"),
                        "{\"schemaVersion\":1,\"type\":\"nuit:square-textured\","
                        + "\"texture\":\"nuit:sky/menu.png\",\"blend\":{\"type\":\"normal\"},"
                        + "\"properties\":{\"layer\":1,\"fade\":{\"alwaysOn\":true}},"
                        + "\"conditions\":{\"dimensions\":{\"entries\":[\"minecraft:overworld\"]}}}");
            }
            PackRepository packs = client.getResourcePackRepository();
            packs.reload();
            if (packs.addPack("file/texturemenu")) {
                client.options.updateResourcePacks(packs);
            } else {
                client.reloadResourcePacks();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
