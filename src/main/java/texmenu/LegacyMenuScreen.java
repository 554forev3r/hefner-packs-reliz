package texmenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Compact alternative: the same continuous category list, without changing saved selections. */
public class LegacyMenuScreen extends Screen {
    private static final int W=436,H=268,LEFT=106,SIDE_TOP=8,SIDE_HEIGHT=252;
    private static final int CONTENT_TOP=33,CONTENT_BOTTOM=H-27;
    private static int tab=0;
    private final CatalogScroll catalogScroll=new CatalogScroll(CONTENT_BOTTOM-CONTENT_TOP,58,43,4,2,W-LEFT-20);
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
    private void label(GuiGraphics g,String text,int x,int y,int color){UiFont.draw(g,font,text,x,y,color);}
    private void center(GuiGraphics g,String text,int x,int y,int color){UiFont.center(g,font,text,x,y,color);}
    private void button(GuiGraphics g,int x,int y,int w,int h,String text,boolean active){
        box(g,x,y,w,h,active?0xFF7C4DDB:0xFF261D36);
        center(g,fit(text,w-4),x+w/2,y+(h-8)/2,0xFFFFFFFF);
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float delta){
        motion.beginFrame();sidebar.frame();catalogScroll.frame(tab);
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
        int cardW=catalogScroll.cardW(),cardH=catalogScroll.cardH();
        g.enableScissor(LEFT+8,CONTENT_TOP,W-9,CONTENT_BOTTOM);
        try{
            for(CatalogScroll.Group group:catalogScroll.groups()){
                int slot=group.slot(),headerY=catalogScroll.y(CONTENT_TOP,group.top());
                if(catalogScroll.visible(headerY,CatalogScroll.HEADER,CONTENT_TOP)){
                    label(g,fit(Catalog.SLOT_LABELS[slot],W-LEFT-92),LEFT+11,headerY+6,0xFFB98CFF);
                    button(g,W-80,headerY+1,68,17,"Обычная",Skins.chosen(slot)<0);
                }
                if(group.count()==0&&catalogScroll.visible(headerY+CatalogScroll.HEADER,20,CONTENT_TOP))
                    label(g,"Вариантов пока нет",LEFT+11,headerY+CatalogScroll.HEADER+4,0xFFBEB2D4);
                for(int i=0;i<group.count();i++){
                    int tx=LEFT+11+(i%catalogScroll.columns())*catalogScroll.colStep(), ty=catalogScroll.y(CONTENT_TOP,catalogScroll.cardTop(group,i));
                    if(!catalogScroll.visible(ty,cardH,CONTENT_TOP))continue;
                    boolean selected=Skins.chosen(slot)==i,hover=my>=CONTENT_TOP&&my<CONTENT_BOTTOM&&inside(mx,my,tx,ty,cardW,cardH);
                    g.fill(tx,ty,tx+cardW,ty+cardH,selected?0xFF3A2560:hover?0xFF261D36:0xFF19131F);
                    if(selected)g.fill(tx,ty+cardH-1,tx+cardW,ty+cardH,0xFFB98CFF);
                    String detail=VariantPreview.detail(slot,i);
                    int previewSize=Math.max(5,Math.min(cardW-4,cardH-(detail.isEmpty()?15:24)));
                    VariantPreview.draw(g,minecraft,slot,i,tx+(cardW-previewSize)/2,ty+1,previewSize);
                    center(g,fit(Skins.name(slot,i),cardW-3),tx+cardW/2,ty+cardH-(detail.isEmpty()?12:22),0xFFD8D0E8);
                    if(!detail.isEmpty())center(g,detail,tx+cardW/2,ty+cardH-11,0xFFBEB2D4);
                }
                int noteY=catalogScroll.y(CONTENT_TOP,group.noteTop());
                if(group.note()&&catalogScroll.visible(noteY,14,CONTENT_TOP))
                    label(g,fit("× — масштаб в руке; текстура обычная",W-LEFT-25),LEFT+11,noteY+2,0xFFBEB2D4);
            }
        }finally{g.disableScissor();}
        if(catalogScroll.max()>0){
            g.fill(W-7,CONTENT_TOP,W-4,CONTENT_BOTTOM,0xFF302344);
            int thumb=catalogScroll.thumbY(CONTENT_TOP);
            g.fill(W-7,thumb,W-4,thumb+catalogScroll.thumbHeight(),0xFFB98CFF);
        }
        label(g,"Вариантов: "+catalogScroll.count(),LEFT+11,H-19,0xFFB98CFF);
        button(g,W-62,H-24,54,18,"Готово",true);
        g.pose().popMatrix();
    }
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean doubleClick){
        if(!motion.ready())return true;
        if(event.button()!=0)return false;
        int mx=localX(event.x()),my=localY(event.y());
        if(inside(mx,my,W-90,6,80,18)){
            UiSettings.classic=false;UiSettings.save();minecraft.setScreen(new MenuScreen(changed));return true;
        }
        if(mx>=8&&mx<98){int t=sidebar.hit(my,SIDE_TOP);if(t>=0){tab=t;catalogScroll.reset(t);return true;}}
        CatalogScroll.Hit hit=catalogScroll.hit(tab,mx,my,CONTENT_TOP,LEFT+11,W-80,68);
        if(hit!=null){Skins.choose(hit.slot(),hit.index());changed=true;return true;}
        if(inside(mx,my,W-62,H-24,54,18)){onClose();return true;}
        return false;
    }
    @Override public boolean mouseScrolled(double mx,double my,double horizontal,double vertical){
        if(!motion.ready())return true;
        int x=localX(mx),y=localY(my);
        if(inside(x,y,8,SIDE_TOP,96,SIDE_HEIGHT)){sidebar.scroll(vertical);return true;}
        if(inside(x,y,LEFT,29,W-LEFT,H-29)){
            catalogScroll.wheel(tab,vertical);
            return true;
        }
        return false;
    }
    @Override public void onClose(){UiSounds.closeMenu(minecraft);super.onClose();if(changed||Skins.needsRefresh())Skins.apply(minecraft);}
    @Override public boolean isPauseScreen(){return false;}
}
