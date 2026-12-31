package texmenu;

import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

class WallpaperWheelTest {
    static void check(boolean value,String text){if(!value)throw new AssertionError(text);}
    public static void main(String[] args)throws Exception{
        Path res=Path.of(args[0]);
        var index=new VariantIndex(Files.readString(res.resolve("variants/index.txt")),31);
        check(index.count(30,-1)==55,"55 new inventory choices");
        check(index.count(7,-1)==10,"all old sky choices retained");
        check(index.resourceId(0,index.count(0,-1)-1,-1)==92,"new stable blue sword");
        check(index.resourceId(1,index.count(1,-1)-1,-1)==97,"new stable gold sword");
        check(Catalog.SLOT_KEYS.length==Catalog.SLOT_LABELS.length,"catalog slot consistency");
        check(Catalog.TABS.length==Catalog.TAB_SLOTS.length,"catalog tab consistency");
        check(Catalog.visibleSlot(30)&&Catalog.visibleSlot(7),"both wheel categories visible");
        for(int n:new int[]{1,2,11,56}){
            WallpaperWheel w=new WallpaperWheel();w.reset(n,0);
            for(int i=0;i<3*n;i++){
                check(w.selected()==i%n,"forward wraps at "+n);
                int j=w.selected();
                check(w.gridStart()<=j&&j<w.gridStart()+12,"selected grid card visible");
                w.select(j+1,true);w.frame();
            }
            w.select(-1,true);check(w.selected()==n-1,"negative wrap");
            w.select(n,true);check(w.selected()==0,"positive wrap");
            for(int i=0;i<100;i++)w.scrollGrid(1);
            check(w.gridStart()==Math.max(0,((n+2)/3-4)*3),"bottom grid bound");
            for(int i=0;i<100;i++)w.scrollGrid(-1);
            check(w.gridStart()==0,"top grid bound");
            w.select(n/2,false);check(w.selected()==n/2,"direct card choice");
        }
        for(int id=0;id<55;id++){
            var manifest=res.resolve("variants/30/"+id+".txt");
            var file=res.resolve("variants/30/"+id+"/"+Files.readString(manifest).trim());
            var image=ImageIO.read(file.toFile());
            check(image.getWidth()==512&&image.getHeight()==512,"valid inventory atlas "+id);
            check((image.getRGB(511,511)>>>24)==0,"transparent unused UV area "+id);
            var preview=ImageIO.read(res.resolve("assets/texturemenu/textures/gui/inventory_panels/"+id+".png").toFile());
            check(preview.getWidth()==352&&preview.getHeight()==332,"preview dimensions "+id);
            check(Files.exists(res.resolve("assets/texturemenu/textures/gui/wallpaper_sources/"+id+".png")),"original tile present");
            check(Files.readString(manifest).trim().equals("assets/minecraft/textures/gui/container/inventory.png"),"only inventory modified");
        }
        for(int i=0;i<10;i++)check(ImageIO.read(res.resolve("assets/texturemenu/textures/gui/sky_previews/"+i+".png").toFile()).getWidth()==256,"sky preview "+i);
        System.out.println("PASS: 55 inventory panels, 10 skies, 2 swords, index stability, selection/grid wrap and resource paths");
    }
}
