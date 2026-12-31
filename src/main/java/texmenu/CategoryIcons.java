package texmenu;

import java.io.InputStream;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Reads sprites from the locally installed vanilla pack, never from the selected
 * resource pack and never embeds or downloads Minecraft's original art.
 * 3D items without a standalone icon (shield) use Minecraft's native item renderer.
 */
final class CategoryIcons {
    private static final String[] PATHS={
        "textures/item/netherite_sword.png","textures/item/mace.png",
        "textures/item/totem_of_undying.png","textures/item/golden_apple.png",
        "textures/item/netherite_chestplate.png","textures/environment/sun.png",
        null,"textures/item/bow.png","textures/item/ender_pearl.png",
        "textures/gui/sprites/hud/crosshair.png","textures/item/cooked_beef.png",
        "textures/item/elytra.png","textures/item/fire_charge.png","textures/item/trident.png","textures/item/chest.png"
    };
    private static final Item[] ITEMS={
        Items.NETHERITE_SWORD,Items.MACE,Items.TOTEM_OF_UNDYING,Items.GOLDEN_APPLE,
        Items.NETHERITE_CHESTPLATE,Items.SUNFLOWER,Items.SHIELD,Items.BOW,
        Items.ENDER_PEARL,Items.COMPASS,Items.COOKED_BEEF,Items.ELYTRA,
        Items.FIRE_CHARGE,Items.TRIDENT,Items.CHEST
    };
    private record Sprite(Identifier id,int width,int height){}
    private static final Sprite[] cache=new Sprite[PATHS.length];
    private static final boolean[] attempted=new boolean[PATHS.length];
    private static Sprite sprite(Minecraft client,int category){
        if(attempted[category])return cache[category];
        attempted[category]=true;
        String path=PATHS[category];
        if(path==null)return null;
        Identifier source=Identifier.fromNamespaceAndPath("minecraft",path);
        Identifier target=Identifier.fromNamespaceAndPath("texturemenu","vanilla_category/"+category);
        try {
            var supplier=client.getVanillaPackResources().getResource(PackType.CLIENT_RESOURCES,source);
            if(supplier==null)return null;
            try(InputStream in=supplier.get()){
                NativeImage image=NativeImage.read(in);
                int w=image.getWidth(),h=image.getHeight();
                DynamicTexture texture=null;
                try{
                    texture=new DynamicTexture(()->"Hefner vanilla icon "+category,image);
                    texture.upload();
                    client.getTextureManager().register(target,texture);
                    cache[category]=new Sprite(target,w,h);
                }catch(RuntimeException e){
                    if(texture!=null)texture.close();else image.close();
                }
            }
        }catch(Exception ignored){ /* Actual item-model fallback below. */ }
        return cache[category];
    }
    static void draw(GuiGraphics g,Minecraft client,int category,int x,int y,int size){
        if(client==null)return;
        Sprite s=sprite(client,category);
        if(s!=null){
            int width=Math.max(1,Math.round(size*s.width()/(float)Math.max(s.width(),s.height())));
            int height=Math.max(1,Math.round(size*s.height()/(float)Math.max(s.width(),s.height())));
            g.blit(RenderPipelines.GUI_TEXTURED,s.id(),x+(size-width)/2,y+(size-height)/2,0,0,width,height,s.width(),s.height(),s.width(),s.height());
        }else{
            g.pose().pushMatrix();
            g.pose().translate(x,y);
            g.pose().scale(size/16f,size/16f);
            g.renderFakeItem(new ItemStack(ITEMS[category]),0,0);
            g.pose().popMatrix();
        }
    }
    private CategoryIcons(){}
}
