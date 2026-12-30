package texmenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class LegacyMenuScreen extends Screen {
    private static final int W = 330;
    private static final int H = 268;
    private static final String[] TABS = {"Меч", "Булава", "Тотем", "Яблоко", "Броня", "Небо"};
    private static final int[][] TAB_SLOTS = {{0, 1}, {2}, {3}, {4}, {5, 6}, {7}};
    private static int tab = 0;
    private boolean changed = false;
    private final long opened = System.currentTimeMillis();

    public LegacyMenuScreen(boolean changed) {
        super(Component.literal("Hefner packs")); this.changed = changed;
    }

    private int left() { return (width - W) / 2; }
    private int top() {
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 220f);
        return (height - H) / 2 + (int) (24 * (1 - t) * (1 - t) * (1 - t));
    }

    private static void box(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 3, y, x + w - 3, y + h, color);
        g.fill(x + 1, y + 1, x + 3, y + h - 1, color);
        g.fill(x + w - 3, y + 1, x + w - 1, y + h - 1, color);
        g.fill(x, y + 3, x + 1, y + h - 3, color);
        g.fill(x + w - 1, y + 3, x + w, y + h - 3, color);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private int tileX(int i) { return left() + 11 + (i % 5) * 62; }
    private int tileY(int row, int i) { return top() + 62 + row * 96 + (i / 5) * 44; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int x = left(), y = top();
        box(g, x, y, W, 28, 0xF0100C18);
        box(g, x, y + 34, W, H - 34, 0xEC100C18);
        for (int i = 0; i < TABS.length; i++) {
            int tx = x + 4 + i * 54;
            boolean hover = inside(mouseX, mouseY, tx, y + 4, 52, 20);
            if (tab == i || hover) box(g, tx, y + 4, 52, 20, tab == i ? 0xFF7C4DDB : 0xFF261D36);
            g.drawCenteredString(font, TABS[i], tx + 26, y + 10, 0xFFFFFFFF);
        }
        g.drawString(font, "Hefner packs", x + 10, y + 40, 0xFFB98CFF);
        box(g, x + 240, y + 36, 80, 15, 0xFF3A2560);
        g.drawCenteredString(font, "Hefner UI", x + 280, y + 39, 0xFFFFFFFF);
        int[] slots = TAB_SLOTS[tab];
        for (int row = 0; row < slots.length; row++) {
            int slot = slots[row];
            if (slots.length > 1) {
                g.drawString(font, row == 0 ? "Алмазные" : "Незеритовые", x + 11, y + 52 + row * 96, 0xFFB98CFF);
            }
            for (int i = 0; i < Skins.count(slot); i++) {
                int tx = tileX(i), ty = tileY(row, i);
                boolean selected = Skins.chosen(slot) == i;
                boolean hover = inside(mouseX, mouseY, tx, ty, 58, 42);
                g.fill(tx, ty, tx + 58, ty + 42, selected ? 0xFF3A2560 : hover ? 0xFF261D36 : 0xFF19131F);
                if (selected) g.fill(tx, ty + 41, tx + 58, ty + 42, 0xFFB98CFF);
                icon(g, slot, i, tx + 13, ty + 1, 32);
                g.drawCenteredString(font, Skins.name(slot, i), tx + 29, ty + 33, 0xFFD8D0E8);
            }
        }

        g.drawString(font, "Обычная", x + 200, y + 252, 0xFFA89CC0);
        g.drawString(font, "Готово", x + 274, y + 252, 0xFFB98CFF);
    }

    private void icon(GuiGraphics g, int slot, int skin, int x, int y, int size) {
        Identifier id = Identifier.fromNamespaceAndPath("texturemenu",
                "textures/gui/skins/" + slot + "_" + skin + ".png");
        int s = 32;
        g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0, 0, size, size, s, s, s, s);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return false;
        double mx = event.x(), my = event.y();
        int x = left(), y = top();
        if (inside(mx, my, x + 240, y + 36, 80, 15)) {
            UiSettings.classic = false; UiSettings.save();
            minecraft.setScreen(new MenuScreen(changed)); return true;
        }
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, x + 4 + i * 54, y + 4, 52, 20)) {
                tab = i;
                return true;
            }
        }
        int[] slots = TAB_SLOTS[tab];
        for (int row = 0; row < slots.length; row++) {
            for (int i = 0; i < Skins.count(slots[row]); i++) {
                if (inside(mx, my, tileX(i), tileY(row, i), 58, 42)) {
                    Skins.choose(slots[row], i);
                    changed = true;
                    return true;
                }
            }
        }
        if (inside(mx, my, x + 196, y + 246, 62, 20)) {
            for (int slot : slots) Skins.choose(slot, -1);
            changed = true;
            return true;
        }
        if (inside(mx, my, x + 268, y + 246, 54, 20)) {
            onClose();
            return true;
        }
        return false;
    }

    @Override
    public void onClose() {
        super.onClose();
        if (changed) Skins.apply(minecraft);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
