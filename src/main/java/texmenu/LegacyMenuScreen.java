package texmenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Compact alternative: the same continuous category list, without changing saved selections. */
public class LegacyMenuScreen extends Screen {
    private static final int W=436,H=268,LEFT=106,PAGE_SIZE=20,SIDE_TOP=8,SIDE_HEIGHT=252;
    private static int tab=0;
    private int section=0,page=0;
    private boolean changed;
    private final SidebarScroll sidebar=new SidebarScroll(Catalog.TABS.length,SIDE_HEIGHT,tab);
    private final OpenMotion motion=new OpenMotion();
    public LegacyMenuScreen(boolean changed){super(Component.literal("Hefner packs"));this.changed=changed;}
    private float scale(){return Math.max(.05f,Math.min(1f,Math.min((width-12f)/W,(height-12f)/H))*motion.scale());}
    private float left(){return (width-W*scale())/2f;}
    private float top(){return (height-H*scale())/2f+motion.lift();}
    private int localX(double x){return (int)Math.floor((x-left())/scale());}
    private int localY(double y){return (int)Math.floor((y-top())/scale());}
    private static boolean inside(double mx,double my,int x,int y,int w,int h){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    private static void box(GuiGraphics g,int x,int y,int w,int h,int color){
        g.fill(x+3,y,x+w-3,y+h,color);g.fill(x+1,y+1,x+3,y+h-1,color);
        g.fill(x+w-3,y+1,x+w-1,y+h-1,color);g.fill(x,y+3,x+1,y+h-3,color);g.fill(x+w-1,y+3,x+w,y+h-3,color);
    }
    private String fit(String s,int w){
        if(UiFont.width(font,s)<=w)return s;
        while(!s.isEmpty()&&UiFont.width(font,s+"…")>w)s=s.substring(0,s.length()-1);
        return s+"…";
    }
    private int selectedSlot(){return Catalog.TAB_SLOTS[tab][section];}
    private int chipWidth(){return 308/Catalog.TAB_SLOTS[tab].length;}
    private int tileX(int i){return LEFT+11+(i%5)*62;}
    private int tileY(int i){return 56+(i/5)*45;}
    private void label(GuiGraphics g,String text,int x,int y,int color){UiFont.draw(g,font,text,x,y,color);}
    private void center(GuiGraphics g,String text,int x,int y,int color){UiFont.center(g,font,text,x,y,color);}
    private void button(GuiGraphics g,int x,int y,int w,int h,String text,boolean active){
        box(g,x,y,w,h,active?0xFF7C4DDB:0xFF261D36);
        center(g,fit(text,w-4),x+w/2,y+(h-8)/2,0xFFFFFFFF);
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float delta){
        motion.beginFrame();sidebar.frame();
        int mx=motion.ready()?localX(mouseX):-10000,my=motion.ready()?localY(mouseY):-10000;
        g.pose().pushMatrix();g.pose().translate(left(),top());g.pose().scale(scale(),scale());
        box(g,0,0,W,H,0xF0100C18);g.fill(LEFT,1,LEFT+1,H-1,0xFF47365C);
        g.enableScissor(8,SIDE_TOP,104,SIDE_TOP+SIDE_HEIGHT);
        try{
            for(int t=0;t<Catalog.TABS.length;t++){
                int y=sidebar.rowY(t,SIDE_TOP);
                if(y+28<=SIDE_TOP||y>=SIDE_TOP+SIDE_HEIGHT)continue;
                boolean hover=my>=SIDE_TOP&&my<SIDE_TOP+SIDE_HEIGHT&&inside(mx,my,8,y,90,28);
                if(t==tab||hover)box(g,8,y,90,28,t==tab?0xFF533B89:0xFF261D36);
                CategoryIcons.draw(g,minecraft,t,15,y+3,22);
                label(g,fit(Catalog.TABS[t],54),43,y+9,0xFFF5F0FF);
            }
        }finally{g.disableScissor();}
        g.fill(100,SIDE_TOP,103,SIDE_TOP+SIDE_HEIGHT,0xFF302344);
        int sy=sidebar.thumbY(SIDE_TOP);g.fill(100,sy,103,sy+sidebar.thumbHeight(),0xFFB98CFF);
        label(g,"Hefner packs",LEFT+11,10,0xFFB98CFF);
        button(g,W-90,6,80,18,"Hefner UI",false);
        g.fill(LEFT+7,28,W-7,29,0xFF47365C);
        int[] slots=Catalog.TAB_SLOTS[tab];
        if(slots.length==1)label(g,Catalog.SLOT_LABELS[slots[0]],LEFT+11,39,0xFFB98CFF);
        else for(int i=0;i<slots.length;i++)button(g,LEFT+11+i*chipWidth(),33,chipWidth()-3,18,Catalog.SLOT_LABELS[slots[i]],i==section);
        int slot=selectedSlot(),count=Skins.count(slot),pages=Catalog.variantPages(slot,PAGE_SIZE);
        page=Math.min(page,pages-1);int start=page*PAGE_SIZE;
        boolean modelCards=false;
        for(int i=start;i<Math.min(count,start+PAGE_SIZE);i++){
            int cell=i-start,tx=tileX(cell),ty=tileY(cell);
            boolean selected=Skins.chosen(slot)==i,hover=inside(mx,my,tx,ty,58,43);
            g.fill(tx,ty,tx+58,ty+43,selected?0xFF3A2560:hover?0xFF261D36:0xFF19131F);
            if(selected)g.fill(tx,ty+42,tx+58,ty+43,0xFFB98CFF);
            String detail=VariantPreview.detail(slot,i);
            modelCards|=VariantPreview.modelOnly(slot,i);
            int previewSize=detail.isEmpty()?28:19;
            VariantPreview.draw(g,minecraft,slot,i,tx+(58-previewSize)/2,ty+1,previewSize);
            center(g,fit(Skins.name(slot,i),55),tx+29,ty+(detail.isEmpty()?31:21),0xFFD8D0E8);
            if(!detail.isEmpty())center(g,detail,tx+29,ty+32,0xFFBEB2D4);
        }
        if(modelCards && count<=5)label(g,"× — масштаб в руке; текстура обычная",LEFT+11,105,0xFFBEB2D4);
        if(pages>1){
            button(g,LEFT+10,H-24,20,18,"<",false);button(g,LEFT+73,H-24,20,18,">",false);
            center(g,(page+1)+"/"+pages,LEFT+51,H-19,0xFFB98CFF);
        }else label(g,"Вариантов: "+count,LEFT+11,H-19,0xFFB98CFF);
        button(g,W-134,H-24,62,18,"Обычная",false);button(g,W-62,H-24,54,18,"Готово",true);
        g.pose().popMatrix();
    }
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean doubleClick){
        if(!motion.ready())return true;
        if(event.button()!=0)return false;
        int mx=localX(event.x()),my=localY(event.y());
        if(inside(mx,my,W-90,6,80,18)){
            UiSettings.classic=false;UiSettings.save();minecraft.setScreen(new MenuScreen(changed));return true;
        }
        if(mx>=8&&mx<98){int t=sidebar.hit(my,SIDE_TOP);if(t>=0){tab=t;section=0;page=0;return true;}}
        int[] slots=Catalog.TAB_SLOTS[tab];
        if(slots.length>1)for(int i=0;i<slots.length;i++)if(inside(mx,my,LEFT+11+i*chipWidth(),33,chipWidth()-3,18)){section=i;page=0;return true;}
        int slot=selectedSlot(),pages=Catalog.variantPages(slot,PAGE_SIZE);
        if(pages>1){
            if(inside(mx,my,LEFT+10,H-24,20,18)){page=Math.max(0,page-1);return true;}
            if(inside(mx,my,LEFT+73,H-24,20,18)){page=Math.min(pages-1,page+1);return true;}
        }
        int start=page*PAGE_SIZE;
        for(int i=start;i<Math.min(Skins.count(slot),start+PAGE_SIZE);i++){
            if(inside(mx,my,tileX(i-start),tileY(i-start),58,43)){Skins.choose(slot,i);changed=true;return true;}
        }
        if(inside(mx,my,W-134,H-24,62,18)){Skins.choose(slot,-1);changed=true;return true;}
        if(inside(mx,my,W-62,H-24,54,18)){onClose();return true;}
        return false;
    }
    @Override public boolean mouseScrolled(double mx,double my,double horizontal,double vertical){
        if(!motion.ready())return true;
        int x=localX(mx),y=localY(my);
        if(inside(x,y,8,SIDE_TOP,96,SIDE_HEIGHT)){sidebar.scroll(vertical);return true;}
        if(inside(x,y,LEFT,29,W-LEFT,H-29)){
            int pages=Catalog.variantPages(selectedSlot(),PAGE_SIZE);
            if(vertical!=0&&pages>1)page=Math.max(0,Math.min(pages-1,page+(vertical<0?1:-1)));
            return true;
        }
        return false;
    }
    @Override public void onClose(){super.onClose();if(changed||Skins.needsRefresh())Skins.apply(minecraft);}
    @Override public boolean isPauseScreen(){return false;}
}
