package texmenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import java.util.Random;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.Arrays;

public class MenuScreen extends Screen {
    private static final int W = 660, H = 360;
    private static final int LEFT = 120, RIGHT = 477, HEADER = 59;
    private static final int WHITE = 0xFFF5F0FF, MUTED = 0xFFBEB2D4;
    private static final String[] TABS = Catalog.TABS;
    private static final int SNOW_NORMAL = 280, SNOW_MAX = 420;
    private static final float[] SNOW_X = new float[SNOW_MAX], SNOW_Y = new float[SNOW_MAX];
    private static final float[] SNOW_SPEED = new float[SNOW_MAX], SNOW_WIND = new float[SNOW_MAX];
    private static final int[] SNOW_SIZE = new int[SNOW_MAX], SNOW_OPACITY = new int[SNOW_MAX];
    private final long snowStart = System.nanoTime();
    static {
        Random random = new Random(554);
        for (int i = 0; i < SNOW_MAX; i++) {
            SNOW_X[i] = random.nextFloat();
            SNOW_Y[i] = random.nextFloat();
            // Three sizes and speed layers for a natural, dense snowfall.
            float depth = random.nextFloat();
            SNOW_SIZE[i] = depth < .62f ? 1 : depth < .91f ? 2 : 3;
            SNOW_SPEED[i] = 17 + depth * 34 + random.nextFloat() * 7;
            SNOW_WIND[i] = SNOW_SPEED[i] * (.48f + random.nextFloat() * .23f);
            SNOW_OPACITY[i] = 100 + Math.round(depth * 125);
        }
    }

    private static int tab = 0;
    private static final int SIDE_TOP=55, SIDE_HEIGHT=198;
    private final SidebarScroll sidebar=new SidebarScroll(TABS.length,SIDE_HEIGHT,tab);
    private final OpenMotion motion=new OpenMotion();
    private static final int CONTENT_TOP=HEADER+5, CONTENT_BOTTOM=H-39;
    private final CatalogScroll catalogScroll=new CatalogScroll(CONTENT_BOTTOM-CONTENT_TOP,63,59,4,3,RIGHT-LEFT-22);
    private boolean changed, settings, info;
    private final WallpaperWheel wheel=new WallpaperWheel();
    private static final int WHEEL_CX=298, WHEEL_CY=187, WHEEL_RX=135, WHEEL_RY=103;
    private static final int WHEEL_CARD=37, GRID_COLS=3, GRID_ROWS=4, GRID_X=484, GRID_Y=65, GRID_W=52, GRID_H=55;
    private boolean wheelTab(){return Catalog.usesWheel(Catalog.TAB_SLOTS[tab][0]);}
    private void resetWheel(){if(wheelTab())wheel.reset(Skins.count(focusSlot)+1,focusIndex+1);}

    private int focusSlot=Catalog.TAB_SLOTS[tab][0], focusIndex=-1, colorPart=0;
    private int cacheSlot=-1,cacheIndex=-1;
    private float hueOverride=-1;
    private int[] cacheColors;
    private BufferedImage colorPreview;
    private static final int PX=RIGHT+12, PW=W-RIGHT-24;
    private static final int COLOR_Y=222, COLOR_H=38, HUE_Y=267;
    
    private static final int CLOUD_X=W-110, GEAR_X=W-76, CLOSE_X=W-36, INFO_X=W-144;
    private boolean signShown, treeLights, snowBoost;
    private long signChanged, snowballStarted, unlockUntil;
    private float signFrom;
    private int logoClicks;
    private int dragging = -1;
    private float dragScale;
    private String status = "";
    private long statusUntil;
    private int mouseX, mouseY;

    public MenuScreen() { this(false); }
    public MenuScreen(boolean changed) {
        super(Component.literal("Hefner packs"));
        this.changed = changed;
        chooseFocus(tab);
    }
    private void chooseFocus(int t) {
        focusSlot=Catalog.TAB_SLOTS[t][0];focusIndex=Skins.chosen(focusSlot);
        for(int slot:Catalog.TAB_SLOTS[t])if(Skins.chosen(slot)>=0){focusSlot=slot;focusIndex=Skins.chosen(slot);break;}
        colorPart=0;hueOverride=-1;cacheSlot=-1;resetWheel();
    }
    private void focus(int slot,int index) {
        focusSlot=slot;focusIndex=index;colorPart=0;hueOverride=-1;cacheSlot=-1;
    }
    private boolean canColor(){return TextureColors.eligible(focusSlot,focusIndex);}
    private int[] focusedColors(){return Skins.colors(focusSlot,focusIndex);}
    private float[] hsv(int[] c){
        int rgb=c[colorPart]<0?TextureColors.DEFAULTS[colorPart]:c[colorPart];
        float[] v=Color.RGBtoHSB(rgb>>>16&255,rgb>>>8&255,rgb&255,null);
        if(hueOverride>=0)v[0]=hueOverride;return v;
    }
    private void editColor(int mode,int x,int y){
        if(!canColor())return;
        float[] v=hsv(focusedColors());
        float t=Math.max(0,Math.min(1,(x-PX)/(float)(PW-1)));
        if(mode==4){v[1]=t;v[2]=1-Math.max(0,Math.min(1,(y-COLOR_Y)/(float)(COLOR_H-1)));}
        else hueOverride=v[0]=Math.min(.9999f,t);
        Skins.color(focusSlot,focusIndex,colorPart,Color.HSBtoRGB(v[0],v[1],v[2])&0xffffff);
        changed=true;
    }

    private float scale() {
        if (dragging >= 0) return dragScale;
        float fit = Math.min((width - 12f) / W, (height - 12f) / H);
        return Math.max(0.05f, Math.min(fit, fit * .92f * UiSettings.size / 100f)*motion.scale());
    }
    private float left() { return (width - W * scale()) / 2f; }
    private float top() { return (height - H * scale()) / 2f + motion.lift(); }
    private int localX(double x) { return (int)Math.floor((x - left()) / scale()); }
    private int localY(double y) { return (int)Math.floor((y - top()) / scale()); }

    private static int alpha(int color, int opacity) { return (color & 0xFFFFFF) | (Math.max(0, Math.min(255, opacity)) << 24); }
    private static int mix(int a, int b, float t) {
        int r = (int)(((a >> 16) & 255) * (1-t) + ((b >> 16) & 255) * t);
        int g = (int)(((a >> 8) & 255) * (1-t) + ((b >> 8) & 255) * t);
        int bl = (int)((a & 255) * (1-t) + (b & 255) * t);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }
    private static int accent() { return UiSettings.COLORS[UiSettings.theme]; }
    private static int shade(float t) { return mix(0xFF151024, accent(), t); }
    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
    private boolean hover(int x, int y, int w, int h) { return inside(mouseX, mouseY, x, y, w, h); }

    private static void round(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w,h)/2));
        if (r == 0) { g.fill(x, y, x+w, y+h, color); return; }
        g.fill(x, y+r, x+w, y+h-r, color);
        for (int i = 0; i < r; i++) {
            double dy = r-i-.5;
            int inset = Math.max(0, r-(int)Math.round(Math.sqrt(Math.max(0,r*r-dy*dy))));
            g.fill(x+inset, y+i, x+w-inset, y+i+1, color);
            g.fill(x+inset, y+h-i-1, x+w-inset, y+h-i, color);
        }
    }
    private static void outline(GuiGraphics g, int x, int y, int w, int h, int r, int border, int bg) {
        round(g,x,y,w,h,r,border);
        round(g,x+1,y+1,w-2,h-2,Math.max(0,r-1),bg);
    }
    private static int inset(int radius, int row) {
        if (row >= radius || radius == 0) return 0;
        double dy=radius-row-.5;
        return Math.max(0,radius-(int)Math.floor(Math.sqrt(Math.max(0,radius*radius-dy*dy))));
    }
    private static void border(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0,Math.min(r,Math.min(w,h)/2));
        if(r==0){
            g.fill(x,y,x+w,y+1,color);g.fill(x,y+h-1,x+w,y+h,color);
            g.fill(x,y+1,x+1,y+h-1,color);g.fill(x+w-1,y+1,x+w,y+h-1,color);return;
        }
        for(int i=0;i<r;i++){
            int outer=inset(r,i);
            int inner=i==0?w/2:Math.max(outer+1,1+inset(r-1,i-1));
            if(i==0){g.fill(x+outer,y,x+w-outer,y+1,color);g.fill(x+outer,y+h-1,x+w-outer,y+h,color);}
            else{
                g.fill(x+outer,y+i,x+inner,y+i+1,color);g.fill(x+w-inner,y+i,x+w-outer,y+i+1,color);
                g.fill(x+outer,y+h-i-1,x+inner,y+h-i,color);g.fill(x+w-inner,y+h-i-1,x+w-outer,y+h-i,color);
            }
        }
        g.fill(x,y+r,x+1,y+h-r,color);g.fill(x+w-1,y+r,x+w,y+h-r,color);
    }

    private void label(GuiGraphics g, String text, int x, int y, int color) { UiFont.draw(g,font,text,x,y,color); }
    private void center(GuiGraphics g, String text, int x, int y, int color) { UiFont.center(g,font,text,x,y,color); }
    private void title(GuiGraphics g, String text, int x, int y, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x,y);
        g.pose().scale(scale,scale);
        UiFont.title(g,font,text,0,0,color);
        g.pose().popMatrix();
    }
    private void art(GuiGraphics g, String name, int x, int y, int w, int h, int sourceW, int sourceH) {
        Identifier id=Identifier.fromNamespaceAndPath("texturemenu","textures/gui/hefner/"+name+".png");
        g.blit(RenderPipelines.GUI_TEXTURED,id,x,y,0,0,w,h,sourceW,sourceH,sourceW,sourceH);
    }
    private void skin(GuiGraphics g,int slot,int index,int x,int y,int size) {
        VariantPreview.draw(g,minecraft,slot,index,x,y,size);
    }

    @Override public void render(GuiGraphics g,int mx,int my,float delta) {
        motion.beginFrame();
        sidebar.frame();
        if(!settings){if(wheelTab())wheel.frame();else catalogScroll.frame(tab);}
        mouseX=motion.ready()?localX(mx):-10000; mouseY=motion.ready()?localY(my):-10000;
        // The menu is visible immediately; only its position and size animate.
        g.fill(0,0,width,height,alpha(0xFF070411,Math.round(68*motion.eased())));
        g.pose().pushMatrix();
        g.pose().translate(left(),top());
        g.pose().scale(scale(),scale());
        int radius=UiSettings.radius;
        if (UiSettings.glow) {
            for (int i=9;i>=1;i--) border(g,-i,-i,W+2*i,H+2*i,radius+i,alpha(accent(), 10+(9-i)*5));
        }
        round(g,0,0,W,H,radius,alpha(0xFF100C22,(int)(UiSettings.opacity*2.55f)));
        drawSnow(g);
        g.fill(LEFT,0,LEFT+1,H,alpha(accent(),85));
        g.fill(LEFT,HEADER, RIGHT,HEADER+1,alpha(accent(),75));
        if (!settings) g.fill(RIGHT,42,RIGHT+1,H-8,alpha(accent(),75));
        art(g,"snowbank",2,H-19,W-4,18,1160,38);
        drawHeader(g);
        drawSidebar(g);
        if (settings) drawSettings(g); else if(wheelTab())drawWallpaperWheel(g); else {drawCatalog(g);drawRight(g);}
        art(g,"tree",5,H-103,68,100,152,200);
        art(g,"snowman",64,H-43,26,38,62,74);
        art(g,"snowman",91,H-41,24,37,62,74);
        drawEasterEggs(g);
        border(g,0,0,W,H,radius,alpha(accent(),220));
        if (info) drawInfo(g);
        g.pose().popMatrix();
    }

    private static double wrap(double position, double range) {
        return position - Math.floor(position / range) * range;
    }

    private void drawSnow(GuiGraphics g) {
        double time = (System.nanoTime() - snowStart) / 1_000_000_000.0;
        int intensity = snowBoost ? Math.max(45, UiSettings.snow) : UiSettings.snow;
        int count = Math.round((snowBoost ? SNOW_MAX : SNOW_NORMAL) * intensity / 100f);
        // Drift down and left, inside the window only. White dots, no crosses or tinted flakes.
        for (int i = 0; i < count; i++) {
            int size = SNOW_SIZE[i];
            int x = 3 + (int)wrap(SNOW_X[i] * (W - 9) - time * SNOW_WIND[i], W - 9);
            int y = 3 + (int)wrap(SNOW_Y[i] * (H - 9) + time * SNOW_SPEED[i], H - 9);
            int cornerRow = Math.min(y, H - y - size);
            int margin = inset(UiSettings.radius, cornerRow) + 1;
            if (x < margin || x + size > W - margin) continue;
            int color = alpha(0xFFFFFFFF, SNOW_OPACITY[i]);
            if (size < 3) g.fill(x, y, x + size, y + size, color);
            else {
                g.fill(x + 1, y, x + 2, y + 3, color);
                g.fill(x, y + 1, x + 1, y + 2, color);
                g.fill(x + 2, y + 1, x + 3, y + 2, color);
            }
        }
    }

    private void drawHeader(GuiGraphics g) {
        art(g,"emblem",9,6,37,37,126,126);
        title(g,"Hefner",48,10,1.35f,accent());
        label(g,"PACKS",49,26,MUTED);
        String name=minecraft!=null?minecraft.getUser().getName():"";
        label(g,fit(name+" - "+Catalog.role(name),LEFT-16),10,43,MUTED);
        title(g,settings?"Настройки":TABS[tab],LEFT+12,9,1.65f,WHITE);
        if(settings)label(g,fit(name+" - "+Catalog.role(name),260),LEFT+12,29,MUTED);
        else if(tab!=0&&!wheelTab()) {
            int[] groups=Catalog.TAB_SLOTS[tab];
            int w=Math.min(107,(RIGHT-LEFT-26-(groups.length-1)*4)/groups.length);
            for(int j=0;j<groups.length;j++){
                int slot=groups[j],x=LEFT+12+j*(w+4);
                button(g,x,36,w,18,fit(Catalog.SLOT_LABELS[slot],w-6),slot==focusSlot);
            }
        }
        outline(g,CLOUD_X,8,28,28,14,snowBoost?accent():shade(.32f),hover(CLOUD_X,8,28,28)?shade(.38f):0xFF161027);
        art(g,"cloud",CLOUD_X+2,10,24,23,52,48);
        iconButton(g,GEAR_X,8,"gear",settings);
        iconButton(g,INFO_X,8,"info",info);
        iconButton(g,CLOSE_X,8,"close",false);
    }
    private void iconButton(GuiGraphics g,int x,int y,String icon,boolean selected) {
        outline(g,x,y,28,28,14,selected?accent():shade(.32f),selected||hover(x,y,28,28)?shade(.38f):0xFF161027);
        art(g,icon,x+4,y+4,20,20,40,40);
    }
    private void drawSidebar(GuiGraphics g) {
        g.enableScissor(8,SIDE_TOP,LEFT-5,SIDE_TOP+SIDE_HEIGHT);
        try{
            for(int t=0;t<TABS.length;t++){
                int y=sidebar.rowY(t,SIDE_TOP);
                if(y+28<=SIDE_TOP||y>=SIDE_TOP+SIDE_HEIGHT)continue;
                boolean active=!settings&&t==tab;
                boolean hovered=mouseY>=SIDE_TOP&&mouseY<SIDE_TOP+SIDE_HEIGHT&&hover(8,y,LEFT-20,28);
                if(active||hovered)outline(g,8,y,LEFT-20,28,8,active?accent():shade(.32f),active?shade(.66f):shade(.2f));
                CategoryIcons.draw(g,minecraft,t,15,y+3,22);
                label(g,fit(TABS[t],LEFT-49),43,y+9,WHITE);
            }
        }finally{g.disableScissor();}
        round(g,LEFT-8,SIDE_TOP,3,SIDE_HEIGHT,1,shade(.21f));
        round(g,LEFT-8,sidebar.thumbY(SIDE_TOP),3,sidebar.thumbHeight(),1,alpha(accent(),185));
    }

    private String fit(String value,int maxWidth){
        if(UiFont.width(font,value)<=maxWidth)return value;
        String result=value;
        while(!result.isEmpty() && UiFont.width(font,result+"…")>maxWidth)result=result.substring(0,result.length()-1);
        return result+"…";
    }
    private void switchTab(int t){
        tab=t;catalogScroll.reset(t);chooseFocus(t);
    }
    private void drawCatalog(GuiGraphics g) {
        int CARD_W=catalogScroll.cardW(),CARD_H=catalogScroll.cardH();
        g.enableScissor(LEFT+9,CONTENT_TOP,RIGHT-10,CONTENT_BOTTOM);
        try{
            for(CatalogScroll.Group group:catalogScroll.groups()){
                int slot=group.slot(), headerY=catalogScroll.y(CONTENT_TOP,group.top());
                boolean headerVisible=catalogScroll.visible(headerY,CatalogScroll.HEADER,CONTENT_TOP);
                if(headerVisible){
                    UiFont.title(g,font,fit(Catalog.SLOT_LABELS[slot],RIGHT-LEFT-100),LEFT+12,headerY+6,WHITE);
                    button(g,RIGHT-87,headerY+1,73,17,"Обычная",Skins.chosen(slot)<0);
                }
                if(group.count()==0 && catalogScroll.visible(headerY+CatalogScroll.HEADER,20,CONTENT_TOP))
                    label(g,"Вариантов пока нет",LEFT+12,headerY+CatalogScroll.HEADER+4,MUTED);
                for(int i=0;i<group.count();i++){
                    int x=LEFT+12+(i%catalogScroll.columns())*catalogScroll.colStep();
                    int y=catalogScroll.y(CONTENT_TOP,catalogScroll.cardTop(group,i));
                    if(!catalogScroll.visible(y,CARD_H,CONTENT_TOP))continue;
                    boolean selected=Skins.chosen(slot)==i;
                    boolean hovered=mouseY>=CONTENT_TOP&&mouseY<CONTENT_BOTTOM&&hover(x,y,CARD_W,CARD_H);
                    outline(g,x,y,CARD_W,CARD_H,Math.min(UiSettings.radius,7),selected?accent():shade(.28f),selected?shade(.42f):hovered?shade(.22f):0xEB100D1D);
                    if(selected)round(g,x+4,y+4,5,5,2,accent());
                    String detail=VariantPreview.detail(slot,i);
                    int previewSize=Math.max(8,Math.min(CARD_W-6,CARD_H-(detail.isEmpty()?16:30)));
                    skin(g,slot,i,x+(CARD_W-previewSize)/2,y+2,previewSize);
                    String name=Skins.name(slot,i);
                    if(name.equals("Akame"))name="Акаме";else if(name.equals("Haimiya"))name="Намия";
                    center(g,fit(name,CARD_W-4),x+CARD_W/2,y+CARD_H-(detail.isEmpty()?13:25),WHITE);
                    if(!detail.isEmpty())center(g,detail,x+CARD_W/2,y+CARD_H-13,selected?WHITE:MUTED);
                }
                int noteY=catalogScroll.y(CONTENT_TOP,group.noteTop());
                if(group.note()&&catalogScroll.visible(noteY,14,CONTENT_TOP))
                    label(g,fit("× — масштаб модели в руке; текстура обычная",RIGHT-LEFT-26),LEFT+12,noteY+2,MUTED);
            }
        }finally{g.disableScissor();}
        if(catalogScroll.max()>0){
            round(g,RIGHT-7,CONTENT_TOP,3,CONTENT_BOTTOM-CONTENT_TOP,1,shade(.21f));
            round(g,RIGHT-7,catalogScroll.thumbY(CONTENT_TOP),3,catalogScroll.thumbHeight(),1,alpha(accent(),185));
        }
        label(g,"Вариантов: "+catalogScroll.count(),LEFT+12,H-27,MUTED);
        
    }
    /** Hefner's radial picker: a full orbit of miniatures, large live preview,
     * and an independently scrollable grid. The grid and the orbit select the same ID. */
    private void chooseWall(int position,boolean reveal){
        wheel.select(position,reveal);
        int index=wheel.selected()-1;
        Skins.choose(focusSlot,index);focus(focusSlot,index);changed=true;
    }
    private String wallName(int card){
        return card==0?"Обычная":Skins.name(focusSlot,card-1);
    }
    private void wallArt(GuiGraphics g,int card,int x,int y,int w,int h,boolean slots){
        WallpaperPreview.draw(g,minecraft,focusSlot,card-1,x,y,w,h,slots);
    }
    private int ringX(int offset){return WHEEL_CX+(int)Math.round(WHEEL_RX*Math.sin(wheel.angle(offset)));}
    private int ringY(int offset){return WHEEL_CY-(int)Math.round(WHEEL_RY*Math.cos(wheel.angle(offset)));}
    private void drawWallpaperWheel(GuiGraphics g){
        int sel=wheel.selected();
        int total=wheel.count();
        center(g,fit(wallName(sel),RIGHT-LEFT-24),WHEEL_CX,38,WHITE);
        // Subtle full circle, made from two separate accent bands; no external UI artwork.
        for(int j=0;j<120;j++){
            double a=j*Math.PI/60;
            int x=WHEEL_CX+(int)Math.round(WHEEL_RX*Math.sin(a));
            int y=WHEEL_CY-(int)Math.round(WHEEL_RY*Math.cos(a));
            round(g,x-2,y-2,5,5,2,alpha(accent(),45));
        }
        int n=Math.min(10,total);
        for(int j=0;j<n;j++){
            int off=j-n/2,card=wheel.ringCard(off);
            int x=ringX(off)-WHEEL_CARD/2,y=ringY(off)-WHEEL_CARD/2;
            boolean selected=card==sel;
            outline(g,x,y,WHEEL_CARD,WHEEL_CARD,7,selected?accent():shade(.36f),selected?shade(.5f):0xF0131021);
            wallArt(g,card,x+3,y+3,WHEEL_CARD-6,WHEEL_CARD-6,false);
            if(selected)border(g,x-2,y-2,WHEEL_CARD+4,WHEEL_CARD+4,8,accent());
        }
        int pw=focusSlot==Catalog.INVENTORY?136:156,ph=focusSlot==Catalog.INVENTORY?128:110;
        int px=WHEEL_CX-pw/2,py=WHEEL_CY-ph/2;
        outline(g,px-5,py-5,pw+10,ph+10,9,shade(.62f),0xF0100D1D);
        wallArt(g,sel,px,py,pw,ph,true);
        button(g,LEFT+11,176,26,22,"‹",false);
        button(g,RIGHT-37,176,26,22,"›",false);
        center(g,(sel==0?"Стандарт":sel+" / "+(total-1)),WHEEL_CX,311,MUTED);
        label(g,"Колёсико мыши — вращать",LEFT+12,H-24,MUTED);
        label(g,"Варианты: "+(total-1),GRID_X,48,WHITE);
        for(int j=0;j<GRID_COLS*GRID_ROWS;j++){
            int card=wheel.gridStart()+j;
            if(card>=total)break;
            int x=GRID_X+(j%GRID_COLS)*56,y=GRID_Y+(j/GRID_COLS)*57;
            outline(g,x,y,GRID_W,GRID_H,6,card==sel?accent():shade(.32f),card==sel?shade(.47f):hover(x,y,GRID_W,GRID_H)?shade(.28f):0xEE100D1D);
            wallArt(g,card,x+3,y+3,GRID_W-6,GRID_H-18,false);
            scaledCenter(g,wallName(card),x+GRID_W/2,y+GRID_H-12,GRID_W-4,WHITE);
        }
        if(total>GRID_COLS*GRID_ROWS){
            button(g,GRID_X,294,52,20,"‹",false);
            center(g,(wheel.gridStart()/GRID_COLS+1)+" / "+Math.max(1,(total+GRID_COLS-1)/GRID_COLS-GRID_ROWS+1),GRID_X+80,300,MUTED);
            button(g,GRID_X+112,294,52,20,"›",false);
        }
        button(g,GRID_X,H-34,164,24,"Применить",true);
    }
    private boolean clickWallpaper(int x,int y){
        if(inside(x,y,GRID_X,H-34,164,24)){onClose();return true;}
        if(inside(x,y,LEFT+11,176,26,22)){chooseWall(wheel.selected()-1,true);return true;}
        if(inside(x,y,RIGHT-37,176,26,22)){chooseWall(wheel.selected()+1,true);return true;}
        if(inside(x,y,GRID_X,294,52,20)){wheel.scrollGrid(-1);return true;}
        if(inside(x,y,GRID_X+112,294,52,20)){wheel.scrollGrid(1);return true;}
        for(int j=0;j<GRID_COLS*GRID_ROWS;j++){
            int card=wheel.gridStart()+j;
            if(card>=wheel.count())break;
            if(inside(x,y,GRID_X+(j%GRID_COLS)*56,GRID_Y+(j/GRID_COLS)*57,GRID_W,GRID_H)){
                chooseWall(card,false);return true;
            }
        }
        int n=Math.min(10,wheel.count());
        for(int j=0;j<n;j++){
            int off=j-n/2;
            if(inside(x,y,ringX(off)-WHEEL_CARD/2,ringY(off)-WHEEL_CARD/2,WHEEL_CARD,WHEEL_CARD)){
                chooseWall(wheel.ringCard(off),true);return true;
            }
        }
        return false;
    }
    private void drawRight(GuiGraphics g) {
        if(settings)return;
        int cx=PX+PW/2;
        outline(g,PX,43,PW,149,9,shade(.28f),0xD9100D1D);
        label(g,"Предпросмотр",PX+8,50,MUTED);
        // Paint a subtle backlight underneath the selected sprite, not behind the controls.
        for(int i=0;i<5;i++)round(g,cx-46+i*7,63+i*7,92-i*14,92-i*14,45-i*7,alpha(accent(),12+i*3));
        int[] colors=focusedColors();
        if(focusIndex<0){CategoryIcons.draw(g,minecraft,tab,cx-48,62,96);}
        else if(canColor()&&TextureColors.any(colors)){
            if(cacheSlot!=focusSlot||cacheIndex!=focusIndex||!Arrays.equals(cacheColors,colors)){
                cacheSlot=focusSlot;cacheIndex=focusIndex;cacheColors=colors.clone();
                try{colorPreview=TextureColors.preview(focusSlot,focusIndex,colors);}catch(Exception e){colorPreview=null;}
            }
            if(colorPreview==null)skin(g,focusSlot,focusIndex,cx-48,62,96);
            else drawPixels(g,colorPreview,cx-48,62,3);
        }else skin(g,focusSlot,focusIndex,cx-48,62,96);
        String name=focusIndex<0?"Обычная текстура":Skins.name(focusSlot,focusIndex);
        center(g,fit(name,PW-12),cx,163,WHITE);
        center(g,TextureColors.importedTrident(focusSlot,focusIndex)?"Бросок: EMF + ETF":fit(Catalog.SLOT_LABELS[focusSlot],PW-12),cx,177,MUTED);
        if(canColor()){
            String[] names=focusSlot==27?new String[]{"Зубцы","Древко","Тени"}:new String[]{"Клинок","Рукоять","Тени"};
            int w=(PW-8)/3;
            for(int j=0;j<3;j++)button(g,PX+j*(w+4),199,w,18,names[j],colorPart==j);
            float[] v=hsv(colors);
            // Saturation/value field and independent hue strip, both clickable and draggable.
            for(int yy=0;yy<COLOR_H;yy+=3)for(int xx=0;xx<PW;xx+=4){
                int c=Color.HSBtoRGB(v[0],xx/(float)(PW-1),1-yy/(float)(COLOR_H-1));
                g.fill(PX+xx,COLOR_Y+yy,PX+Math.min(PW,xx+4),COLOR_Y+Math.min(COLOR_H,yy+3),c);
            }
            int px=PX+Math.min(PW-1,Math.round(v[1]*(PW-1))),py=COLOR_Y+Math.round((1-v[2])*(COLOR_H-1));
            border(g,px-3,py-3,7,7,3,WHITE);
            for(int xx=0;xx<PW;xx+=2)g.fill(PX+xx,HUE_Y,PX+Math.min(PW,xx+2),HUE_Y+7,Color.HSBtoRGB(xx/(float)(PW-1),1,1));
            int hx=PX+Math.round(v[0]*(PW-1));border(g,hx-2,HUE_Y-2,5,11,2,WHITE);
            int rgb=colors[colorPart]<0?Color.HSBtoRGB(v[0],v[1],v[2])&0xffffff:colors[colorPart];
            round(g,PX,283,13,13,3,0xff000000|rgb);
            label(g,colors[colorPart]<0?"Цвет не задан":String.format("#%06X",rgb),PX+18,286,MUTED);
            button(g,PX,302,PW,18,"Сбросить цвета",false);
        }else if(focusIndex>=0&&focusSlot==27){
            center(g,"Вариант модели",cx,216,MUTED);
        }
        button(g,PX,H-34,PW,24,"Применить",true);
    }
    private static void drawPixels(GuiGraphics g,BufferedImage im,int x,int y,int scale){
        for(int row=0;row<im.getHeight();row++)for(int col=0;col<im.getWidth();){
            int c=im.getRGB(col,row),end=col+1;
            while(end<im.getWidth()&&im.getRGB(end,row)==c)end++;
            if((c>>>24)!=0)g.fill(x+col*scale,y+row*scale,x+end*scale,y+(row+1)*scale,c);
            col=end;
        }
    }
    private void scaledCenter(GuiGraphics g,String text,int x,int y,int maxWidth,int color) {
        float factor=Math.min(1f,maxWidth/(float)Math.max(1,UiFont.width(font,text)));
        g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(factor,factor);
        UiFont.center(g,font,text,0,0,color);g.pose().popMatrix();
    }
    private float signProgress(){
        float t=Math.max(0,Math.min(1,(System.nanoTime()-signChanged)/250_000_000f));
        return signFrom+((signShown?1f:0f)-signFrom)*t*t*(3-2*t);
    }
    private void drawEasterEggs(GuiGraphics g){
        float sign=signProgress();
        if(sign>.01f){
            int sy=H-41-Math.round(22*sign);
            int a=Math.round(255*sign);
            g.fill(LEFT-20,sy+14,LEFT-17,sy+29,alpha(0xFF6D432D,a));
            outline(g,LEFT-81,sy,74,18,3,alpha(0xFFD6AF75,a),alpha(0xFF563D34,a));
            scaledCenter(g,"sosonut554",LEFT-44,sy+5,66,alpha(WHITE,a));
        }
        if(treeLights){
            int[][] lights={{44,228},{35,246},{52,250},{25,265},{58,269},{37,281},{20,288},{60,286}};
            int[] colors={0xFFFFDD55,0xFFFF5989,0xFF8CFFBD,0xFFC993FF};
            for(int i=0;i<lights.length;i++){
                int lx=lights[i][0],ly=lights[i][1]+H-324,c=colors[i%colors.length];
                round(g,lx-4,ly-4,9,9,4,alpha(c,80));round(g,lx-2,ly-2,5,5,2,c);
            }
        }
        float ball=(System.nanoTime()-snowballStarted)/650_000_000f;
        if(snowballStarted!=0&&ball>=0&&ball<1){
            int tx=Math.max(9,Math.min(W-9,mouseX)),ty=Math.max(9,Math.min(H-9,mouseY));
            int bx=Math.round(77+(tx-77)*ball),by=Math.max(5,Math.round((H-34)+(ty-(H-34))*ball-(float)Math.sin(ball*Math.PI)*40));
            round(g,bx-4,by-4,9,9,4,0xFFFAF8FF);g.fill(bx-2,by+2,bx+3,by+4,0xFFCBC1E8);
        }
        long now=System.currentTimeMillis();
        if(now<unlockUntil){
            outline(g,190,48,222,24,7,accent(),0xFF20122F);
            center(g,"Открыт секретный тотем!",301,56,WHITE);
        }
    }
    private boolean clickEasterEgg(int x,int y){
        if(inside(x,y,91,H-41,24,37)){
            signFrom=signProgress();signShown=!signShown;signChanged=System.nanoTime();return true;
        }
        if(inside(x,y,64,H-43,26,38)){
            snowballStarted=System.nanoTime();return true;
        }
        if(inside(x,y,5,H-103,65,92)){
            treeLights=!treeLights;return true;
        }
        if(inside(x,y,CLOUD_X,8,28,28)){snowBoost=!snowBoost;return true;}
        if(inside(x,y,8,5,106,43)||false){
            if(!UiSettings.secretTotem&&++logoClicks>=5){
                UiSettings.secretTotem=true;UiSettings.save();if(tab==2)chooseFocus(tab);unlockUntil=System.currentTimeMillis()+3000;
            }
            return true;
        }
        return false;
    }
    private void button(GuiGraphics g,int x,int y,int w,int h,String name,boolean primary) {
        outline(g,x,y,w,h,Math.min(8,UiSettings.radius),primary?accent():shade(.4f),primary?shade(hover(x,y,w,h)?.8f:.64f):hover(x,y,w,h)?shade(.32f):shade(.12f));
        center(g,name,x+w/2,y+(h-8)/2,WHITE);
    }

    private void group(GuiGraphics g,int y,int h,String title) {
        outline(g,LEFT+5,y,RIGHT-LEFT-9,h,Math.min(10,UiSettings.radius),shade(.36f),alpha(0xFF100C21,185));
        label(g,title,LEFT+15,y+8,accent());
    }
    private static final int SX=LEFT+165, SW=144;
    private void slider(GuiGraphics g,int y,String name,int value,int min,int max,String suffix) {
        label(g,name,LEFT+16,y+1,WHITE);
        int pos=SX+Math.round((value-min)/(float)(max-min)*SW);
        round(g,SX,y+3,SW,6,3,shade(.23f));
        if(pos>SX) round(g,SX,y+3,pos-SX,6,3,accent());
        round(g,pos-5,y,10,12,5,accent());
        outline(g,SX+SW+10,y-3,43,18,6,shade(.34f),0xFF161027);
        center(g,value+suffix,SX+SW+31,y+2,WHITE);
    }
    // Settings span the full content width; the catalog preview is hidden here.
    private static final int SET_X=393, SET_SW=170;
    private void settingsGroup(GuiGraphics g,int y,int h,String heading){
        outline(g,LEFT+5,y,W-LEFT-18,h,10,shade(.36f),alpha(0xFF100C21,185));
        label(g,heading,LEFT+15,y+7,accent());
    }
    private void settingsSlider(GuiGraphics g,int y,String name,int value,int min,int max,String suffix){
        label(g,name,LEFT+16,y+1,WHITE);
        int pos=SET_X+Math.round((value-min)/(float)(max-min)*SET_SW);
        round(g,SET_X,y+3,SET_SW,6,3,shade(.23f));
        if(pos>SET_X)round(g,SET_X,y+3,pos-SET_X,6,3,accent());
        round(g,pos-5,y,10,12,5,accent());
        outline(g,SET_X+SET_SW+12,y-3,48,18,6,shade(.34f),0xFF161027);
        center(g,value+suffix,SET_X+SET_SW+36,y+2,WHITE);
    }
    private void drawSettings(GuiGraphics g) {
        settingsGroup(g,50,128,"●  Основные настройки");
        settingsSlider(g,70,"Прозрачность интерфейса",UiSettings.opacity,50,100,"%");
        settingsSlider(g,91,"Размер меню",UiSettings.size,75,120,"%");
        settingsSlider(g,112,"Размер карточек",UiSettings.cardSize,75,160,"%");
        label(g,"Свечение",LEFT+16,136,WHITE);
        round(g,SET_X+SET_SW+16,130,40,17,8,UiSettings.glow?shade(.7f):shade(.22f));
        round(g,SET_X+SET_SW+(UiSettings.glow?39:19),132,13,13,6,WHITE);
        settingsSlider(g,155,"Интенсивность снегопада",UiSettings.snow,0,100,"%");
        settingsGroup(g,184,100,"●  Внешний вид");
        label(g,"Цветовая тема",LEFT+16,204,WHITE);
        for(int i=0;i<UiSettings.COLORS.length;i++){
            int x=SET_X+(i%6)*24, y=198+(i/6)*19;
            outline(g,x,y,19,18,4,UiSettings.theme==i?WHITE:shade(.45f),UiSettings.COLORS[i]);
        }
        label(g,UiSettings.THEMES[UiSettings.theme],SET_X+160,210,accent());
        label(g,"Шрифт",LEFT+16,243,WHITE);
        button(g,SET_X,236,217,19,UiSettings.FONTS[UiSettings.fontStyle]+"  >",false);
        settingsSlider(g,266,"Скругление рамок",UiSettings.radius,0,20,"px");
        button(g,LEFT+12,292,237,20,"Сброс настроек",false);
        button(g,LEFT+255,292,245,20,"Сохранить настройки",true);
        button(g,LEFT+12,316,237,20,"Информация о версии",false);
        button(g,LEFT+255,316,245,20,"Стандартный вид",false);
        if(System.currentTimeMillis()<statusUntil)center(g,status,LEFT+(W-LEFT)/2,342,accent());
    }
    private void drawInfo(GuiGraphics g) {
        round(g,0,0,W,H,UiSettings.radius,0xB5080610);
        outline(g,145,99,290,125,12,accent(),0xFF181127);
        title(g,"Hefner packs",164,116,1.6f,accent());
        label(g,"Версия 1.4.0 • Minecraft 1.21.11",164,143,WHITE);
        label(g,"Fabric • Открыть меню: Right Shift",164,159,MUTED);
        button(g,251,187,78,22,"Закрыть",true);
    }
    private void status(String value) { status=value;statusUntil=System.currentTimeMillis()+2500; }
    private void setSlider(int index,int x) {
        float p=Math.max(0,Math.min(1,(x-SET_X)/(float)SET_SW));
        switch(index) {
            case 0 -> UiSettings.opacity=50+Math.round(p*50);
            case 1 -> UiSettings.size=75+Math.round(p*45);
            case 2 -> UiSettings.snow=Math.round(p*100);
            case 3 -> UiSettings.radius=Math.round(p*20);
            case 6 -> UiSettings.cardSize=75+Math.round(p*85);
        }
    }

    private void setSettings(boolean open) {
        if(settings==open)return;
        settings=open;
        if(!open){dragging=-1;UiSettings.save();}
        UiSounds.settingsChanged(minecraft,open);
    }

    @Override public boolean mouseClicked(MouseButtonEvent event,boolean doubleClick) {
        if(!motion.ready())return true;
        if(event.button()!=0)return false;
        int x=localX(event.x()),y=localY(event.y());
        if(info){if(inside(x,y,251,187,78,22)||!inside(x,y,145,99,290,125))info=false;return true;}
        if(clickEasterEgg(x,y))return true;
        if(inside(x,y,CLOSE_X,8,28,28)){onClose();return true;}
        if(inside(x,y,GEAR_X,8,28,28)){setSettings(!settings);return true;}
        if(inside(x,y,INFO_X,8,28,28)){info=true;return true;}
        if(x>=8&&x<LEFT-12){
            int target=sidebar.hit(y,SIDE_TOP);
            if(target>=0){setSettings(false);switchTab(target);return true;}
        }
        if(settings){
            int[] rows={70,91,155,266,112};
            for(int i=0;i<rows.length;i++)if(inside(x,y,SET_X-7,rows[i]-4,SET_SW+14,19)){
                dragScale=scale();dragging=i==4?6:i;setSlider(dragging,x);return true;
            }
            if(inside(x,y,SET_X+SET_SW+16,130,40,17)){UiSettings.glow=!UiSettings.glow;return true;}
            for(int i=0;i<UiSettings.COLORS.length;i++)if(inside(x,y,SET_X+(i%6)*24,198+(i/6)*19,19,18)){UiSettings.theme=i;return true;}
            if(inside(x,y,SET_X,236,217,19)){UiSettings.fontStyle=(UiSettings.fontStyle+1)%UiSettings.FONTS.length;return true;}
            if(inside(x,y,LEFT+12,292,237,20)){UiSettings.reset();status("Сброшено");return true;}
            if(inside(x,y,LEFT+255,292,245,20)){status(UiSettings.save()?"Сохранено":"Ошибка записи");return true;}
            if(inside(x,y,LEFT+12,316,237,20)){info=true;return true;}
            if(inside(x,y,LEFT+255,316,245,20)){UiSettings.classic=true;setSettings(false);minecraft.setScreen(new LegacyMenuScreen(changed));return true;}
            return false;
        }
        if(wheelTab())return clickWallpaper(x,y);
        int[] groups=Catalog.TAB_SLOTS[tab];
        int w=Math.min(107,(RIGHT-LEFT-26-(groups.length-1)*4)/groups.length);
        for(int j=0;tab!=0&&j<groups.length;j++)if(inside(x,y,LEFT+12+j*(w+4),36,w,18)){
            int slot=groups[j];catalogScroll.jump(tab,slot);focus(slot,Skins.chosen(slot));return true;
        }
        if(canColor()){
            int cw=(PW-8)/3;
            for(int j=0;j<3;j++)if(inside(x,y,PX+j*(cw+4),199,cw,18)){colorPart=j;hueOverride=-1;return true;}
            if(inside(x,y,PX,COLOR_Y,PW,COLOR_H)||inside(x,y,PX,HUE_Y-3,PW,13)){
                dragScale=scale();dragging=y<COLOR_Y+COLOR_H?4:5;editColor(dragging,x,y);return true;
            }
            if(inside(x,y,PX,302,PW,18)){Skins.resetColors(focusSlot,focusIndex);hueOverride=-1;changed=true;return true;}
        }
        CatalogScroll.Hit hit=catalogScroll.hit(tab,x,y,CONTENT_TOP,LEFT+12,RIGHT-87,73);
        if(hit!=null){Skins.choose(hit.slot(),hit.index());focus(hit.slot(),hit.index());changed=true;return true;}
        if(inside(x,y,PX,H-34,PW,24)){onClose();return true;}
        return false;
    }
    @Override public boolean mouseScrolled(double mx,double my,double horizontal,double vertical){
        if(!motion.ready()||info)return true;
        int x=localX(mx),y=localY(my);
        if(inside(x,y,8,SIDE_TOP,LEFT-12,SIDE_HEIGHT)){
            sidebar.scroll(vertical);return true;
        }
        if(!settings&&wheelTab()&&inside(x,y,LEFT,HEADER,W-LEFT,H-HEADER)){
            if(!Double.isFinite(vertical)||vertical==0)return true;
            int dir=vertical>0?-1:1;
            if(x>=RIGHT)wheel.scrollGrid(dir);
            else chooseWall(wheel.selected()+dir,true);
            return true;
        }
        if(!settings&&inside(x,y,LEFT,HEADER,RIGHT-LEFT,H-HEADER)){
            catalogScroll.wheel(tab,vertical);
            return true;
        }
        return false;
    }
    @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy) {
        if(dragging>=0&&event.button()==0){if(dragging==4||dragging==5)editColor(dragging,localX(event.x()),localY(event.y()));else setSlider(dragging,localX(event.x()));return true;}
        return false;
    }
    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if(dragging>=0){dragging=-1;return true;}return false;
    }
    @Override public void onClose(){
        if(info){info=false;return;}
        if(settings){setSettings(false);return;}
        UiSettings.save();UiSounds.closeMenu(minecraft);super.onClose();if(changed||Skins.needsRefresh())Skins.apply(minecraft);
    }
    @Override public boolean isPauseScreen(){return false;}
}
