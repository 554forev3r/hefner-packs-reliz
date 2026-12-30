package texmenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import java.util.Random;

public class MenuScreen extends Screen {
    private static final int W = 580, H = 324;
    private static final int LEFT = 106, RIGHT = 474, HEADER = 45;
    private static final int WHITE = 0xFFF5F0FF, MUTED = 0xFFBEB2D4;
    private static final String[] TABS = Catalog.TABS;
    private static final int[][] TAB_SLOTS = Catalog.TAB_SLOTS;
    private static final String[] TAB_ART = {"sword","mace","totem","apple","armor","cloud"};
    private static final float[] SNOW_X = new float[80], SNOW_Y = new float[80], SNOW_SPEED = new float[80];
    static {
        Random random = new Random(554);
        for (int i = 0; i < SNOW_X.length; i++) {
            SNOW_X[i] = random.nextFloat(); SNOW_Y[i] = random.nextFloat(); SNOW_SPEED[i] = 5 + random.nextFloat() * 15;
        }
    }

    private static int tab = 0;
    private int sidebarPage = tab / Catalog.TABS_PER_PAGE;
    private int section = 0, variantPage = 0;
    private static final int PAGE_SIZE = 20;
    private boolean changed, settings, info;
    private final WelcomeSession.Greeting greeting;
    private boolean signShown, treeLights, snowBoost;
    private long signChanged, snowballStarted, giftUntil, unlockUntil;
    private float signFrom;
    private int logoClicks, giftTotem, giftCaption;
    private final Random random = new Random();
    private static final String[] GIFT_CAPTIONS = {"Тотем снова спас!", "Когда осталось полсердца", "План Б: тотем", "Ещё один шанс"};
    private int dragging = -1;
    private float dragScale;
    private String status = "";
    private long statusUntil;
    private int mouseX, mouseY;

    public MenuScreen() { this(false); }
    public MenuScreen(boolean changed) { this(changed, null); }
    public MenuScreen(boolean changed, WelcomeSession.Greeting greeting) {
        super(Component.literal("Hefner packs"));
        this.changed = changed;
        this.greeting = greeting;
    }

    private float scale() {
        if (dragging >= 0) return dragScale;
        float fit = Math.min((width - 12f) / W, (height - 12f) / H);
        return Math.max(0.05f, Math.min(fit, fit * .92f * UiSettings.size / 100f));
    }
    private float left() { return (width - W * scale()) / 2f; }
    private float top() { return (height - H * scale()) / 2f; }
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

    private void label(GuiGraphics g, String text, int x, int y, int color) { g.drawString(font,text,x,y,color); }
    private void center(GuiGraphics g, String text, int x, int y, int color) { g.drawCenteredString(font,text,x,y,color); }
    private void title(GuiGraphics g, String text, int x, int y, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x,y);
        g.pose().scale(scale,scale);
        g.drawString(font,text,0,0,color);
        g.pose().popMatrix();
    }
    private void art(GuiGraphics g, String name, int x, int y, int w, int h, int sourceW, int sourceH) {
        Identifier id=Identifier.fromNamespaceAndPath("texturemenu","textures/gui/hefner/"+name+".png");
        g.blit(RenderPipelines.GUI_TEXTURED,id,x,y,0,0,w,h,sourceW,sourceH,sourceW,sourceH);
    }
    private void skin(GuiGraphics g,int slot,int index,int x,int y,int size) {
        Identifier id=Identifier.fromNamespaceAndPath("texturemenu","textures/gui/skins/"+slot+"_"+index+".png");
        g.blit(RenderPipelines.GUI_TEXTURED,id,x,y,0,0,size,size,32,32,32,32);
    }

    @Override public void render(GuiGraphics g,int mx,int my,float delta) {
        mouseX=localX(mx); mouseY=localY(my);
        // Minecraft 1.21.11 already requests the screen blur before render().
        g.fill(0,0,width,height,0x44070411);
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
        g.fill(LEFT,HEADER, W-1,HEADER+1,alpha(accent(),75));
        if (!settings) g.fill(RIGHT,HEADER,RIGHT+1,H-18,alpha(accent(),75));
        art(g,"snowbank",2,H-19,W-4,18,1160,38);
        drawHeader(g);
        drawSidebar(g);
        if (settings) drawSettings(g); else drawCatalog(g);
        drawRight(g);
        art(g,"tree",5,H-115,96,110,192,220);
        art(g,"snowman",W-36,H-41,31,37,62,74);
        drawEasterEggs(g);
        border(g,0,0,W,H,radius,alpha(accent(),220));
        if (info) drawInfo(g);
        g.pose().popMatrix();
    }

    private void drawSnow(GuiGraphics g) {
        double time=System.nanoTime()/1_000_000_000.0;
        for (int i=0;i<(int)(SNOW_X.length*(snowBoost?1.6f:1f)*(snowBoost?Math.max(45,UiSettings.snow):UiSettings.snow)/100f);i++) {
            int n=i%SNOW_X.length;
            int x=8+(int)((SNOW_X[n]*(W-16)+Math.sin(time*.6+i)*5+W+37*(i/SNOW_X.length))%(W-16));
            int y=6+(int)((SNOW_Y[n]*(H-16)+time*SNOW_SPEED[n]+53*(i/SNOW_X.length))%(H-16));
            int r=i%5==0?5:i%3==0?3:1;
            int color=alpha(mix(accent(),0xFFDCD9FF,.65f),i%5==0?145:70);
            g.fill(x-r,y,x+r+1,y+1,color); g.fill(x,y-r,x+1,y+r+1,color);
            if(r>=4) { 
                for(int j=-3;j<=3;j++){g.fill(x+j,y+j,x+j+1,y+j+1,color);g.fill(x+j,y-j,x+j+1,y-j+1,color);}
                for(int sign:new int[]{-1,1}){g.fill(x+sign*3-1,y-1,x+sign*3+2,y+2,color);g.fill(x-1,y+sign*3-1,x+2,y+sign*3+2,color);}
            }
        }
    }

    private void drawHeader(GuiGraphics g) {
        title(g,"Hefner packs",LEFT+12,9,1.7f,accent());
        String name=minecraft!=null?minecraft.getUser().getName():"";
        label(g,settings?"Настройки":"Welcome "+name+" - "+Catalog.role(name),LEFT+12,29,MUTED);
        outline(g,393,8,28,28,14,snowBoost?accent():shade(.32f),hover(393,8,28,28)?shade(.38f):0xFF161027);
        art(g,"cloud",395,10,24,23,52,48);
        iconButton(g,434,8,"gear",settings);
        iconButton(g,473,8,"info",info);
        iconButton(g,544,8,"close",false);
    }
    private void iconButton(GuiGraphics g,int x,int y,String icon,boolean selected) {
        outline(g,x,y,28,28,14,selected?accent():shade(.32f),selected||hover(x,y,28,28)?shade(.38f):0xFF161027);
        art(g,icon,x+4,y+4,20,20,40,40);
    }
    private void drawSidebar(GuiGraphics g) {
        int start=sidebarPage*Catalog.TABS_PER_PAGE;
        for(int i=0;i<Catalog.TABS_PER_PAGE && start+i<TABS.length;i++){
            int t=start+i,y=8+i*30;
            boolean active=!settings&&t==tab;
            if(active || hover(8,y,90,28)) outline(g,8,y,90,28,8,active?accent():shade(.32f),active?shade(.66f):shade(.2f));
            if(t<TAB_ART.length) art(g,TAB_ART[t],13,y+2,26,24,52,48);
            else if(Skins.count(TAB_SLOTS[t][0])>0) skin(g,TAB_SLOTS[t][0],0,14,y+2,24);
            label(g,fit(TABS[t],54),44,y+10,WHITE);
        }
        button(g,8,190,23,17,"<",false);
        center(g,(sidebarPage+1)+"/"+Catalog.tabPages(),53,195,MUTED);
        button(g,75,190,23,17,">",false);
    }

    private String fit(String value,int maxWidth){
        if(font.width(value)<=maxWidth)return value;
        String result=value;
        while(!result.isEmpty() && font.width(result+"…")>maxWidth)result=result.substring(0,result.length()-1);
        return result+"…";
    }
    private void switchTab(int t){
        tab=t;sidebarPage=t/Catalog.TABS_PER_PAGE;section=0;variantPage=0;
    }
    private int currentSlot(){return TAB_SLOTS[tab][section];}
    private int chipWidth(){return (RIGHT-LEFT-28)/TAB_SLOTS[tab].length;}
    private int tileX(int i) { return LEFT+12+(i%5)*69; }
    private int tileY(int i) { return HEADER+29+(i/5)*50; }
    private void drawCatalog(GuiGraphics g) {
        int[] slots=TAB_SLOTS[tab];
        if(slots.length==1) label(g,Catalog.SLOT_LABELS[slots[0]],LEFT+12,HEADER+11,MUTED);
        else for(int i=0;i<slots.length;i++){
            int cw=chipWidth();
            button(g,LEFT+12+i*cw,HEADER+6,cw-3,19,fit(Catalog.SLOT_LABELS[slots[i]],cw-7),i==section);
        }
        int slot=currentSlot();
        int count=Skins.count(slot);
        variantPage=Math.min(variantPage,Catalog.variantPages(slot,PAGE_SIZE)-1);
        int start=variantPage*PAGE_SIZE;
        for(int i=start;i<Math.min(count,start+PAGE_SIZE);i++){
            int cell=i-start,x=tileX(cell),y=tileY(cell);
            boolean selected=Skins.chosen(slot)==i;
            outline(g,x,y,65,49,Math.min(UiSettings.radius,9),selected?accent():shade(.28f),selected?shade(.63f):hover(x,y,65,49)?shade(.22f):0xEB100D1D);
            skin(g,slot,i,x+14,y+1,36);
            String name=Skins.name(slot,i);
            if(name.equals("Akame")) name="Акаме"; else if(name.equals("Haimiya")) name="Намия";
            center(g,fit(name,61),x+32,y+38,WHITE);
        }
        if(count==0)label(g,"Вариантов пока нет",LEFT+12,HEADER+42,MUTED);
        int pages=Catalog.variantPages(slot,PAGE_SIZE);
        if(pages>1){
            button(g,LEFT+12,H-36,22,22,"<",false);
            center(g,(variantPage+1)+"/"+pages,LEFT+54,H-29,MUTED);
            button(g,LEFT+75,H-36,22,22,">",false);
        }else label(g,"Вариантов: "+count,LEFT+12,H-29,MUTED);
        button(g,RIGHT-139,H-36,64,22,"Обычная",false);
        button(g,RIGHT-69,H-36,63,22,"Готово",true);
    }
    private void drawRight(GuiGraphics g) {
        int x=RIGHT+7;
        art(g,"emblem",x+17,settings?66:78,63,63,126,126);
        if(!settings && greeting!=null && greeting.visible()){
            drawGreeting(g,x+46);
        } else if(!settings){
            center(g,"Hefner packs",x+46,151,accent());
            g.fill(x+8,165,W-10,166,alpha(accent(),130));
            center(g,"Лучшие паки",x+46,177,WHITE);
            center(g,"для твоего",x+46,189,WHITE);
            center(g,"комфорта!",x+46,201,WHITE);
            g.fill(x+8,216,W-10,217,alpha(accent(),130));
            center(g,"Made with love",x+46,231,accent());
            center(g,"by sosonut554",x+46,243,accent());
            center(g,"♥",x+46,255,accent());
        }
    }
    private void scaledCenter(GuiGraphics g,String text,int x,int y,int maxWidth,int color) {
        float factor=Math.min(1f,maxWidth/(float)Math.max(1,font.width(text)));
        g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(factor,factor);
        g.drawCenteredString(font,text,0,0,color);g.pose().popMatrix();
    }
    private void drawGreeting(GuiGraphics g,int x){
        int a=Math.round(greeting.fade()*255);
        if(a<5)return;
        scaledCenter(g,"Welcome,",x,148,88,alpha(accent(),a));
        scaledCenter(g,greeting.name(),x,164,90,alpha(WHITE,a));
        g.fill(x-39,178,x+39,179,alpha(accent(),a/2));
        center(g,greeting.time(),x,187,alpha(WHITE,a));
        WeatherService.Weather weather=greeting.forecast();
        scaledCenter(g,greeting.cityName(),x,209,88,alpha(MUTED,a));
        scaledCenter(g,weather.temperature(),x,222,88,alpha(WHITE,a));
        scaledCenter(g,weather.conditions(),x,235,88,alpha(MUTED,a));
        if(greeting.city()!=0)scaledCenter(g,"Open-Meteo",x,248,88,alpha(MUTED,a));
    }
    private float signProgress(){
        float t=Math.max(0,Math.min(1,(System.nanoTime()-signChanged)/250_000_000f));
        return signFrom+((signShown?1f:0f)-signFrom)*t*t*(3-2*t);
    }
    private void drawEasterEggs(GuiGraphics g){
        // Stone, carved inscription and snow cap, all inside the existing winter window.
        int x=496,y=H-44;
        g.fill(x-2,y+35,x+40,y+38,0xFF332B50);
        g.fill(x+2,y+5,x+36,y+35,0xFF55566B);
        g.fill(x+5,y+2,x+33,y+35,0xFF9495AB);
        g.fill(x+7,y+5,x+31,y+34,0xFFB9BACA);
        g.fill(x+3,y+2,x+35,y+5,0xFFF5F1FF);
        g.fill(x+8,y,x+30,y+3,0xFFD9D9FA);
        g.fill(x-1,y+34,x+39,y+37,0xFFE6E3FB);
        scaledCenter(g,"Fun Time",x+19,y+8,31,0xFF292A3D);
        scaledCenter(g,"2023",x+19,y+17,30,0xFF292A3D);
        scaledCenter(g,"RIP",x+19,y+25,30,0xFF292A3D);
        float sign=signProgress();
        if(sign>.01f){
            int sy=H-41-Math.round(22*sign);
            int a=Math.round(255*sign);
            g.fill(W-23,sy+14,W-20,sy+29,alpha(0xFF6D432D,a));
            outline(g,W-81,sy,74,18,3,alpha(0xFFD6AF75,a),alpha(0xFF563D34,a));
            scaledCenter(g,"sosonut554",W-44,sy+5,66,alpha(WHITE,a));
        }else if(hover(x-2,y,42,38)){
            outline(g,W-100,H-65,91,18,5,shade(.42f),0xFF20162E);
            center(g,"Помним 2023",W-54,H-60,WHITE);
        }
        if(treeLights){
            int[][] lights={{50,230},{39,244},{61,247},{27,262},{70,270},{43,283},{16,294},{80,287}};
            int[] colors={0xFFFFDD55,0xFFFF5989,0xFF8CFFBD,0xFFC993FF};
            for(int i=0;i<lights.length;i++){
                int lx=lights[i][0],ly=lights[i][1],c=colors[i%colors.length];
                round(g,lx-4,ly-4,9,9,4,alpha(c,80));round(g,lx-2,ly-2,5,5,2,c);
            }
        }
        float ball=(System.nanoTime()-snowballStarted)/650_000_000f;
        if(snowballStarted!=0&&ball>=0&&ball<1){
            int tx=Math.max(9,Math.min(W-9,mouseX)),ty=Math.max(9,Math.min(H-9,mouseY));
            int bx=Math.round(82+(tx-82)*ball),by=Math.max(5,Math.round(290+(ty-290)*ball-(float)Math.sin(ball*Math.PI)*40));
            round(g,bx-4,by-4,9,9,4,0xFFFAF8FF);g.fill(bx-2,by+2,bx+3,by+4,0xFFCBC1E8);
        }
        long now=System.currentTimeMillis();
        if(now<giftUntil){
            outline(g,111,H-87,180,47,7,accent(),0xFF211833);
            skin(g,3,giftTotem,116,H-83,36);
            label(g,fit(GIFT_CAPTIONS[giftCaption],132),155,H-76,WHITE);
            label(g,fit(Skins.name(3,giftTotem),128),155,H-63,MUTED);
        }
        if(now<unlockUntil){
            outline(g,190,48,222,24,7,accent(),0xFF20122F);
            center(g,"Открыт секретный тотем!",301,56,WHITE);
        }
    }
    private boolean clickEasterEgg(int x,int y){
        if(inside(x,y,W-36,H-41,31,37)){
            signFrom=signProgress();signShown=!signShown;signChanged=System.nanoTime();return true;
        }
        if(inside(x,y,69,H-43,30,38)){
            snowballStarted=System.nanoTime();return true;
        }
        if(inside(x,y,15,H-28,53,24)){
            giftTotem=random.nextInt(4);giftCaption=random.nextInt(GIFT_CAPTIONS.length);
            giftUntil=System.currentTimeMillis()+2600;return true;
        }
        if(inside(x,y,5,H-115,96,87)){
            treeLights=!treeLights;return true;
        }
        if(inside(x,y,393,8,28,28)){snowBoost=!snowBoost;return true;}
        if(inside(x,y,LEFT+12,9,180,18)||inside(x,y,RIGHT+24,settings?66:78,63,63)){
            if(!UiSettings.secretTotem&&++logoClicks>=5){
                UiSettings.secretTotem=true;UiSettings.save();unlockUntil=System.currentTimeMillis()+3000;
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
    private void drawSettings(GuiGraphics g) {
        group(g,50,116,"●  Основные настройки");
        slider(g,77,"Прозрачность интерфейса",UiSettings.opacity,50,100,"%");
        slider(g,99,"Размер меню",UiSettings.size,75,120,"%");
        label(g,"Свечение",LEFT+16,123,WHITE);
        round(g,SX+SW+11,117,40,17,8,UiSettings.glow?shade(.7f):shade(.22f));
        round(g,SX+SW+(UiSettings.glow?34:14),119,13,13,6,WHITE);
        slider(g,143,"Интенсивность снегопада",UiSettings.snow,0,100,"%");
        group(g,170,61,"●  Внешний вид");
        label(g,"Цветовая тема",LEFT+16,191,WHITE);
        for(int i=0;i<UiSettings.COLORS.length;i++){
            int x=SX+i*18;
            outline(g,x,187,15,15,4,UiSettings.theme==i?WHITE:shade(.45f),UiSettings.COLORS[i]);
        }
        center(g,UiSettings.THEMES[UiSettings.theme],SX+116,190,WHITE);
        slider(g,213,"Скругление рамок",UiSettings.radius,0,20,"px");
        group(g,235,77,"");
        label(g,"Погода (Open-Meteo)",LEFT+16,241,WHITE);
        button(g,LEFT+184,238,169,15,fit(WeatherService.CITIES[UiSettings.weatherCity].name()+"  >",160),false);
        button(g,LEFT+12,257,167,20,"Сброс настроек",false);
        button(g,LEFT+184,257,169,20,"Сохранить настройки",true);
        button(g,LEFT+12,281,167,20,"Информация о версии",false);
        button(g,LEFT+184,281,169,20,"Вернуть стандартный вид",false);
        if(System.currentTimeMillis()<statusUntil) center(g,status,RIGHT+50,164,accent());
    }
    private void drawInfo(GuiGraphics g) {
        round(g,0,0,W,H,UiSettings.radius,0xB5080610);
        outline(g,145,99,290,125,12,accent(),0xFF181127);
        title(g,"Hefner packs",164,116,1.6f,accent());
        label(g,"Версия 1.3.0 • Minecraft 1.21.11",164,143,WHITE);
        label(g,"Fabric • Открыть меню: Right Shift",164,159,MUTED);
        button(g,251,187,78,22,"Закрыть",true);
    }
    private void status(String value) { status=value;statusUntil=System.currentTimeMillis()+2500; }
    private void setSlider(int index,int x) {
        float p=Math.max(0,Math.min(1,(x-SX)/(float)SW));
        switch(index) {
            case 0 -> UiSettings.opacity=50+Math.round(p*50);
            case 1 -> UiSettings.size=75+Math.round(p*45);
            case 2 -> UiSettings.snow=Math.round(p*100);
            case 3 -> UiSettings.radius=Math.round(p*20);
        }
    }

    @Override public boolean mouseClicked(MouseButtonEvent event,boolean doubleClick) {
        if(event.button()!=0)return false;
        int x=localX(event.x()),y=localY(event.y());
        if(info){if(inside(x,y,251,187,78,22)||!inside(x,y,145,99,290,125))info=false;return true;}
        if(clickEasterEgg(x,y))return true;
        if(inside(x,y,544,8,28,28)){onClose();return true;}
        if(inside(x,y,434,8,28,28)){settings=!settings;if(!settings)UiSettings.save();return true;}
        if(inside(x,y,473,8,28,28)){info=true;return true;}
        if(inside(x,y,8,190,23,17)){sidebarPage=(sidebarPage+Catalog.tabPages()-1)%Catalog.tabPages();return true;}
        if(inside(x,y,75,190,23,17)){sidebarPage=(sidebarPage+1)%Catalog.tabPages();return true;}
        for(int i=0;i<Catalog.TABS_PER_PAGE;i++){
            int target=sidebarPage*Catalog.TABS_PER_PAGE+i;
            if(target<TABS.length && inside(x,y,8,8+i*30,90,28)){
                if(settings)UiSettings.save();settings=false;switchTab(target);return true;
            }
        }
        if(settings){
            if(inside(x,y,LEFT+184,238,169,15)){
                UiSettings.weatherCity=(UiSettings.weatherCity+1)%WeatherService.CITIES.length;UiSettings.save();return true;
            }
            int[] rows={77,99,143,213};
            for(int i=0;i<rows.length;i++)if(inside(x,y,SX-7,rows[i]-4,SW+14,22)){
                dragScale=scale();dragging=i;setSlider(i,x);return true;
            }
            if(inside(x,y,SX+SW+11,117,40,17)){UiSettings.glow=!UiSettings.glow;return true;}
            for(int i=0;i<UiSettings.COLORS.length;i++)if(inside(x,y,SX+i*18,187,15,15)){UiSettings.theme=i;return true;}
            if(inside(x,y,LEFT+12,257,167,20)){UiSettings.reset();status("Сброшено");return true;}
            if(inside(x,y,LEFT+184,257,169,20)){status(UiSettings.save()?"Сохранено":"Ошибка записи");return true;}
            if(inside(x,y,LEFT+12,281,167,20)){info=true;return true;}
            if(inside(x,y,LEFT+184,281,169,20)){UiSettings.classic=true;UiSettings.save();minecraft.setScreen(new LegacyMenuScreen(changed,greeting));return true;}
            return false;
        }
        int[] slots=TAB_SLOTS[tab];
        if(slots.length>1)for(int i=0;i<slots.length;i++)if(inside(x,y,LEFT+12+i*chipWidth(),HEADER+6,chipWidth()-3,19)){
            section=i;variantPage=0;return true;
        }
        int slot=currentSlot(),pages=Catalog.variantPages(slot,PAGE_SIZE);
        if(pages>1){
            if(inside(x,y,LEFT+12,H-36,22,22)){variantPage=Math.max(0,variantPage-1);return true;}
            if(inside(x,y,LEFT+75,H-36,22,22)){variantPage=Math.min(pages-1,variantPage+1);return true;}
        }
        int start=variantPage*PAGE_SIZE;
        for(int i=start;i<Math.min(Skins.count(slot),start+PAGE_SIZE);i++){
            int cell=i-start;
            if(inside(x,y,tileX(cell),tileY(cell),65,49)){Skins.choose(slot,i);changed=true;return true;}
        }
        if(inside(x,y,RIGHT-139,H-36,64,22)){Skins.choose(slot,-1);changed=true;return true;}
        if(inside(x,y,RIGHT-69,H-36,63,22)){onClose();return true;}
        return false;
    }
    @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy) {
        if(dragging>=0&&event.button()==0){setSlider(dragging,localX(event.x()));return true;}
        return false;
    }
    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if(dragging>=0){dragging=-1;return true;}return false;
    }
    @Override public void onClose(){
        if(info){info=false;return;}
        if(settings){settings=false;dragging=-1;UiSettings.save();return;}
        UiSettings.save();super.onClose();if(changed||Skins.needsRefresh())Skins.apply(minecraft);
    }
    @Override public boolean isPauseScreen(){return false;}
}
