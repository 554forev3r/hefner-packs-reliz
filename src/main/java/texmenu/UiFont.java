package texmenu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

/** Local-only smooth TrueType typography; does not change Minecraft's global font. */
final class UiFont {
    private static final FontDescription FONT = new FontDescription.Resource(Identifier.fromNamespaceAndPath("texturemenu","ui"));
    private static final FontDescription NOTO = new FontDescription.Resource(Identifier.fromNamespaceAndPath("texturemenu","noto"));
    private static final FontDescription TITLE = new FontDescription.Resource(Identifier.fromNamespaceAndPath("texturemenu","ui_bold"));
    private static Component text(String s){return UiSettings.fontStyle==1?Component.literal(s):Component.literal(s).withStyle(style -> style.withFont(UiSettings.fontStyle==2?NOTO:FONT));}
    static void title(GuiGraphics g,Font font,String s,int x,int y,int color){g.drawString(font,(UiSettings.fontStyle==0?Component.literal(s).withStyle(style -> style.withFont(TITLE)):text(s)),x,y,color,false);}
    static int width(Font font,String s){return font.width(text(s));}
    static void draw(GuiGraphics g,Font font,String s,int x,int y,int color){g.drawString(font,text(s),x,y,color,false);}
    static void center(GuiGraphics g,Font font,String s,int x,int y,int color){
        Component c=text(s);
        g.drawString(font,c,x-font.width(c)/2,y,color,false);
    }
    private UiFont(){}
}
