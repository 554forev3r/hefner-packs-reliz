package texmenu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Renders the actual selected panel or a cropped sky face, not a category icon. */
final class WallpaperPreview {
    static void draw(GuiGraphics g,Minecraft minecraft,int slot,int index,int x,int y,int w,int h,boolean panel){
        if(index<0){
            g.fill(x,y,x+w,y+h,slot==Catalog.INVENTORY?0xFFB3B3B3:0xFF6099CD);
            if(slot==Catalog.INVENTORY){
                for(int r=0;r<4;r++)for(int c=0;c<9;c++){
                    int sx=x+4+c*(w-8)/9,sy=y+h/2+r*(h/2-4)/4;
                    g.fill(sx,sy,sx+Math.max(1,(w-8)/9-1),sy+Math.max(1,(h/2-4)/4-1),0xFF787878);
                }
            }else{
                g.fill(x+w*2/3,y+h/7,x+w*2/3+Math.max(2,w/8),y+h/7+Math.max(2,w/8),0xFFFFEE9C);
                g.fill(x,y+h/2,x+w/2,y+h/2+Math.max(2,h/12),0xFFEAF5FF);
            }
            return;
        }
        int resource=Skins.resourceIndex(slot,index);
        if(resource<0)return;
        String path=slot==Catalog.INVENTORY?(panel?"textures/gui/inventory_panels/":"textures/gui/wallpapers/")+resource+".png":"textures/gui/sky_previews/"+resource+".png";
        Identifier id=Identifier.fromNamespaceAndPath("texturemenu",path);
        int sw=slot==Catalog.INVENTORY&&panel?352:256;
        int sh=slot==Catalog.INVENTORY&&panel?332:256;
        // Fit rather than stretching the artwork. The surrounding card is a neutral matte.
        g.fill(x,y,x+w,y+h,0xFF111019);
        int dw=Math.min(w,Math.max(1,Math.round(h*sw/(float)sh))),dh=Math.min(h,Math.max(1,Math.round(w*sh/(float)sw)));
        g.blit(RenderPipelines.GUI_TEXTURED,id,x+(w-dw)/2,y+(h-dh)/2,0,0,dw,dh,sw,sh,sw,sh);
    }
    private WallpaperPreview(){}
}
