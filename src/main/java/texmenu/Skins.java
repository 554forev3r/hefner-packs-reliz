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
        if (localSword(slot, i)) return LocalSwordImports.name(slot);
        return NAMES.get(slot).get(resourceIndex(slot, i));
    }
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("texturemenu.properties");
    private static final Properties CHOICE = new Properties();

    static {
        if (Files.exists(CONFIG)) {
            try (Reader in = Files.newBufferedReader(CONFIG)) {
                CHOICE.load(in);
                // IDs 20–27 now contain new pictures; do not silently apply
                // a different texture when an older build selected a removed totem.
                if (!"2".equals(CHOICE.getProperty("totems_revision"))) {
                    try {
                        int old=Integer.parseInt(CHOICE.getProperty("totem","-1"));
                        if(old>=20&&old<=27)CHOICE.setProperty("totem","removed");
                    } catch(NumberFormatException ignored){}
                }
                // RC1/RC2 saved a local ZIP as the last numeric index. Preserve it
                // before adding new built-ins at those same numeric positions.
                if (!"2".equals(CHOICE.getProperty("variant_format"))) {
                    migrateOldLocal(0, 8);
                    migrateOldLocal(1, 12);
                    migrateOldLocal(8, 2);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private static void migrateOldLocal(int slot, int oldIndex) {
        if (Integer.toString(oldIndex).equals(CHOICE.getProperty(SLOTS[slot])))
            CHOICE.setProperty(SLOTS[slot], "local");
    }

    private static boolean secretHidden(int slot) {
        return slot == 3 && !UiSettings.secretTotem && NAMES.get(slot).size() > Catalog.SECRET_TOTEM;
    }

    private static int builtInCount(int slot) {
        return NAMES.get(slot).size() - (secretHidden(slot) ? 1 : 0);
    }

    static int count(int slot) {
        return builtInCount(slot) + (LocalSwordImports.available(slot) ? 1 : 0);
    }

    static boolean localSword(int slot, int index) {
        return LocalSwordImports.available(slot) && index == builtInCount(slot);
    }

    /** Convert a visible card number to its unchanging resource ID. */
    static int resourceIndex(int slot, int index) {
        if (index < 0 || index >= builtInCount(slot)) return -1;
        return secretHidden(slot) && index >= Catalog.SECRET_TOTEM ? index + 1 : index;
    }

    /** -1 means the ordinary texture, otherwise the visible card index. */
    static int chosen(int slot) {
        if (!Catalog.visibleSlot(slot)) return -1;
        String stored = CHOICE.getProperty(SLOTS[slot], "-1");
        if ("local".equals(stored)) return LocalSwordImports.available(slot) ? builtInCount(slot) : -1;
        try {
            int raw = Integer.parseInt(stored);
            if (raw < 0 || raw >= NAMES.get(slot).size()) return -1;
            if (secretHidden(slot)) {
                if (raw == Catalog.SECRET_TOTEM) return -1;
                if (raw > Catalog.SECRET_TOTEM) raw--;
            }
            return raw;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    static void choose(int slot, int skin) {
        if (!Catalog.visibleSlot(slot) || skin < -1 || skin >= count(slot)) return;
        CHOICE.setProperty(SLOTS[slot], localSword(slot, skin) ? "local" : Integer.toString(resourceIndex(slot, skin)));
        CHOICE.setProperty("variant_format", "2");
    }

    private static String colorKey(int slot,int skin,int part) {
        return "color."+SLOTS[slot]+"."+(localSword(slot,skin)?"local":resourceIndex(slot,skin))+"."+part;
    }
    static int[] colors(int slot,int skin) {
        int[] result={-1,-1,-1};
        if(skin<0)return result;
        for(int p=0;p<3;p++)try{result[p]=Integer.parseInt(CHOICE.getProperty(colorKey(slot,skin,p),"-1"));}
        catch(NumberFormatException ignored){}
        for(int p=0;p<3;p++)if(result[p]<-1||result[p]>0xffffff)result[p]=-1;
        return result;
    }
    static void color(int slot,int skin,int part,int rgb) {
        if(!TextureColors.eligible(slot,skin)||part<0||part>=3)return;
        String key=colorKey(slot,skin,part);
        if(rgb<0)CHOICE.remove(key);else CHOICE.setProperty(key,Integer.toString(rgb&0xffffff));
    }
    static void resetColors(int slot,int skin) {
        for(int p=0;p<3;p++)color(slot,skin,p,-1);
    }

    static boolean needsRefresh() {
        for (int slot=0; slot<SLOTS.length; slot++)
            if ((!Catalog.visibleSlot(slot) || slot==0 || slot==1 || slot==8 || slot==3) && chosen(slot)==-1 && !"-1".equals(CHOICE.getProperty(SLOTS[slot], "-1"))) return true;
        return false;
    }

    static void apply(Minecraft client) {
        try {
            for (int slot=0; slot<SLOTS.length; slot++)
                if (!Catalog.visibleSlot(slot) || ((slot==0||slot==1||slot==8||slot==3)&&chosen(slot)<0)) CHOICE.remove(SLOTS[slot]);
            CHOICE.setProperty("variant_format", "2");
            CHOICE.setProperty("totems_revision","2");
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
                int[] colors=colors(slot,skin);
                boolean recolor=TextureColors.eligible(slot,skin)&&TextureColors.any(colors);
                if(localSword(slot,skin)){LocalSwordImports.write(slot,pack,colors);continue;}
                java.awt.image.BufferedImage mask=recolor&&!TextureColors.importedTrident(slot,skin)?TextureColors.mask(slot,skin):null;
                String base = "/variants/" + slot + "/" + resourceIndex(slot, skin);
                for (String line : read(base + ".txt").split("\n")) {
                    if (line.isBlank()) continue;
                    Path file = pack.resolve(line.trim()).normalize();
                    if (!file.startsWith(pack.resolve("assets"))) throw new java.io.IOException("Invalid asset path: " + line);
                    Files.createDirectories(file.getParent());
                    try (InputStream in = Skins.class.getResourceAsStream(base + "/" + line.trim())) {
                        if (in == null) throw new java.io.IOException("Missing asset: " + base + "/" + line.trim());
                        if(recolor&&line.trim().endsWith(".png")){
                            java.awt.image.BufferedImage assetMask=TextureColors.importedTrident(slot,skin)?TextureColors.assetMask(slot,skin,line.trim()):mask;
                            TextureColors.writeRecolored(in,file,assetMask,line.trim(),slot,colors);
                        }
                        else Files.copy(in, file, StandardCopyOption.REPLACE_EXISTING);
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
