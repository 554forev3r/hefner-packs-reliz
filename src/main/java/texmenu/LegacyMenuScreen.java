package texmenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Compact presentation of the same catalog as the Hefner interface. */
public class LegacyMenuScreen extends Screen {
    private static final int W=330,H=268,PAGE_SIZE=20;
    private static int tab=0;
    private int sidePage=tab/Catalog.TABS_PER_PAGE,section=0,page=0;
    private boolean changed;
    private final WelcomeSession.Greeting greeting;
    private final long opened=System.currentTimeMillis();

    public LegacyMenuScreen(boolean changed){this(changed,null);}
    public LegacyMenuScreen(boolean changed,WelcomeSession.Greeting greeting){
        super(Component.literal("Hefner packs"));this.changed=changed;this.greeting=greeting;
    }
    private int left(){return (width-W)/2;}
    private int top(){
        float t=Math.min(1f,(System.currentTimeMillis()-opened)/220f);
        return (height-H)/2+(int)(24*(1-t)*(1-t)*(1-t));
    }
    private static boolean inside(double mx,double my,int x,int y,int w,int h){
        return mx>=x&&mx<x+w&&my>=y&&my<y+h;
    }
    private static void box(GuiGraphics g,int x,int y,int w,int h,int color){
        g.fill(x+3,y,x+w-3,y+h,color);
        g.fill(x+1,y+1,x+3,y+h-1,color);
        g.fill(x+w-3,y+1,x+w-1,y+h-1,color);
        g.fill(x,y+3,x+1,y+h-3,color);
        g.fill(x+w-1,y+3,x+w,y+h-3,color);
    }
    private String fit(String s,int w){
        if(font.width(s)<=w)return s;
        while(!s.isEmpty()&&font.width(s+"…")>w)s=s.substring(0,s.length()-1);
        return s+"…";
    }
    private int selectedSlot(){return Catalog.TAB_SLOTS[tab][section];}
    private int chipWidth(){return 308/Catalog.TAB_SLOTS[tab].length;}
    private int tileX(int i){return left()+11+(i%5)*62;}
    private int tileY(int i){return top()+79+(i/5)*42;}
    private void button(GuiGraphics g,int x,int y,int w,int h,String text,boolean active){
        box(g,x,y,w,h,active?0xFF7C4DDB:0xFF261D36);
        g.drawCenteredString(font,fit(text,w-3),x+w/2,y+(h-8)/2,0xFFFFFFFF);
    }

    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float delta){
        int x=left(),y=top();
        box(g,x,y,W,28,0xF0100C18);box(g,x,y+34,W,H-34,0xEC100C18);
        button(g,x+3,y+4,17,20,"<",false);button(g,x+310,y+4,17,20,">",false);
        int start=sidePage*Catalog.TABS_PER_PAGE;
        for(int i=0;i<Catalog.TABS_PER_PAGE&&start+i<Catalog.TABS.length;i++){
            int tx=x+22+i*47,t=start+i;
            boolean hover=inside(mouseX,mouseY,tx,y+4,46,20);
            button(g,tx,y+4,46,20,Catalog.TABS[t],t==tab||hover);
        }
        g.drawString(font,"Hefner packs • "+(sidePage+1)+"/"+Catalog.tabPages(),x+10,y+40,0xFFB98CFF);
        button(g,x+240,y+36,80,15,"Hefner UI",false);
        int[] slots=Catalog.TAB_SLOTS[tab];
        if(slots.length==1)g.drawString(font,Catalog.SLOT_LABELS[slots[0]],x+11,y+60,0xFFB98CFF);
        else for(int i=0;i<slots.length;i++)
            button(g,x+11+i*chipWidth(),y+55,chipWidth()-3,18,Catalog.SLOT_LABELS[slots[i]],i==section);
        int slot=selectedSlot(),count=Skins.count(slot),pages=Catalog.variantPages(slot,PAGE_SIZE);
        page=Math.min(page,pages-1);start=page*PAGE_SIZE;
        for(int i=start;i<Math.min(count,start+PAGE_SIZE);i++){
            int cell=i-start,tx=tileX(cell),ty=tileY(cell);
            boolean selected=Skins.chosen(slot)==i,hover=inside(mouseX,mouseY,tx,ty,58,40);
            g.fill(tx,ty,tx+58,ty+40,selected?0xFF3A2560:hover?0xFF261D36:0xFF19131F);
            if(selected)g.fill(tx,ty+39,tx+58,ty+40,0xFFB98CFF);
            Identifier id=Identifier.fromNamespaceAndPath("texturemenu","textures/gui/skins/"+slot+"_"+i+".png");
            g.blit(RenderPipelines.GUI_TEXTURED,id,tx+15,ty+1,0,0,28,28,32,32,32,32);
            g.drawCenteredString(font,fit(Skins.name(slot,i),55),tx+29,ty+30,0xFFD8D0E8);
        }
        if(pages>1){
            button(g,x+10,y+246,20,18,"<",false);button(g,x+73,y+246,20,18,">",false);
            g.drawCenteredString(font,(page+1)+"/"+pages,x+51,y+251,0xFFB98CFF);
        }else g.drawString(font,"Вариантов: "+count,x+11,y+251,0xFFB98CFF);
        button(g,x+196,y+246,62,18,"Обычная",false);
        button(g,x+268,y+246,54,18,"Готово",true);
        if(greeting!=null&&greeting.visible()){
            int a=Math.round(255*greeting.fade()),gx=Math.max(4,width-165),gy=4;
            int ink=a<<24|0xF5F0FF;
            box(g,gx,gy,161,49,(a*9/10)<<24|0x221635);
            g.drawCenteredString(font,fit("Welcome, "+greeting.name(),154),gx+80,gy+5,ink);
            g.drawCenteredString(font,greeting.time(),gx+80,gy+16,ink);
            var weather=greeting.forecast();
            g.drawCenteredString(font,fit((greeting.cityName().isEmpty()?"":greeting.cityName()+" · ")+weather.temperature(),154),gx+80,gy+27,ink);
            g.drawCenteredString(font,fit(weather.conditions()+(greeting.city()!=0?" · Open-Meteo":""),154),gx+80,gy+38,ink);
        }
    }

    @Override public boolean mouseClicked(MouseButtonEvent event,boolean doubleClick){
        if(event.button()!=0)return false;
        double mx=event.x(),my=event.y();int x=left(),y=top();
        if(inside(mx,my,x+240,y+36,80,15)){
            UiSettings.classic=false;UiSettings.save();minecraft.setScreen(new MenuScreen(changed,greeting));return true;
        }
        if(inside(mx,my,x+3,y+4,17,20)){sidePage=(sidePage+Catalog.tabPages()-1)%Catalog.tabPages();return true;}
        if(inside(mx,my,x+310,y+4,17,20)){sidePage=(sidePage+1)%Catalog.tabPages();return true;}
        for(int i=0;i<Catalog.TABS_PER_PAGE;i++){
            int target=sidePage*Catalog.TABS_PER_PAGE+i;
            if(target<Catalog.TABS.length&&inside(mx,my,x+22+i*47,y+4,46,20)){tab=target;section=0;page=0;return true;}
        }
        int[] slots=Catalog.TAB_SLOTS[tab];
        if(slots.length>1)for(int i=0;i<slots.length;i++)
            if(inside(mx,my,x+11+i*chipWidth(),y+55,chipWidth()-3,18)){section=i;page=0;return true;}
        int slot=selectedSlot(),pages=Catalog.variantPages(slot,PAGE_SIZE);
        if(pages>1){
            if(inside(mx,my,x+10,y+246,20,18)){page=Math.max(0,page-1);return true;}
            if(inside(mx,my,x+73,y+246,20,18)){page=Math.min(pages-1,page+1);return true;}
        }
        int start=page*PAGE_SIZE;
        for(int i=start;i<Math.min(Skins.count(slot),start+PAGE_SIZE);i++){
            int cell=i-start;
            if(inside(mx,my,tileX(cell),tileY(cell),58,40)){Skins.choose(slot,i);changed=true;return true;}
        }
        if(inside(mx,my,x+196,y+246,62,18)){Skins.choose(slot,-1);changed=true;return true;}
        if(inside(mx,my,x+268,y+246,54,18)){onClose();return true;}
        return false;
    }
    @Override public void onClose(){super.onClose();if(changed||Skins.needsRefresh())Skins.apply(minecraft);}
    @Override public boolean isPauseScreen(){return false;}
}
