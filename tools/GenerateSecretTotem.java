import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Original pixel-art secret: a little winter snowman with a violet scarf. */
public class GenerateSecretTotem {
    static void rect(Graphics2D g,int x,int y,int w,int h,int rgb){g.setColor(new Color(rgb));g.fillRect(x,y,w,h);}
    public static void main(String[] args)throws Exception{
        BufferedImage image=new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=image.createGraphics();
        rect(g,9,3,14,2,0x32243F);rect(g,12,1,8,5,0x32243F);
        rect(g,10,5,12,9,0xA6A0CF);rect(g,11,5,10,8,0xF6F2FF);
        rect(g,8,15,16,13,0xAAA0C7);rect(g,10,14,12,16,0xAAA0C7);
        rect(g,10,16,12,12,0xEBE9FF);rect(g,12,15,8,14,0xF8F6FF);
        rect(g,4,15,5,2,0x775448);rect(g,2,13,3,2,0x775448);
        rect(g,23,15,5,2,0x775448);rect(g,27,13,3,2,0x775448);
        rect(g,10,13,12,3,0x9C40E2);rect(g,19,15,3,6,0x7230B0);
        rect(g,12,8,2,2,0x31293E);rect(g,18,8,2,2,0x31293E);
        rect(g,15,10,4,2,0xF7A042);
        rect(g,15,18,2,2,0x392F51);rect(g,15,22,2,2,0x392F51);rect(g,15,26,2,2,0x392F51);
        rect(g,13,2,6,1,0x8055AD);
        g.dispose();
        String root="src/main/resources/";
        for(String path:new String[]{"variants/3/6/assets/minecraft/textures/item/totem_of_undying.png","assets/texturemenu/textures/gui/skins/3_6.png"}){
            File f=new File(root+path);f.getParentFile().mkdirs();ImageIO.write(image,"png",f);
        }
    }
}
