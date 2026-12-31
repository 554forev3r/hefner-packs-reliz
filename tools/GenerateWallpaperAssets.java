import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Builds original inventory panels from original artwork. No Minecraft art is copied.
 * Usage: java tools/GenerateWallpaperAssets.java <portrait grid> <landscape grid> <meme grid>
 * Run from the project root. Existing variant IDs are not modified. */
class GenerateWallpaperAssets {
    static final Path ROOT=Path.of("src/main/resources");
    static final Path UI=ROOT.resolve("assets/texturemenu/textures/gui");
    static final Path VAR=ROOT.resolve("variants");
    static final String INV="assets/minecraft/textures/gui/container/inventory.png";
    static final String[] LAND={"Луга","Сакура","Снежный лес","Лунные горы","Каньон","Водопад","Сумерки","Остров","Деревня","Болото","Осень","Кристаллы","Звёзды","Закат","Облака"};
    static final String[] MEMES={"Ворон","Лев-заяц","Лягух","Кот","Капибара"};
    static void save(BufferedImage im,Path p)throws Exception{
        Files.createDirectories(p.getParent());ImageIO.write(im,"PNG",p.toFile());
    }
    static BufferedImage read(Path p)throws Exception{return ImageIO.read(p.toFile());}
    static Graphics2D graphics(BufferedImage im){
        Graphics2D g=im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        return g;
    }
    static void fit(Graphics2D g,BufferedImage im,int x,int y,int w,int h,boolean cover){
        double sx=w/(double)im.getWidth(),sy=h/(double)im.getHeight();
        double s=cover?Math.max(sx,sy):Math.min(sx,sy);
        int dw=(int)Math.round(im.getWidth()*s),dh=(int)Math.round(im.getHeight()*s);
        Shape prev=g.getClip();g.clipRect(x,y,w,h);
        g.drawImage(im,x+(w-dw)/2,y+(h-dh)/2,dw,dh,null);g.setClip(prev);
    }
    static void box(Graphics2D g,int x,int y,int w,int h,Color fill,Color border){
        g.setColor(fill);g.fillRoundRect(x,y,w,h,4,4);
        g.setColor(border);g.drawRoundRect(x,y,w-1,h-1,4,4);
    }
    // Slot coordinates are the player inventory's functional layout at 176x166.
    static void slot(Graphics2D g,int x,int y){
        box(g,x-1,y-1,18,18,new Color(10,13,20,126),new Color(228,236,255,174));
    }
    static BufferedImage panel(BufferedImage source){
        BufferedImage im=new BufferedImage(352,332,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=graphics(im);g.scale(2,2);
        Shape frame=new RoundRectangle2D.Double(0,0,176,166,10,10);
        g.setClip(frame);
        fit(g,source,0,0,176,166,true);
        g.setColor(new Color(6,9,17,135));g.fillRect(0,0,176,166);
        fit(g,source,1,1,174,164,false);
        g.setColor(new Color(5,7,14,20));g.fillRect(0,0,176,166);
        // Inventory and crafting labels are drawn by the game in dark gray.
        g.setColor(new Color(235,235,243,225));g.fillRoundRect(94,5,75,11,4,4);
        g.fillRoundRect(7,71,68,11,4,4);
        // Subtle panel behind the 3D player, integrated with the photograph.
        box(g,25,7,51,63,new Color(9,12,19,65),new Color(210,225,255,100));
        for(int i=0;i<4;i++)slot(g,8,8+18*i);
        slot(g,77,62);
        for(int r=0;r<2;r++)for(int c=0;c<2;c++)slot(g,98+18*c,18+18*r);
        slot(g,154,28);
        g.setColor(new Color(245,245,255,210));
        g.fillRect(132,31,12,3);g.fillPolygon(new int[]{140,147,140},new int[]{27,32,38},3);
        for(int r=0;r<3;r++)for(int c=0;c<9;c++)slot(g,8+18*c,84+18*r);
        for(int c=0;c<9;c++)slot(g,8+18*c,142);
        g.setColor(new Color(220,222,255,220));g.drawRoundRect(1,1,173,163,9,9);
        g.dispose();return im;
    }
    static BufferedImage thumbnail(BufferedImage source){
        BufferedImage im=new BufferedImage(256,256,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=graphics(im);
        g.setColor(new Color(17,16,25));g.fillRect(0,0,256,256);
        fit(g,source,0,0,256,256,false);g.dispose();return im;
    }
    static void add(int id,BufferedImage source,String name,StringBuilder index)throws Exception{
        // Preserve the original individual image, without a second compression pass.
        save(source,UI.resolve("wallpaper_sources/"+id+".png"));
        save(thumbnail(source),UI.resolve("wallpapers/"+id+".png"));
        BufferedImage p=panel(source);
        save(p,UI.resolve("inventory_panels/"+id+".png"));
        BufferedImage texture=new BufferedImage(512,512,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=texture.createGraphics();g.drawImage(p,0,0,null);g.dispose();
        Path variant=VAR.resolve("30/"+id);
        save(texture,variant.resolve(INV));
        Files.writeString(VAR.resolve("30/"+id+".txt"),INV+"\n");
        index.append("30|").append(id).append('|').append(name).append('\n');
    }
    static void grid(BufferedImage sheet,int cols,int rows,int first,String[] names,StringBuilder index)throws Exception{
        for(int r=0;r<rows;r++)for(int c=0;c<cols;c++){
            int x1=(int)Math.round(c*sheet.getWidth()/(double)cols)+1;
            int x2=(int)Math.round((c+1)*sheet.getWidth()/(double)cols)-1;
            int y1=(int)Math.round(r*sheet.getHeight()/(double)rows)+1;
            int y2=(int)Math.round((r+1)*sheet.getHeight()/(double)rows)-1;
            int n=r*cols+c;
            add(first+n,sheet.getSubimage(x1,y1,x2-x1,y2-y1),names[n],index);
        }
    }
    public static void main(String... args)throws Exception{
        StringBuilder index=new StringBuilder();
        String[] portraits=new String[35];
        for(int i=0;i<35;i++)portraits[i]=String.format(i<25?"Гранж %02d":"Портрет %02d",i<25?i+1:i-24);
        grid(read(Path.of(args[0])),7,5,0,portraits,index);
        grid(read(Path.of(args[1])),5,3,35,LAND,index);
        grid(read(Path.of(args[2])),5,1,50,MEMES,index);
        Path list=VAR.resolve("index.txt");
        String old=Files.readString(list,StandardCharsets.UTF_8);
        String clean=old.lines().filter(s->!s.startsWith("30|")).collect(java.util.stream.Collectors.joining("\n"))+"\n";
        Files.writeString(list,clean+index,StandardCharsets.UTF_8);
        // Sky thumbnails use the actual central cube face already supplied by the user.
        for(int i=0;i<10;i++){
            BufferedImage atlas=read(VAR.resolve("7/"+i+"/assets/nuit/sky/menu.png"));
            int s=atlas.getHeight()/2;
            save(thumbnail(atlas.getSubimage(s,s,s,s)),UI.resolve("sky_previews/"+i+".png"));
        }
    }
}
