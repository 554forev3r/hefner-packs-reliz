package texmenu;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Full-viewport introduction shared by both menu modes. While holding, the
 * client UI is never drawn. In the reveal phase the greeting moves above the
 * viewport and the real client rises from below on the same easing curve.
 */
final class WelcomeIntro {
    static final long HOLD_NANOS = 5_000_000_000L;
    static final long SLIDE_NANOS = 850_000_000L;

    static float revealAt(long elapsedNanos) {
        float t=Math.max(0f,Math.min(1f,(elapsedNanos-HOLD_NANOS)/(float)SLIDE_NANOS));
        return t*t*(3f-2f*t);
    }

    static float reveal(WelcomeSession.Greeting greeting) {
        return greeting==null?1f:revealAt(greeting.elapsed());
    }

    static void render(GuiGraphics g,int width,int height,WelcomeSession.Greeting greeting,float reveal) {
        if(greeting==null || reveal>=1f)return;
        // Use the blurred live Minecraft scene as the wallpaper, not the desktop's UI.
        g.pose().pushMatrix();
        g.pose().translate(0f,-height*reveal);
        // Smooth, dim violet-tinted veil so the clock remains legible on bright maps.
        // Bands are drawn without gaps at every window size.
        for(int band=0;band<32;band++){
            int y0=band*height/32,y1=(band+1)*height/32;
            int opacity=108+(int)(64*Math.abs(2f*band/31f-1f));
            g.fill(0,y0,width,y1,(opacity<<24)|0x100C20);
        }
        float center=width/2f,base=Math.min(width/960f,height/540f);
        float textWidth=width*.9f;
        WelcomeFont.center(g,greeting.clock(),center,height*.33f,104f*base,textWidth);
        WelcomeFont.center(g,"МСК",center,height*.385f,23f*base,textWidth);
        WelcomeFont.center(g,"Welcome, "+greeting.name(),center,height*.64f,46f*base,textWidth);
        WeatherService.Weather weather=greeting.forecast();
        if (greeting.city()!=0) {
            String line=greeting.cityName()+" · "+weather.temperature();
            if(!weather.conditions().isBlank()) line+=" · "+weather.conditions();
            WelcomeFont.center(g,line,center,height*.72f,27f*base,textWidth);
        }
        g.pose().popMatrix();
    }
    private WelcomeIntro(){}
}
