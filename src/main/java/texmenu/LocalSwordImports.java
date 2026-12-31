package texmenu;

import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;

/** Optional, user-supplied sword sprites. No external pack assets or downloads
 * are bundled. Only known item PNGs and animation metadata are accepted. */
final class LocalSwordImports {
    private static final Set<String> ITEMS = Set.of(
        "diamond_sword", "netherite_sword", "golden_sword",
        "iron_sword", "stone_sword", "wooden_sword");
    private static final int MAX_PNG=4*1024*1024, MAX_METADATA=64*1024;
    private static final Path DIR=FabricLoader.getInstance().getConfigDir().resolve("hefner-imports");
    private static final Map<Integer,Group> GROUPS=load();
    private record Sprite(byte[] png, byte[] animation, byte[] firstFrame, int width){}
    private record Group(String label, Map<String,Sprite> sprites){}

    private static Map<Integer,Group> load(){
        Path zipPath=DIR.resolve("swords.zip");
        if(!Files.isRegularFile(zipPath))return Map.of();
        Properties cfg=new Properties();
        Path settings=DIR.resolve("swords.properties");
        try {
            if(Files.exists(settings))try(Reader r=Files.newBufferedReader(settings)){cfg.load(r);}
            if(Files.size(zipPath)>128L*1024*1024)throw new IOException("Sword archive is too large");
            String label=cfg.getProperty("name","Мои мечи").strip();
            if(label.isEmpty()||label.length()>48||label.indexOf('\n')>=0||label.indexOf('\r')>=0)
                throw new IOException("Invalid name");
            Map<Integer,Group> groups=new HashMap<>();
            try(ZipFile zip=new ZipFile(zipPath.toFile())){
                if(zip.size()>15000)throw new IOException("Too many ZIP entries");
                addGroup(zip,groups,0,label,cfg.getProperty("diamond","diamond_sword:diamond_sword"));
                addGroup(zip,groups,1,label,cfg.getProperty("netherite","netherite_sword:golden_sword"));
                addGroup(zip,groups,8,label,cfg.getProperty("other","iron_sword:iron_sword,stone_sword:stone_sword"));
            }
            return Map.copyOf(groups);
        }catch(Exception ex){
            System.err.println("[Hefner Packs] Local sword import skipped: "+ex.getMessage());
            return Map.of();
        }
    }
    private static void addGroup(ZipFile zip, Map<Integer,Group> groups, int slot, String label, String mapping) throws IOException {
        if(mapping.isBlank())return;
        Map<String,Sprite> sprites=new LinkedHashMap<>();
        for(String pair:mapping.split(",")){
            String[] p=pair.strip().split(":",-1);
            if(p.length!=2)throw new IOException("Invalid sword mapping");
            String target=p[0].strip(), source=p[1].strip();
            boolean correct=slot==0?target.equals("diamond_sword"):slot==1?target.equals("netherite_sword"):
                Set.of("golden_sword","iron_sword","stone_sword","wooden_sword").contains(target);
            if(!correct||!ITEMS.contains(source)||sprites.containsKey(target))
                throw new IOException("Invalid or duplicate sword mapping: "+pair);
            ZipEntry entry=find(zip,source);
            if(entry==null)throw new IOException("Missing texture: "+source);
            byte[] png=read(zip,entry,MAX_PNG);
            byte[] meta=null;
            ZipEntry animation=zip.getEntry(entry.getName()+".mcmeta");
            if(animation!=null)meta=read(zip,animation,MAX_METADATA);
            sprites.put(target,validate(png,meta));
        }
        groups.put(slot,new Group(label,Collections.unmodifiableMap(sprites)));
    }
    private static ZipEntry find(ZipFile zip,String name)throws IOException{
        for(String dir:List.of("item","items")){
            String suffix="assets/minecraft/textures/"+dir+"/"+name+".png";
            ZipEntry found=null;
            for(var it=zip.entries();it.hasMoreElements();){
                ZipEntry e=it.nextElement();
                String n=e.getName();
                if(e.isDirectory()||!(n.equals(suffix)||n.endsWith("/"+suffix)))continue;
                if(found!=null)throw new IOException("Ambiguous texture: "+name);
                found=e;
            }
            if(found!=null)return found;
        }
        return null;
    }
    private static byte[] read(ZipFile zip,ZipEntry e,int max)throws IOException{
        if(e.isDirectory()||e.getSize()<0||e.getSize()>max)throw new IOException("Invalid ZIP entry size");
        try(InputStream in=zip.getInputStream(e)){
            byte[] data=in.readNBytes(max+1);
            if(data.length!=e.getSize()||data.length>max)throw new IOException("Invalid ZIP entry length");
            java.util.zip.CRC32 crc=new java.util.zip.CRC32();crc.update(data);
            if(e.getCrc()!=crc.getValue())throw new IOException("ZIP CRC mismatch");
            return data;
        }
    }
    private static Sprite validate(byte[] png,byte[] meta)throws IOException{
        if(png.length<33)throw new IOException("Invalid PNG");
        DataInputStream header=new DataInputStream(new ByteArrayInputStream(png));
        if(header.readLong()!=0x89504e470d0a1a0aL||header.readInt()!=13||header.readInt()!=0x49484452)
            throw new IOException("Invalid PNG header");
        int w=header.readInt(),h=header.readInt();
        if(w<1||w>512||h<w||h>8192||h%w!=0||(long)w*h>4_194_304L)
            throw new IOException("Unsupported sword texture dimensions");
        if(h>w&&meta==null)throw new IOException("Animated sword has no metadata");
        if(meta!=null&&!new String(meta,java.nio.charset.StandardCharsets.UTF_8).contains("\"animation\""))
            throw new IOException("Missing animation section");
        BufferedImage image=ImageIO.read(new ByteArrayInputStream(png));
        if(image==null||image.getWidth()!=w||image.getHeight()!=h)throw new IOException("Invalid sword PNG");
        ByteArrayOutputStream preview=new ByteArrayOutputStream();
        if(!ImageIO.write(image.getSubimage(0,0,w,w),"PNG",preview))throw new IOException("Cannot decode preview");
        return new Sprite(png,meta,preview.toByteArray(),w);
    }

    static boolean available(int slot){return GROUPS.containsKey(slot);}
    static String name(int slot){return GROUPS.get(slot).label();}
    static byte[] preview(int slot){return GROUPS.get(slot).sprites().values().iterator().next().firstFrame();}
    static int width(int slot){return GROUPS.get(slot).sprites().values().iterator().next().width();}
    static void write(int slot,Path pack,int[] colors)throws IOException{
        Group group=GROUPS.get(slot);
        if(group==null)throw new IOException("Local sword import not available");
        Path dir=pack.resolve("assets/minecraft/textures/item");
        Files.createDirectories(dir);
        for(var e:group.sprites().entrySet()){
            Path png=dir.resolve(e.getKey()+".png");
            if(TextureColors.any(colors))try(InputStream in=new ByteArrayInputStream(e.getValue().png())){
                TextureColors.writeRecolored(in,png,null,png.toString(),slot,colors);
            }else Files.write(png,e.getValue().png());
            Path meta=dir.resolve(e.getKey()+".png.mcmeta");
            if(e.getValue().animation()!=null)Files.write(meta,e.getValue().animation());
            else Files.deleteIfExists(meta);
        }
    }
    private LocalSwordImports(){}
}
