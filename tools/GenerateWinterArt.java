import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import java.util.Random;

/** Original UI illustrations. Run from project root with java tools/GenerateWinterArt.java. */
class GenerateWinterArt {
    static final String ROOT="src/main/resources/assets/texturemenu/textures/gui/hefner/";
    interface Painter {void paint(Graphics2D g);}
    static void make(String name,int w,int h,Painter painter)throws Exception{
        BufferedImage im=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.scale(2,2);painter.paint(g);g.dispose();
        ImageIO.write(im,"png",new File(ROOT+name+".png"));
    }
    static Color c(int rgb){return new Color(rgb);}
    static void ellipse(Graphics2D g,double x,double y,double w,double h,Color color){g.setColor(color);g.fill(new Ellipse2D.Double(x,y,w,h));}
    static void poly(Graphics2D g,Color color,double... points){Path2D p=new Path2D.Double();p.moveTo(points[0],points[1]);for(int i=2;i<points.length;i+=2)p.lineTo(points[i],points[i+1]);p.closePath();g.setColor(color);g.fill(p);}
    static void star(Graphics2D g,double x,double y,double r,Color color){Path2D p=new Path2D.Double();for(int i=0;i<10;i++){double a=-Math.PI/2+i*Math.PI/5,rr=i%2==0?r:r*.43;double xx=x+Math.cos(a)*rr,yy=y+Math.sin(a)*rr;if(i==0)p.moveTo(xx,yy);else p.lineTo(xx,yy);}p.closePath();g.setColor(color);g.fill(p);}
    static void line(Graphics2D g,double x,double y,double x2,double y2,Color color,float stroke){g.setStroke(new BasicStroke(stroke,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.setColor(color);g.draw(new Line2D.Double(x,y,x2,y2));}
    static void ball(Graphics2D g,double x,double y,double r,Color color){
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x-r*.3,y-r*.35),(float)(r*1.35),new float[]{0,.45f,1},new Color[]{Color.WHITE,color,color.darker().darker()}));g.fill(new Ellipse2D.Double(x-r,y-r,2*r,2*r));}
    static void gift(Graphics2D g,int x,int y,int w,int h,Color body,Color ribbon){
        g.setPaint(new GradientPaint(x,y,body.brighter(),x+w,y+h,body.darker()));g.fillRoundRect(x,y,w,h,2,2);
        g.setColor(ribbon);g.fillRect(x+w/2-1,y,3,h);g.fillRect(x,y+3,w,2);
        g.setStroke(new BasicStroke(1.5f));g.draw(new Ellipse2D.Double(x+w/2-6,y-5,6,5));g.draw(new Ellipse2D.Double(x+w/2,y-5,6,5));
    }
    static void snowman(Graphics2D g){
        ball(g,15,26,10,c(0xB2B9F9));ball(g,15,13,7,c(0xDADFFF));
        g.setColor(c(0xD83C43));g.fillRoundRect(8,17,14,4,3,3);g.fillRoundRect(18,19,4,8,2,2);
        ellipse(g,11.9,11,1.5,1.5,c(0x232034));ellipse(g,17,11,1.5,1.5,c(0x232034));poly(g,c(0xFF8B32),15,13,23,15,15,15);
        for(int y=23;y<32;y+=5)ellipse(g,14,y,2,2,c(0x313246));
        g.setColor(c(0x28263B));g.fillRoundRect(9,1,13,9,2,2);g.fillRoundRect(6,8,19,3,2,2);
        line(g,6,23,1,18,c(0x855442),1.6f);line(g,24,23,29,17,c(0x855442),1.6f);
    }
    public static void main(String[] args)throws Exception{
        new File(ROOT).mkdirs();
        make("snowbank",1160,38,g->{
            Random r=new Random(134);
            for(int i=0;i<65;i++){
                double x=i*9.2-10, y=9+r.nextInt(6),w=16+r.nextInt(12),h=12+r.nextInt(7);
                g.setPaint(new GradientPaint((float)x,(float)(y-7),c(0xFFFFFF),(float)(x+8),(float)(y+h),c(0x8B68E7)));
                g.fill(new Ellipse2D.Double(x,y-5,w,h));
            }
            g.setPaint(new GradientPaint(0,10,new Color(202,194,255,70),0,19,c(0x9D81EC)));g.fillRect(0,11,580,8);
        });
        make("tree",192,220,g->{
            Random r=new Random(554);
            g.setColor(c(0x73432C));g.fillRoundRect(41,76,9,26,3,3);
            for(int n=0;n<5;n++){
                int y=12+n*12, half=11+n*7;
                Path2D p=new Path2D.Double();p.moveTo(45,y);
                p.curveTo(39-half*.15,y+12,45-half*.9,y+19,45-half,y+24);
                p.quadTo(45-half*.48,y+29,45,y+26);p.quadTo(45+half*.48,y+29,45+half,y+24);
                p.curveTo(45+half*.8,y+12,48,y+11,45,y);p.closePath();
                g.setPaint(new GradientPaint(26,y,c(0x30854D),64,y+27,c(0x092D27)));g.fill(p);
                for(int i=0;i<11;i++){
                    double xx=45+(r.nextDouble()-.5)*half*1.6,yy=y+17+r.nextDouble()*8;
                    line(g,xx-2,yy+1,xx+2,yy-1,new Color(131,218,134,90),1f);
                }
                for(int i=0;i<4;i++){
                    double xx=45+(r.nextDouble()-.5)*half*1.6,yy=y+17+r.nextDouble()*7;
                    ball(g,xx,yy,1.7+r.nextDouble(),i%2==0?c(0xFFCF43):c(0xE95154));
                }
                Path2D q=new Path2D.Double();q.moveTo(45-half*.72,y+20);q.quadTo(45,y+30,45+half*.72,y+20);
                g.setColor(c(0xEAC05F));g.setStroke(new BasicStroke(.9f));g.draw(q);
            }
            for(int i=0;i<6;i++)star(g,45,10,9-i*.55,new Color(255,183,45,25));
            star(g,45,10,7,c(0xFFD352));star(g,45,10,4,c(0xFFF4B2));
            gift(g,16,89,15,17,c(0xBC304D),c(0xFED968));gift(g,44,91,17,15,c(0xCC5540),c(0xF3D46A));gift(g,31,96,13,11,c(0x7645DA),c(0xF1C963));
            g.translate(62,73);g.scale(.87,.87);snowman(g);
        });
        make("snowman",62,74,GenerateWinterArt::snowman);
        make("emblem",126,126,g->{
            for(int a=0;a<2;a++){Graphics2D h=(Graphics2D)g.create();h.rotate(Math.toRadians(a==0?42:-42),31.5,31.5);
                for(int i=7;i>0;i--){h.setStroke(new BasicStroke(i));h.setColor(new Color(177,65,255,15));h.draw(new Ellipse2D.Double(6,19,51,25));}
                h.setStroke(new BasicStroke(2.7f));h.setPaint(new GradientPaint(6,12,c(0xF0B5FF),57,47,c(0x6D30DA)));h.draw(new Ellipse2D.Double(6,19,51,25));h.dispose();}
            star(g,31.5,31.5,13,new Color(152,54,255,65));star(g,31.5,31.5,9,c(0xE6B4FF));star(g,31.5,31.5,5,c(0xFFF0FF));
        });
        make("cloud",52,48,g->{
            ball(g,8,15,6,c(0xAFA6FF));ball(g,14,10,7,c(0xC9C2FF));ball(g,19,15,6,c(0xABA1F8));
            g.setPaint(new GradientPaint(2,13,c(0xEEE8FF),4,24,c(0xA9A0F5)));g.fillRoundRect(2,14,22,8,8,8);
        });
        make("sword",52,48,g->{
            line(g,5,20,21,4,new Color(194,146,255,60),8);
            line(g,5,20,20,5,c(0x7D65B8),5);
            line(g,8,17,21,4,c(0xF1F0FF),3.2f);
            line(g,4,13,11,20,c(0xD7D1F9),3);
            line(g,4,20,7,17,c(0xFEF9FF),2);
        });
        make("mace",52,48,g->{
            line(g,4,21,18,7,c(0x756D8B),4);line(g,4,20,18,6,c(0xC6C0DE),2);
            g.translate(17,7);g.rotate(-Math.PI/4);
            g.setColor(c(0x655F83));g.fillRect(-5,-5,10,10);g.setColor(c(0xD9D6E8));g.fillRect(-4,-4,8,8);
            for(int i=0;i<4;i++){poly(g,c(0xFBF9FF),-2,-4,0,-8,2,-4);g.rotate(Math.PI/2);}
            g.setColor(c(0x9991B4));g.fillRect(-2,-2,4,4);
        });
        make("totem",52,48,g->{
            g.setColor(new Color(255,180,50,65));g.fillRoundRect(2,0,22,24,10,10);
            poly(g,c(0xC47B2D),3,8,9,5,17,5,23,8,20,13,17,12,17,20,9,20,9,12,6,13);
            g.setColor(c(0xFFD578));g.fillRect(7,4,12,8);g.fillRect(10,12,6,8);g.fillRect(3,7,7,4);g.fillRect(16,7,7,4);
            g.setColor(c(0xBF7731));g.fillRect(9,20,3,3);g.fillRect(14,20,3,3);g.fillRect(11,7,4,3);
            g.setColor(c(0x33B97A));g.fillRect(9,7,2,2);g.fillRect(15,7,2,2);
            g.setColor(c(0xFFF2A2));g.fillRect(8,4,10,2);g.fillRect(10,13,2,5);
        });
        make("apple",52,48,g->{
            g.setColor(new Color(255,187,48,55));g.fillOval(2,4,22,20);
            ball(g,9,13,7,c(0xF8B522));ball(g,16,13,7,c(0xF8AD19));ball(g,13,16,6,c(0xFFD956));
            line(g,13,5,14,1,c(0x8D6238),2);poly(g,c(0x93CE5B),14,4,18,0,22,2,17,6);
        });
        make("armor",52,48,g->{
            double[] pts={3,4,9,1,12,5,14,5,17,1,23,4,21,11,18,9,18,22,8,22,8,9,5,11};
            poly(g,c(0xD2D0FF),pts);
            poly(g,c(0x766ED9),5,5,9,3,12,7,14,7,17,3,21,5,20,8,16,8,16,20,10,20,10,8,6,8);
            poly(g,c(0xA8A8FF),10,8,16,8,16,17,10,17);line(g,10,19,16,19,c(0xE9E8FF),1);
        });
        Color white=c(0xEFEAFF);
        make("gear",40,40,g->{
            for(int i=0;i<8;i++){double a=i*Math.PI/4;line(g,10+Math.cos(a)*5,10+Math.sin(a)*5,10+Math.cos(a)*8,10+Math.sin(a)*8,white,3);}
            g.setColor(white);g.setStroke(new BasicStroke(3));g.draw(new Ellipse2D.Double(4,4,12,12));});
        make("palette",40,40,g->{
            g.setColor(white);g.setStroke(new BasicStroke(2));g.draw(new Ellipse2D.Double(2,2,16,16));for(int i=0;i<4;i++){double a=3.6+i*.8;ellipse(g,9+5*Math.cos(a),9+5*Math.sin(a),2,2,white);}ellipse(g,9,11,4,4,white);});
        make("info",40,40,g->{ellipse(g,8,2,4,4,white);line(g,10,9,10,16,white,3.5f);line(g,7,17,13,17,white,2);});
        make("close",40,40,g->{line(g,5,5,15,15,c(0xC66AFF),3);line(g,15,5,5,15,c(0xC66AFF),3);});
    }
}
