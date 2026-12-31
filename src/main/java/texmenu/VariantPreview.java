package texmenu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Show pack-specific pixels when available; otherwise show the real in-game item.
 * The small caption is the model's first-person scale, not an invented skin. */
final class VariantPreview {
    static int modelCategory(int slot,int index) {
        if(slot==11 && (index==0||index==1))return 6;
        if(slot==12 && index==0)return 7;
        if(slot==27 && index==0)return 13;
        return -1;
    }
    static String detail(int slot,int index) {
        if(Skins.localSword(slot,index))return "ZIP";
        if(slot==11 && index==0)return "×0.625";
        if(slot==11 && index==1)return "×1.25";
        if(slot==12 && index==0)return "×0.34";
        if(slot==27 && index==0)return "×0.5";
        if(slot==12 && index==1)return "Стрелы";
        return "";
    }
    static boolean modelOnly(int slot,int index){return modelCategory(slot,index)>=0;}
    static void draw(GuiGraphics g,Minecraft minecraft,int slot,int index,int x,int y,int size){
        if(Catalog.usesWheel(slot)){WallpaperPreview.draw(g,minecraft,slot,index,x,y,size,size,false);return;}
        if(Skins.localSword(slot,index)){
            LocalSwordPreview.draw(g,minecraft,slot,x,y,size);return;
        }
        int category=modelCategory(slot,index);
        if(category>=0){
            CategoryIcons.draw(g,minecraft,category,x,y,size);
            return;
        }
        int resource=Skins.resourceIndex(slot,index);
        if(slot==3&&resource>=20&&resource<=28){
            Identifier photo=Identifier.fromNamespaceAndPath("texturemenu","textures/gui/totems/"+resource+".png");
            g.blit(RenderPipelines.GUI_TEXTURED,photo,x,y,0,0,size,size,128,128,128,128);
            return;
        }
        Identifier id=Identifier.fromNamespaceAndPath("texturemenu","textures/gui/skins/"+slot+"_"+resource+".png");
        g.blit(RenderPipelines.GUI_TEXTURED,id,x,y,0,0,size,size,32,32,32,32);
    }
    private VariantPreview(){}
}
