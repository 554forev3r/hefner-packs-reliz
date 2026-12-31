package texmenu;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;

/** Recolors source pixels, retaining alpha and local brightness. Exact masks are
 * supplied by the new original sword collection; imported/legacy sprites use
 * a normalized diagonal grip/head heuristic. */
final class TextureColors {
    static final int BLADE=0, GRIP=1, SHADOW=2;
    static final int[] DEFAULTS={0xC9B6FF,0x8B737B,0x393141};
    static boolean eligible(int slot,int index) {
        return index>=0 && (slot==0||slot==1||slot==8||slot==27&&!VariantPreview.modelOnly(slot,index));
    }
    static boolean any(int[] colors){for(int rgb:colors)if(rgb>=0)return true;return false;}
    static String prefix(int slot,int index) {
        return "/variants/"+slot+"/"+Skins.resourceIndex(slot,index);
    }
    static BufferedImage read(String path)throws IOException{
        try(InputStream in=TextureColors.class.getResourceAsStream(path)){return in==null?null:ImageIO.read(in);}
    }
    static BufferedImage mask(int slot,int index)throws IOException {
        if(Skins.localSword(slot,index))return null;
        return read("/color-masks/"+slot+"/"+Skins.resourceIndex(slot,index)+".png");
    }
    /** Imported tridents have separate UV masks for their model atlas,
     * inventory sprite, emissive layer and CEM atlas. */
    static boolean importedTrident(int slot,int index){
        return slot==27&&index>=4&&Skins.resourceIndex(slot,index)>=4;
    }
    static BufferedImage assetMask(int slot,int index,String path)throws IOException{
        if(importedTrident(slot,index))
            return read("/color-masks/27/"+Skins.resourceIndex(slot,index)+"/"+path);
        return mask(slot,index);
    }
    static int region(int x,int y,int w,int h,int argb,BufferedImage mask,String path,int slot) {
        if(mask!=null){
            int v=mask.getRGB(x*mask.getWidth()/w,y*mask.getHeight()/h);
            if((v&0xff0000)!=0)return BLADE;
            if((v&0xff00)!=0)return GRIP;
            if((v&0xff)!=0)return SHADOW;
        }
        int r=(argb>>>16)&255,g=(argb>>>8)&255,b=argb&255;
        if(Math.max(r,Math.max(g,b))<70)return SHADOW;
        if(path.endsWith("/blade.png"))return BLADE;
        if(path.endsWith("/handle.png")||path.endsWith("/shaft.png"))return GRIP;
        if(slot==27&&path.contains("/entity/"))return y/(float)h<7/32f?BLADE:GRIP;
        float progress=(x/(float)w+1f-y/(float)h)/2f;
        return progress<(slot==27?.58f:.42f)?GRIP:BLADE;
    }
    static BufferedImage recolor(BufferedImage source,BufferedImage mask,String path,int slot,int[] colors) {
        int w=source.getWidth(),h=source.getHeight();
        int frame=path.contains("/entity/")||h<w||h%w!=0?h:w;
        BufferedImage out=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        float[][] targetHsv=new float[3][];
        for(int i=0;i<3;i++)if(colors[i]>=0)targetHsv[i]=Color.RGBtoHSB(colors[i]>>16&255,colors[i]>>8&255,colors[i]&255,null);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            int value=source.getRGB(x,y),a=value>>>24;
            if(a==0){out.setRGB(x,y,value);continue;}
            float[] hsv=targetHsv[region(x,y%frame,w,frame,value,mask,path,slot)];
            if(hsv==null){out.setRGB(x,y,value);continue;}
            float sourceV=Math.max((value>>>16)&255,Math.max((value>>>8)&255,value&255))/255f;
            int rgb=Color.HSBtoRGB(hsv[0],hsv[1],hsv[2]*(.24f+.76f*sourceV));
            out.setRGB(x,y,(a<<24)|(rgb&0xffffff));
        }
        return out;
    }
    static void writeRecolored(InputStream in,java.nio.file.Path file,BufferedImage mask,String path,int slot,int[] colors)throws IOException {
        BufferedImage source=ImageIO.read(in);
        if(source==null||!ImageIO.write(recolor(source,mask,path,slot,colors),"PNG",file.toFile()))throw new IOException("Cannot recolor "+path);
    }
    static BufferedImage preview(int slot,int index,int[] colors)throws IOException {
        BufferedImage source=null,mask=mask(slot,index);String path="";
        if(importedTrident(slot,index)){
            source=read("/assets/texturemenu/textures/gui/skins/27_"+Skins.resourceIndex(slot,index)+".png");
        }else if(Skins.localSword(slot,index)){
            source=ImageIO.read(new ByteArrayInputStream(LocalSwordImports.preview(slot)));
        }else{
            String base=prefix(slot,index);
            try(InputStream list=TextureColors.class.getResourceAsStream(base+".txt")){
                if(list!=null)for(String line:new String(list.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).split("\n")){
                    String p=line.strip();
                    if(p.endsWith("_sword.png")||p.endsWith("/item/trident.png")){
                        path=p;source=read(base+"/"+p);if(source!=null)break;
                    }
                }
            }
        }
        if(source==null){
            // Special 3D sword preview card, whose constituent model textures are recolored separately.
            source=read("/assets/texturemenu/textures/gui/skins/"+slot+"_"+Skins.resourceIndex(slot,index)+".png");
            mask=null;
        }
        if(source==null)return null;
        if(any(colors))source=recolor(source,mask,path,slot,colors);
        int dim=Math.min(source.getWidth(),source.getHeight());
        BufferedImage result=new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<32;y++)for(int x=0;x<32;x++)result.setRGB(x,y,source.getRGB(x*dim/32,y*dim/32));
        return result;
    }
    private TextureColors(){}
}
