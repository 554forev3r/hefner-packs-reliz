import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/**
 * Creates card art from the user's existing resource-pack images only.
 * Does not modify original resources, or invent/recolour an armour texture.
 */
public class GenerateArmorPreviews {
    static Path root=Path.of("src/main/resources");
    static Path variants=root.resolve("variants"), cards=root.resolve("assets/texturemenu/textures/gui/skins");
    static Path file(int slot,int index,String path){return variants.resolve(slot+"/"+index+"/assets/minecraft/textures/"+path);}
    static BufferedImage read(Path p)throws IOException{
        BufferedImage image=ImageIO.read(p.toFile());
        if(image==null)throw new IOException("Invalid texture "+p);
        return image;
    }
    static Graphics2D pixels(BufferedImage out){
        Graphics2D g=out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        return g;
    }
    static BufferedImage item(BufferedImage image){
        BufferedImage out=new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);Graphics2D g=pixels(out);
        float scale=32f/Math.max(image.getWidth(),image.getHeight());
        int w=Math.max(1,Math.round(image.getWidth()*scale)),h=Math.max(1,Math.round(image.getHeight()*scale));
        g.drawImage(image,(32-w)/2,(32-h)/2,w,h,null);g.dispose();return out;
    }
    /**
     * Minecraft humanoid equipment UV (64x32 logical pixels):
     * right arm's front 44,20 .. 48,32; chest front 20,20 .. 28,32.
     * The vanilla left arm uses a mirrored copy of that same arm face.
     * Extract the actual texels and assemble the three visible front surfaces.
     */
    static BufferedImage chestFront(BufferedImage layer)throws IOException{
        int unit=layer.getWidth()/64;
        if(unit<1||layer.getWidth()!=64*unit||layer.getHeight()!=32*unit)
            throw new IOException("Unsupported humanoid layer size: "+layer.getWidth()+"x"+layer.getHeight());
        BufferedImage out=new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);Graphics2D g=pixels(out);
        g.setComposite(AlphaComposite.Src);
        g.drawImage(layer,0,4,8,28,44*unit,20*unit,48*unit,32*unit,null);
        g.drawImage(layer,8,4,24,28,20*unit,20*unit,28*unit,32*unit,null);
        g.drawImage(layer,24,4,32,28,48*unit,20*unit,44*unit,32*unit,null);
        g.dispose();return out;
    }
    static void save(BufferedImage out,int slot,int index)throws IOException{
        ImageIO.write(out,"png",cards.resolve(slot+"_"+index+".png").toFile());
    }
    static BufferedImage palette(BufferedImage image){
        BufferedImage out=new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);Graphics2D g=pixels(out);
        g.drawImage(image,0,8,32,24,0,0,image.getWidth(),image.getHeight(),null);
        g.dispose();return out;
    }
    public static void main(String[] args)throws IOException{
        for(String line:Files.readAllLines(variants.resolve("index.txt"))){
            String[] p=line.split("\\|",3);
            int slot=Integer.parseInt(p[0]),index=Integer.parseInt(p[1]);
            if(slot==5||slot==6){
                String material=slot==5?"diamond":"netherite";
                Path png=file(slot,index,"item/"+material+"_chestplate.png");
                // If the pack has its own inventory chestplate, use it directly.
                // Otherwise show the equipped chestplate, cut from the actual worn texture.
                if(Files.isRegularFile(png)){save(item(read(png)),slot,index);System.out.println(p[2]+": "+material+" item");}
                else{
                    Path layer=file(slot,index,"entity/equipment/humanoid/"+material+".png");
                    save(chestFront(read(layer)),slot,index);System.out.println(p[2]+": "+material+" worn chest front");
                }
            }else if(slot==24){
                Path png=file(slot,index,"item/iron_chestplate.png");
                save(Files.isRegularFile(png)?item(read(png)):chestFront(read(file(slot,index,"entity/equipment/humanoid/iron.png"))),slot,index);
                System.out.println(p[2]+": other armor (iron chest)");
            }else if(slot==23){
                save(item(read(file(slot,index,"item/diamond_horse_armor.png"))),slot,index);
                System.out.println(p[2]+": actual horse armor (no chestplate)");
            }else if(slot==29){
                save(palette(read(file(slot,index,"trims/color_palettes/diamond.png"))),slot,index);
                System.out.println(p[2]+": actual trim palette (no chestplate)");
            }
        }
    }
}
