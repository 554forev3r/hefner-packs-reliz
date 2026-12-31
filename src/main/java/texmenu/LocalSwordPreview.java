package texmenu;

import java.io.ByteArrayInputStream;
import java.util.HashSet;
import java.util.Set;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Uses the local sprite's first frame, not a substituted artwork. */
final class LocalSwordPreview {
    private static final Set<Integer> ready=new HashSet<>(), attempted=new HashSet<>();
    static void draw(GuiGraphics g,Minecraft client,int slot,int x,int y,int size){
        if(client==null)return;
        Identifier id=Identifier.fromNamespaceAndPath("texturemenu","local_sword/"+slot);
        if(attempted.add(slot)){
            try{
                NativeImage image=NativeImage.read(new ByteArrayInputStream(LocalSwordImports.preview(slot)));
                DynamicTexture texture=null;
                try{
                    texture=new DynamicTexture(()->"Hefner local sword "+slot,image);
                    texture.upload();
                    client.getTextureManager().register(id,texture);
                    ready.add(slot);
                }catch(RuntimeException e){
                    if(texture!=null)texture.close();else image.close();
                }
            }catch(Exception e){System.err.println("[Hefner Packs] Cannot preview local sword: "+e.getMessage());}
        }
        if(ready.contains(slot)){
            int w=LocalSwordImports.width(slot);
            g.blit(RenderPipelines.GUI_TEXTURED,id,x,y,0,0,size,size,w,w,w,w);
        }else{
            CategoryIcons.draw(g,client,0,x,y,size);
        }
    }
    private LocalSwordPreview(){}
}
