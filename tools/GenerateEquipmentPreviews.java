import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Card art derived only from textures already present in the user's project. */
public class GenerateEquipmentPreviews {
    private static final Path ROOT=Path.of("src/main/resources");
    private static BufferedImage read(int slot,int index,String path)throws IOException{
        Path p=ROOT.resolve("variants/"+slot+"/"+index+"/assets/minecraft/textures/"+path);
        BufferedImage image=ImageIO.read(p.toFile());
        if(image==null)throw new IOException("Invalid texture "+p);
        return image;
    }
    private static Graphics2D pixels(BufferedImage out){
        Graphics2D g=out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        return g;
    }
    private static BufferedImage arrow()throws IOException{
        BufferedImage base=read(12,1,"item/tipped_arrow_base.png");
        BufferedImage head=read(12,1,"item/tipped_arrow_head.png");
        if(base.getWidth()!=head.getWidth()||base.getHeight()!=head.getHeight())
            throw new IOException("Arrow layers use different sizes");
        BufferedImage out=new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=pixels(out);
        g.drawImage(base,0,0,32,32,null);
        g.drawImage(head,0,0,32,32,null);
        g.dispose();
        return out;
    }
    private static BufferedImage wings()throws IOException{
        BufferedImage uv=read(22,0,"entity/equipment/wings/elytra.png");
        int unit=uv.getWidth()/64;
        if(unit<1||uv.getWidth()!=64*unit||uv.getHeight()!=32*unit)
            throw new IOException("Unexpected elytra UV dimensions");
        // Wing surface artwork is in the strip below the top/bottom cap UVs.
        // Keep the original alpha silhouette and colours; mirror to show both wings.
        int l=46*unit,t=22*unit,r=22*unit,b=2*unit;
        for(int y=2*unit;y<22*unit;y++)for(int x=22*unit;x<46*unit;x++){
            if((uv.getRGB(x,y)>>>24)==0)continue;
            l=Math.min(l,x); t=Math.min(t,y); r=Math.max(r,x+1); b=Math.max(b,y+1);
        }
        if(l>=r||t>=b)throw new IOException("Empty elytra wing");
        float k=Math.min(15f/(r-l),30f/(b-t));
        int w=Math.max(1,Math.round((r-l)*k)),h=Math.max(1,Math.round((b-t)*k)),y=(32-h)/2;
        BufferedImage out=new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=pixels(out);
        g.drawImage(uv,15-w,y,15,y+h,r,t,l,b,null);
        g.drawImage(uv,17,y,17+w,y+h,l,t,r,b,null);
        g.dispose();
        return out;
    }
    private static void save(BufferedImage image,String name)throws IOException{
        ImageIO.write(image,"png",ROOT.resolve("assets/texturemenu/textures/gui/skins/"+name+".png").toFile());
        System.out.println("Generated "+name+" from original variant textures");
    }
    public static void main(String[] args)throws IOException{
        save(arrow(),"12_1");
        save(wings(),"22_0");
    }
}
