import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Original pixel art and texture atlases for Hefner's three themed collections. */
public class GenerateOriginalSkins {
    static final Path ROOT=Path.of("src/main/resources"), VAR=ROOT.resolve("variants"), CARDS=ROOT.resolve("assets/texturemenu/textures/gui/skins");
    static final String MC="assets/minecraft/textures/";
    static final String[] NAMES={"Frost","Nebula","Ember"};
    // outline, dark metal, metal, bright metal, gemstone, glow, handle
    static final int[][] COLORS={
        {0x14263C,0x285578,0x68B6D9,0xD8FAFF,0x47D9FF,0xF6FEFF,0x35576C},
        {0x1C1232,0x43306F,0x815ACB,0xDCC4FF,0xB967FD,0xF0CEFF,0x4D315D},
        {0x371821,0x853B2A,0xD47D37,0xFFE1A1,0xFF6635,0xFFF1CB,0x763A33}
    };
    static final int[] SLOTS={0,1,8,2,3,4,5,6,24,7,11,12,15,18,19,22,25,27};
    static int theme; static int[] c;
    static int[] next=new int[30];
    static java.util.List<String> additions=new ArrayList<>();
    static BufferedImage image(int w,int h){return new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);}
    static Graphics2D g(BufferedImage b){Graphics2D g=b.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_OFF);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);return g;}
    static Color color(int rgb){return new Color(rgb);}
    static void rect(Graphics2D g,int rgb,int x,int y,int w,int h){g.setColor(color(rgb));g.fillRect(x,y,w,h);}
    static void poly(Graphics2D g,int rgb,int... pts){Polygon p=new Polygon();for(int i=0;i<pts.length;i+=2)p.addPoint(pts[i],pts[i+1]);g.setColor(color(rgb));g.fillPolygon(p);}
    static void line(Graphics2D g,int rgb,int width,int x1,int y1,int x2,int y2){g.setColor(color(rgb));g.setStroke(new BasicStroke(width,BasicStroke.CAP_SQUARE,BasicStroke.JOIN_MITER));g.drawLine(x1,y1,x2,y2);}
    static void diamond(Graphics2D g,int x,int y,int r,int rgb){poly(g,rgb,x,y-r,x+r,y,x,y+r,x-r,y);}
    static void dot(Graphics2D g,int x,int y,int rgb){rect(g,rgb,x,y,1,1);}
    static int blend(int a,int b,double t){t=Math.max(0,Math.min(1,t));int r=(int)(((a>>16)&255)*(1-t)+((b>>16)&255)*t),gr=(int)(((a>>8)&255)*(1-t)+((b>>8)&255)*t),bl=(int)((a&255)*(1-t)+(b&255)*t);return r<<16|gr<<8|bl;}
    static BufferedImage squarePreview(BufferedImage src){
        BufferedImage b=image(32,32);Graphics2D g=g(b);
        double k=Math.min(32.0/src.getWidth(),32.0/src.getHeight());
        int w=Math.max(1,(int)Math.round(src.getWidth()*k)),h=Math.max(1,(int)Math.round(src.getHeight()*k));
        g.drawImage(src,(32-w)/2,(32-h)/2,w,h,null);g.dispose();return b;
    }
    static BufferedImage sword(int material){
        BufferedImage b=image(32,32);Graphics2D g=g(b);int edge=c[0],low=blend(c[1],0x171A23,material*.08),metal=c[2],hi=c[3];
        // Three silhouettes: straight ice saber, hooked celestial blade, broad ember blade.
        if(theme==0){
            poly(g,edge,10,18,24,3,30,1,28,9,14,23);
            poly(g,metal,11,18,25,4,28,3,26,9,14,21);
            poly(g,hi,12,17,25,4,27,3,25,7,14,19);
            line(g,low,1,15,20,26,9);
        }else if(theme==1){
            poly(g,edge,9,19,20,5,25,2,30,2,28,8,23,9,25,11,14,23);
            poly(g,metal,11,19,21,6,25,3,28,3,26,7,21,9,23,11,14,21);
            poly(g,hi,12,18,22,6,26,4,24,7,19,11,21,12,14,20);
            line(g,c[4],1,16,18,21,12);
        }else{
            poly(g,edge,9,17,20,4,30,1,29,11,16,23,12,23);
            poly(g,metal,11,17,21,5,28,3,27,10,16,21,13,21);
            poly(g,hi,13,16,22,5,27,3,25,8,15,18);
            line(g,c[4],2,16,19,24,11);dot(g,c[5],22,13);
        }
        line(g,edge,6,5,27,13,19);line(g,blend(c[6],0x292530,material*.15),3,5,27,12,20);line(g,c[3],1,5,26,11,20);
        line(g,c[0],4,7,16,16,25);line(g,c[2],2,7,16,16,25);
        diamond(g,12,21,3,c[0]);diamond(g,12,21,2,c[4]);dot(g,12,20,c[5]);
        diamond(g,4,28,3,c[0]);diamond(g,4,28,2,c[2]);dot(g,4,27,c[3]);
        g.dispose();return b;
    }
    static BufferedImage mace(){
        BufferedImage b=image(32,32);Graphics2D g=g(b);
        line(g,c[0],6,5,28,19,14);line(g,c[6],3,5,28,19,14);line(g,c[3],1,5,27,19,13);
        diamond(g,4,28,3,c[0]);diamond(g,4,28,1,c[4]);
        if(theme==0){poly(g,c[0],12,6,20,1,30,8,30,16,22,23,13,17,10,11);poly(g,c[2],14,6,20,3,28,9,28,15,22,21,15,16,12,11);poly(g,c[3],15,7,20,3,24,6,20,13,12,11);}
        if(theme==1){diamond(g,21,11,10,c[0]);diamond(g,21,11,8,c[2]);diamond(g,21,11,6,c[1]);for(int[] p:new int[][]{{21,2},{30,11},{21,20},{12,11}})diamond(g,p[0],p[1],3,c[4]);}
        if(theme==2){poly(g,c[0],10,8,15,6,17,1,23,4,28,3,28,9,31,13,26,19,21,22,16,18,11,17);poly(g,c[2],13,9,19,4,23,6,26,5,26,11,28,13,24,17,21,19,17,16,13,16);line(g,c[3],2,15,9,25,9);line(g,c[4],2,17,17,25,10);}
        diamond(g,21,11,5,c[0]);diamond(g,21,11,4,c[4]);diamond(g,20,10,2,c[5]);g.dispose();return b;
    }
    static BufferedImage totem(){
        BufferedImage b=image(32,32);Graphics2D g=g(b);
        if(theme==0){ // tiny ice owl
            poly(g,c[0],7,3,12,6,20,6,25,3,27,12,25,18,28,24,22,29,10,29,4,24,7,18,5,12);
            poly(g,c[2],8,6,13,8,19,8,24,6,25,13,23,18,26,23,21,27,11,27,6,23,9,18,7,13);
            poly(g,c[3],10,9,15,10,16,13,17,10,22,9,23,15,19,20,22,25,16,27,10,25,13,20,9,15);
            rect(g,c[0],11,12,3,4);rect(g,c[0],18,12,3,4);dot(g,12,12,c[5]);dot(g,19,12,c[5]);diamond(g,16,16,2,0xEBA750);
            rect(g,c[1],10,27,4,2);rect(g,c[1],18,27,4,2);
        }else if(theme==1){ // rune golem
            poly(g,c[0],9,4,23,4,26,11,23,16,29,18,29,24,22,24,21,29,11,29,10,24,3,24,3,18,9,16,6,11);
            poly(g,c[2],10,5,22,5,24,11,21,16,27,19,27,22,20,22,19,27,13,27,12,22,5,22,5,19,11,16,8,11);
            rect(g,c[1],11,9,10,5);rect(g,c[5],12,10,3,2);rect(g,c[5],17,10,3,2);
            diamond(g,16,21,5,c[0]);diamond(g,16,21,3,c[4]);diamond(g,16,20,1,c[5]);line(g,c[3],1,11,6,20,6);
        }else{ // ember fox
            poly(g,c[0],6,2,13,7,19,7,26,2,27,14,23,19,25,24,22,29,10,29,7,24,10,19,5,14);
            poly(g,c[2],8,5,13,9,19,9,24,5,25,13,21,19,23,24,21,27,11,27,9,24,12,19,7,13);
            poly(g,c[3],7,12,14,14,16,19,18,14,25,12,21,18,16,21,11,18);
            rect(g,c[0],11,12,3,2);rect(g,c[0],18,12,3,2);diamond(g,16,17,2,c[0]);poly(g,c[4],12,23,16,20,20,23,16,27);
        }
        g.dispose();return b;
    }
    static BufferedImage apple(boolean enchanted){
        BufferedImage b=image(32,32);Graphics2D g=g(b);
        poly(g,c[0],15,7,9,5,5,8,3,15,5,24,11,29,16,27,21,29,27,24,29,15,27,8,22,5,17,7);
        poly(g,c[2],15,9,9,7,6,10,5,15,7,23,12,27,16,25,21,27,25,23,27,15,25,10,22,7,17,9);
        poly(g,c[1],5,16,9,23,15,25,21,24,26,19,25,23,21,27,16,25,12,27,7,23);
        poly(g,c[3],7,11,10,9,13,10,11,14,8,16,6,15);
        line(g,c[0],3,15,8,17,2);line(g,c[6],1,15,8,17,2);poly(g,c[4],17,5,21,1,26,2,23,6);
        diamond(g,20,16,theme==1?5:4,c[0]);diamond(g,20,16,3,enchanted?0xF5C4FF:c[4]);dot(g,20,14,c[5]);
        if(enchanted){diamond(g,5,6,2,0xEED6FF);diamond(g,28,23,2,0xEED6FF);}
        g.dispose();return b;
    }
    static BufferedImage armorItem(String item){
        BufferedImage b=image(32,32);Graphics2D g=g(b);int o=c[0],m=c[2],h=c[3],d=c[1];
        switch(item){
            case "helmet" -> {poly(g,o,5,7,10,3,22,3,27,7,27,25,21,25,21,17,11,17,11,25,5,25);poly(g,m,7,8,11,5,21,5,25,8,25,23,23,23,23,15,9,15,9,23,7,23);line(g,h,2,11,6,21,6);diamond(g,16,10,3,c[4]);}
            case "chestplate" -> {poly(g,o,3,6,10,3,13,8,19,8,22,3,29,6,29,15,24,17,24,29,8,29,8,17,3,15);poly(g,m,5,7,10,5,12,10,20,10,22,5,27,7,27,14,22,15,22,27,10,27,10,15,5,14);poly(g,h,5,7,10,5,12,10,8,13,5,11);poly(g,d,22,10,27,8,27,14,22,15,22,27,19,27,19,16);diamond(g,16,17,5,o);diamond(g,16,17,3,c[4]);dot(g,16,15,c[5]);}
            case "leggings" -> {poly(g,o,6,4,26,4,26,29,17,29,17,17,15,17,15,29,6,29);rect(g,m,8,6,16,9);rect(g,m,8,15,5,12);rect(g,m,19,15,5,12);rect(g,d,8,13,16,3);rect(g,h,8,7,16,2);diamond(g,16,11,2,c[4]);rect(g,h,9,19,2,6);rect(g,h,21,19,2,6);}
            default -> {poly(g,o,5,6,14,6,14,20,16,22,16,29,3,29,3,23,5,20);poly(g,o,18,6,27,6,27,20,29,23,29,29,16,29,16,22,18,20);rect(g,m,7,8,5,14);rect(g,m,20,8,5,14);rect(g,m,5,23,9,4);rect(g,m,18,23,9,4);rect(g,h,7,9,5,2);rect(g,h,20,9,5,2);rect(g,c[4],8,18,4,2);rect(g,c[4],20,18,4,2);}
        }
        g.dispose();return b;
    }
    // Use ONLY the existing project's alpha/UV layout as a placement mask. All visible
    // colors and plate motifs are painted anew, not copied from the old variant.
    static BufferedImage armorLayer(BufferedImage mask,int material){
        int w=mask.getWidth(),h=mask.getHeight();BufferedImage b=image(w,h);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            int a=mask.getRGB(x,y)>>>24;if(a==0)continue;
            boolean edge=x==0||y==0||x==w-1||y==h-1||alpha(mask,x-1,y)==0||alpha(mask,x+1,y)==0||alpha(mask,x,y-1)==0||alpha(mask,x,y+1)==0;
            double t=((x%8)<2?.8:(x%8)<5?.48:.22);
            int col=blend(c[1],c[3],t);
            if(material>0)col=blend(col,c[0],.12);
            if(y%6==0)col=c[3];else if(y%6==5)col=c[1];
            if(theme==0&&(x+y)%13==0)col=c[5];
            if(theme==1&&((x-y+128)%11==0))col=c[4];
            if(theme==2&&((x+2*y)%11==0))col=c[4];
            if(edge)col=c[0];
            b.setRGB(x,y,(a<<24)|col);
        }
        return b;
    }
    static int alpha(BufferedImage b,int x,int y){return x<0||y<0||x>=b.getWidth()||y>=b.getHeight()?0:b.getRGB(x,y)>>>24;}
    static BufferedImage bow(int pulling){
        BufferedImage b=image(32,32);Graphics2D g=g(b);
        int bend=pulling<0?0:pulling+1;
        int x0=7+bend,y0=27,x1=27,y1=7+bend;
        // Curved limbs, central grip, string and all three draw states.
        int[] path={x0,y0,3+bend,19,4+bend,12,10,5+bend,18,3+bend,x1,y1};
        for(int i=0;i<path.length-2;i+=2)line(g,c[0],5,path[i],path[i+1],path[i+2],path[i+3]);
        for(int i=0;i<path.length-2;i+=2)line(g,c[2],3,path[i],path[i+1],path[i+2],path[i+3]);
        for(int i=0;i<path.length-2;i+=2)line(g,c[3],1,path[i],path[i+1],path[i+2],path[i+3]);
        line(g,c[0],5,6+bend,15,10+bend,11);line(g,c[6],3,6+bend,15,10+bend,11);diamond(g,8+bend,13,2,c[4]);
        int pullX=17+2*bend,pullY=17+2*bend;
        line(g,c[5],1,x0,y0,pullX,pullY);line(g,c[5],1,pullX,pullY,x1,y1);
        if(pulling>=0){line(g,c[1],2,pullX+2,pullY+2,10,10);line(g,c[3],1,pullX+2,pullY+2,10,10);poly(g,c[4],8,8,14,9,9,14);}
        g.dispose();return b;
    }
    static BufferedImage pearl(){
        BufferedImage b=image(32,32);Graphics2D g=g(b);
        for(int y=2;y<30;y++)for(int x=2;x<30;x++){double r=Math.hypot(x-15.5,y-15.5);if(r>13.5)continue;
            int col=r>12?c[0]:blend(c[1],c[2],Math.max(0,1-Math.hypot(x-11,y-9)/23));
            b.setRGB(x,y,0xff000000|col);}
        if(theme==0){line(g,c[4],2,8,19,24,12);line(g,c[5],1,10,18,24,12);diamond(g,17,16,4,c[3]);}
        if(theme==1){diamond(g,16,16,8,c[0]);diamond(g,16,16,6,c[4]);diamond(g,16,16,3,c[5]);}
        if(theme==2){poly(g,c[4],9,21,13,12,17,18,21,7,24,17,20,25,13,26);poly(g,c[5],13,23,17,17,19,23,17,25);}
        rect(g,c[3],8,8,3,2);dot(g,8,10,c[3]);g.dispose();return b;
    }
    static BufferedImage crosshair(){
        BufferedImage b=image(15,15);Graphics2D g=g(b);int w=0xFFFFFF;
        if(theme==0){rect(g,w,7,2,1,4);rect(g,w,7,9,1,4);rect(g,w,2,7,4,1);rect(g,w,9,7,4,1);dot(g,7,7,w);}
        if(theme==1){for(int i=0;i<4;i++){int sx=(i%2==0?3:11),sy=(i<2?3:11);line(g,w,1,sx,sy,sx+(sx<7?2:-2),sy);line(g,w,1,sx,sy,sx,sy+(sy<7?2:-2));}dot(g,7,7,w);}
        if(theme==2){for(int y=3;y<=11;y++)for(int x=3;x<=11;x++){int d=Math.abs(x-7)+Math.abs(y-7);if(d==4)dot(g,x,y,w);}dot(g,7,7,w);}
        g.dispose();return b;
    }
    static BufferedImage carrot(){
        BufferedImage b=image(32,32);Graphics2D g=g(b);poly(g,c[0],3,28,7,17,14,7,21,6,26,12,24,19,12,27);poly(g,c[2],5,26,9,18,15,9,20,8,24,12,22,18,12,25);line(g,c[3],2,8,22,17,11);line(g,c[1],2,13,15,16,18);line(g,c[1],2,9,20,12,23);poly(g,c[0],20,9,19,2,23,4,27,1,27,6,31,8,25,13);poly(g,c[4],21,8,21,4,24,6,27,3,26,8,29,8,25,11);g.dispose();return b;
    }
    static BufferedImage food(String type){
        if(type.equals("golden_carrot"))return carrot();
        BufferedImage b=image(32,32);Graphics2D g=g(b);
        if(type.equals("chorus_fruit")){
            poly(g,c[0],3,9,9,4,16,6,24,3,29,10,27,17,30,25,22,29,15,26,8,29,2,21,5,15);
            poly(g,c[2],5,10,10,6,16,8,23,5,27,10,25,17,28,24,22,27,15,24,9,27,4,21,7,15);
            for(int[] p:new int[][]{{10,11},{22,12},{16,20},{9,23},{24,24}}){diamond(g,p[0],p[1],3,c[1]);dot(g,p[0],p[1]-1,c[3]);}
        }else{
            int base=type.equals("cooked_beef")?0x91483C:0xC37B63;
            poly(g,c[0],3,15,6,8,13,5,21,6,29,12,29,21,23,27,12,28,5,23);
            poly(g,blend(base,c[2],.25),5,15,8,10,13,7,21,8,27,13,27,20,22,25,12,26,7,22);
            line(g,blend(base,c[3],.55),2,9,12,21,10);line(g,blend(base,c[1],.6),2,9,16,25,20);line(g,blend(base,c[1],.6),2,8,21,18,23);
            diamond(g,21,14,3,c[4]);
        }
        g.dispose();return b;
    }
    static BufferedImage shieldFace(){
        BufferedImage b=image(32,32);Graphics2D g=g(b);
        poly(g,c[0],6,3,26,3,26,21,16,30,6,21);poly(g,c[2],8,5,24,5,24,20,16,27,8,20);
        poly(g,c[1],16,6,23,6,23,19,16,26);line(g,c[3],1,8,6,23,6);diamond(g,16,15,7,c[0]);
        if(theme==0){line(g,c[5],2,16,10,16,20);line(g,c[5],2,12,15,20,15);diamond(g,16,15,2,c[4]);}
        if(theme==1){diamond(g,16,15,5,c[4]);diamond(g,16,15,3,c[5]);}
        if(theme==2){poly(g,c[4],12,19,12,14,16,9,18,15,21,12,20,19,16,21);poly(g,c[5],14,19,16,14,18,19);}
        g.dispose();return b;
    }
    static BufferedImage shieldUv(){
        BufferedImage b=image(64,64);Graphics2D g=g(b);
        // Plain shield plate's two broad 12x22 faces, one-pixel edges, handle strip.
        rect(g,c[1],0,0,27,23);rect(g,c[2],1,0,12,1);rect(g,c[2],14,0,12,1);
        BufferedImage face=shieldFace();BufferedImage crop=face.getSubimage(6,3,20,27);
        // Fill rectangular plate behind the heraldic design, so no transparent holes.
        for(int x:new int[]{1,14}){rect(g,c[1],x,1,12,22);g.drawImage(crop,x,1,12,22,null);rect(g,c[3],x,1,12,1);}
        rect(g,c[0],26,0,16,12);rect(g,c[6],28,1,12,10);rect(g,c[3],29,1,1,10);
        g.dispose();return b;
    }
    static BufferedImage trident(){
        BufferedImage b=image(32,32);Graphics2D g=g(b);
        line(g,c[0],5,4,28,23,9);line(g,c[2],3,4,28,23,9);line(g,c[3],1,4,27,23,8);
        line(g,c[0],5,13,7,25,19);line(g,c[2],3,13,7,25,19);
        for(int[] p:new int[][]{{13,7},{19,13},{25,19}}){line(g,c[0],4,p[0],p[1],p[0]+5,p[1]-5);line(g,c[3],2,p[0],p[1],p[0]+5,p[1]-5);diamond(g,p[0]+5,p[1]-5,2,c[4]);}
        diamond(g,19,13,3,c[0]);diamond(g,19,13,2,c[4]);g.dispose();return b;
    }
    static BufferedImage tridentUv(){
        BufferedImage b=image(32,32);
        for(int y=0;y<32;y++)for(int x=0;x<32;x++){
            int col=blend(c[1],c[3],(x%4)/4.0);
            if(y<7)col=blend(c[2],c[5],(x%3)/3.0);
            else if(y%7==0||y%7==1)col=c[4];
            b.setRGB(x,y,0xff000000|col);
        }return b;
    }
    static BufferedImage wings(BufferedImage mask){
        int w=mask.getWidth(),h=mask.getHeight();BufferedImage b=image(w,h);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            int a=alpha(mask,x,y);if(a==0)continue;
            double u=x/(double)w,v=y/(double)h;
            double stripe=Math.sin((u*10+v*3)*Math.PI);
            int col=blend(c[1],c[2],.25+.55*(stripe*.5+.5));
            if((y+Math.round(x*.4))%17<2)col=c[3];
            if((y+Math.round(x*.4))%31<3)col=c[4];
            if(alpha(mask,x-1,y)==0||alpha(mask,x+1,y)==0||alpha(mask,x,y-1)==0||alpha(mask,x,y+1)==0)col=c[0];
            b.setRGB(x,y,(a<<24)|col);
        }return b;
    }
    static BufferedImage wingPreview(BufferedImage uv){
        int unit=uv.getWidth()/64,l=46*unit,t=22*unit,r=22*unit,b=2*unit;
        for(int y=2*unit;y<22*unit;y++)for(int x=22*unit;x<46*unit;x++)if(alpha(uv,x,y)>0){l=Math.min(l,x);t=Math.min(t,y);r=Math.max(r,x+1);b=Math.max(b,y+1);}
        if(l>=r||t>=b)return squarePreview(uv);
        float k=Math.min(15f/(r-l),30f/(b-t));int ww=Math.max(1,Math.round((r-l)*k)),hh=Math.max(1,Math.round((b-t)*k)),yy=(32-hh)/2;
        BufferedImage out=image(32,32);Graphics2D g=g(out);g.drawImage(uv,15-ww,yy,15,yy+hh,r,t,l,b,null);g.drawImage(uv,17,yy,17+ww,yy+hh,l,t,r,b,null);g.dispose();return out;
    }
    static BufferedImage fire(int phase){
        int w=32,n=16;BufferedImage b=image(w,w*n);
        for(int f=0;f<n;f++)for(int x=0;x<w;x++){
            double time=(f+phase)*Math.PI*2/n;
            double height=11+8*Math.pow(Math.sin(x*.27+time),2)+6*Math.pow(Math.sin(x*.53-time),2)+3*Math.sin(x*.19+time);
            int top=w-(int)Math.round(height);
            for(int y=Math.max(1,top);y<w;y++){
                double d=(y-top)/(double)Math.max(1,w-top);
                int col=d<.13?c[1]:d<.38?c[4]:d<.67?c[2]:c[3];
                int a=d<.08?190:255;b.setRGB(x,y+f*w,(a<<24)|col);
            }
        }return b;
    }
    static double hash(int x,int y,int z){long v=x*374761393L+y*668265263L+z*1274126177L;v=(v^(v>>>13))*1274126177L;return ((v^(v>>>16))&0xffffff)/16777215.0;}
    static double fade(double x){return x*x*(3-2*x);}
    static double lerp(double a,double b,double t){return a+(b-a)*t;}
    static double noise(double x,double y,double z){
        int a=(int)Math.floor(x),b=(int)Math.floor(y),d=(int)Math.floor(z);double u=fade(x-a),v=fade(y-b),w=fade(z-d);
        return lerp(lerp(lerp(hash(a,b,d),hash(a+1,b,d),u),lerp(hash(a,b+1,d),hash(a+1,b+1,d),u),v),lerp(lerp(hash(a,b,d+1),hash(a+1,b,d+1),u),lerp(hash(a,b+1,d+1),hash(a+1,b+1,d+1),u),v),w);
    }
    static BufferedImage sky(){
        int s=512;BufferedImage im=image(s*3,s*2);int dark=blend(c[0],0x020515,.66);
        for(int face=0;face<6;face++)for(int y=0;y<s;y++)for(int x=0;x<s;x++){
            double u=(x+.5)*2/s-1,v=(y+.5)*2/s-1;
            double[] p=switch(face){case 0->new double[]{1,-v,-u};case 1->new double[]{-1,-v,u};case 2->new double[]{u,1,v};case 3->new double[]{u,-1,-v};case 4->new double[]{u,-v,1};default->new double[]{-u,-v,-1};};
            double length=Math.sqrt(p[0]*p[0]+p[1]*p[1]+p[2]*p[2]),a=p[0]/length,d=p[1]/length,e=p[2]/length;
            double n=noise(a*4+theme*3,d*4,e*4)*.6+noise(a*10,d*10+theme*8,e*10)*.29+noise(a*23,d*23,e*23)*.11;
            double cloud=Math.max(0,(n-.43)*2.4);
            int col=blend(dark,c[2],cloud*.72);
            col=blend(col,c[4],Math.max(0,cloud-.37)*.45);
            double star=hash((int)(a*2000),(int)(d*2000),(int)(e*2000)+theme);
            if(star>.997)col=blend(col,c[5],.92);
            im.setRGB(face%3*s+x,face/3*s+y,0xff000000|col);
        }return im;
    }
    static final class Variant {
        final int slot,index; final Path base; final java.util.List<String> paths=new ArrayList<>();
        Variant(int slot,String name)throws Exception{this.slot=slot;index=next[slot]++;base=VAR.resolve(slot+"/"+index);if(Files.exists(base))throw new IllegalStateException("Refusing overwrite "+base);Files.createDirectories(base);additions.add(slot+"|"+index+"|"+name);}
        void png(String path,BufferedImage b)throws Exception{Path dest=base.resolve(path);Files.createDirectories(dest.getParent());ImageIO.write(b,"png",dest.toFile());paths.add(path);}
        void text(String path,String text)throws Exception{Path dest=base.resolve(path);Files.createDirectories(dest.getParent());Files.writeString(dest,text);paths.add(path);}
        void item(String name,BufferedImage b)throws Exception{png(MC+"item/"+name+".png",b);}
        void finish(BufferedImage preview)throws Exception{Files.writeString(VAR.resolve(slot+"/"+index+".txt"),String.join("\n",paths)+"\n");ImageIO.write(squarePreview(preview),"png",CARDS.resolve(slot+"_"+index+".png").toFile());}
    }
    static BufferedImage template(int slot,String path)throws Exception{
        return ImageIO.read(VAR.resolve(slot+"/0/"+MC+path+".png").toFile());
    }
    static void add(int slot)throws Exception{
        String name=slot==18?new String[]{"Frost Dot","Nebula Corners","Ember Diamond"}[theme]:slot==3?new String[]{"Frost Owl","Nebula Golem","Ember Fox"}[theme]:NAMES[theme];
        Variant v=new Variant(slot,name);BufferedImage preview;
        switch(slot){
            case 0,1,8 -> {String[] items=slot==0?new String[]{"diamond_sword"}:slot==1?new String[]{"netherite_sword"}:new String[]{"iron_sword","golden_sword","stone_sword","wooden_sword"};preview=sword(slot==1?2:0);for(int i=0;i<items.length;i++)v.item(items[i],sword(slot==1?2:i));}
            case 2 -> {preview=mace();v.item("mace",preview);}
            case 3 -> {preview=totem();v.item("totem_of_undying",preview);}
            case 4 -> {preview=apple(false);v.item("golden_apple",preview);v.item("enchanted_golden_apple",apple(true));}
            case 5,6,24 -> {
                String[] mats=slot==5?new String[]{"diamond"}:slot==6?new String[]{"netherite"}:new String[]{"iron","gold","chainmail"};
                preview=armorItem("chestplate");
                for(String mat:mats){
                    for(String kind:new String[]{"humanoid","humanoid_leggings"}){
                        String path="entity/equipment/"+kind+"/"+mat;
                        v.png(MC+path+".png",armorLayer(template(slot,path),slot==6?1:0));
                    }
                    String prefix=mat.equals("gold")?"golden":mat;
                    for(String part:new String[]{"helmet","chestplate","leggings","boots"})v.item(prefix+"_"+part,armorItem(part));
                }
            }
            case 7 -> {BufferedImage atlas=sky();v.png("assets/nuit/sky/menu.png",atlas);preview=atlas.getSubimage(512,512,512,512);}
            case 11 -> {BufferedImage uv=shieldUv();v.png(MC+"entity/shield_base_nopattern.png",uv);preview=uv.getSubimage(1,1,12,22);}
            case 12 -> {preview=bow(-1);v.item("bow",preview);for(int frame=0;frame<3;frame++)v.item("bow_pulling_"+frame,bow(frame));}
            case 15 -> {preview=pearl();v.item("ender_pearl",preview);}
            case 18 -> {preview=crosshair();v.png(MC+"gui/sprites/hud/crosshair.png",preview);}
            case 19 -> {preview=carrot();for(String item:new String[]{"golden_carrot","chorus_fruit","cooked_beef","cooked_porkchop"})v.item(item,food(item));}
            case 22 -> {BufferedImage uv=wings(template(slot,"entity/equipment/wings/elytra"));v.png(MC+"entity/equipment/wings/elytra.png",uv);preview=wingPreview(uv);}
            case 25 -> {BufferedImage f=fire(0);String path=MC+"block/fire_0.png";v.png(path,f);v.text(path+".mcmeta","{\"animation\":{\"frametime\":2}}");path=MC+"block/fire_1.png";v.png(path,fire(4));v.text(path+".mcmeta","{\"animation\":{\"frametime\":2}}");preview=f.getSubimage(0,0,32,32);}
            case 27 -> {preview=trident();v.item("trident",preview);v.png(MC+"entity/trident.png",tridentUv());}
            default -> throw new IllegalArgumentException("slot "+slot);
        }
        v.finish(preview);
    }
    public static void main(String[] args)throws Exception{
        Path index=VAR.resolve("index.txt");String old=Files.readString(index);
        for(String row:old.split("\n"))if(!row.isBlank()){String[] p=row.split("\\|",3);int slot=Integer.parseInt(p[0]),id=Integer.parseInt(p[1]);if(id!=next[slot]++)throw new IllegalStateException(row);}
        if(old.contains("|Frost Owl"))throw new IllegalStateException("Collections already installed");
        for(theme=0;theme<NAMES.length;theme++){c=COLORS[theme];for(int slot:SLOTS)add(slot);}
        Files.writeString(index,old.stripTrailing()+"\n"+String.join("\n",additions)+"\n");System.out.println("Added "+additions.size()+" original variants.");
    }
}
