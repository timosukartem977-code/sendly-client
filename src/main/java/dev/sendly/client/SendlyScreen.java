package dev.sendly.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public final class SendlyScreen extends Screen {

    private static final class Column {
        final String title;
        int x, y;
        boolean dragging = false;
        int dragOffX, dragOffY;

        Column(String title, int x, int y) {
            this.title = title;
            this.x = x;
            this.y = y;
        }
    }

    private static final List<Column> COLUMNS = new ArrayList<>();
    private static boolean initialized = false;
    private String searchQuery = "";

    private static final int COL_W = 84;
    private static final int COL_H = 212;
    private static final int HEADER_H = 18;
    private static final int ROW_H = 18;

    public SendlyScreen() {
        super(Text.literal("SENDLY 6-COL GUI"));
    }

    @Override
    protected void init() {
        if (!initialized) {
            String[] titles = {"Combat", "Movement", "Visuals", "Player", "Misc", "Themes"};
            int gap = 5;
            int totalW = titles.length * COL_W + (titles.length - 1) * gap;
            int startX = Math.max(6, (width - totalW) / 2);
            int startY = Math.max(10, (height - COL_H) / 2 - 8);

            COLUMNS.clear();
            for (int i = 0; i < titles.length; i++) {
                COLUMNS.add(new Column(titles[i], startX + i * (COL_W + gap), startY));
            }
            initialized = true;
        }
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x55090A0C);

        float scale = 0.72f;
        int accent = SendlyFeatures.getAccentColor();
        int accentDark = SendlyFeatures.getAccentDark();

        for (Column col : COLUMNS) {
            SendlyFeatures.drawSmoothCard(ctx, col.x, col.y, COL_W, COL_H, 7.0f,
                    SendlyFeatures.BG_COLUMN, SendlyFeatures.BORDER_GLASS);

            SendlyFeatures.drawSmoothCard(ctx, col.x + 2, col.y + 2, COL_W - 4, HEADER_H, 5.5f,
                    SendlyFeatures.BG_HEADER, 0);

            drawScaledText(ctx, col.title, col.x + 7, col.y + 8, scale, SendlyFeatures.TEXT_MAIN);
            drawPillToggle(ctx, col.x + COL_W - 21, col.y + 7, true, accent, accentDark);

            int curY = col.y + HEADER_H + 6;

            if (col.title.equals("Themes")) {
                drawScaledText(ctx, "ТЕМЫ", col.x + 7, curY, 0.62f, SendlyFeatures.TEXT_MUTED);
                curY += 10;

                for (int t = 0; t < SendlyFeatures.THEME_NAMES.length; t++) {
                    boolean active = !SendlyFeatures.rainbowTheme && SendlyFeatures.currentTheme == t;
                    if (active) {
                        SendlyFeatures.drawSmoothCard(ctx, col.x + 4, curY - 2, COL_W - 8, 15, 4.5f,
                                SendlyFeatures.BG_ROW_ON, SendlyFeatures.BORDER_GLASS);
                    }
                    SendlyFeatures.drawRoundedPolygon(ctx, col.x + 7, curY + 3, 4.0f, 4.0f, 2.0f,
                            active ? accent : SendlyFeatures.TEXT_MUTED);
                    drawScaledText(ctx, SendlyFeatures.THEME_NAMES[t], col.x + 14, curY + 2, 0.66f,
                            active ? SendlyFeatures.TEXT_MAIN : SendlyFeatures.TEXT_MUTED);
                    curY += 16;
                }

                curY += 6;
                drawScaledText(ctx, "ОСНОВНОЕ", col.x + 7, curY, 0.62f, SendlyFeatures.TEXT_MUTED);
                curY += 11;
                drawScaledText(ctx, "Радуга", col.x + 7, curY + 2, 0.68f, SendlyFeatures.TEXT_MAIN);
                drawPillToggle(ctx, col.x + COL_W - 21, curY + 1, SendlyFeatures.rainbowTheme, accent, accentDark);

            } else {
                List<SendlyFeatures.ModuleInfo> modules = SendlyFeatures.getByCategory(col.title);
                for (SendlyFeatures.ModuleInfo mod : modules) {
                    boolean matchesSearch = searchQuery.isEmpty()
                            || mod.name().toLowerCase().contains(searchQuery.toLowerCase());
                    if (!matchesSearch) continue;

                    boolean enabled = SendlyFeatures.isEnabled(mod.name());
                    boolean hovered = mouseX >= col.x + 4 && mouseX <= col.x + COL_W - 4
                            && mouseY >= curY && mouseY <= curY + ROW_H - 2;

                    if (enabled || hovered) {
                        SendlyFeatures.drawSmoothCard(ctx, col.x + 4, curY, COL_W - 8, ROW_H - 2, 4.5f,
                                enabled ? SendlyFeatures.BG_ROW_ON : 0x802E3238,
                                enabled ? SendlyFeatures.BORDER_GLASS : 0);
                    }

                    int textX = col.x + 7;
                    if (mod.hasDropdown()) {
                        drawScaledText(ctx, "▾", textX, curY + 5, 0.68f,
                                enabled ? SendlyFeatures.TEXT_MAIN : SendlyFeatures.TEXT_MUTED);
                        textX += 7;
                    }

                    drawScaledText(ctx, mod.name(), textX, curY + 5, 0.68f,
                            enabled ? SendlyFeatures.TEXT_MAIN : SendlyFeatures.TEXT_MUTED);

                    if (!mod.keyLabel().equals("NONE")) {
                        int nameW = (int) (textRenderer.getWidth(mod.name()) * 0.68f);
                        drawScaledText(ctx, mod.keyLabel(), textX + nameW + 4, curY + 5, 0.62f, SendlyFeatures.TEXT_MUTED);
                    }

                    drawPillToggle(ctx, col.x + COL_W - 21, curY + 4, enabled, accent, accentDark);
                    curY += ROW_H;
                }
            }
        }

        int searchW = 86;
        int searchH = 16;
        int sx = (width - searchW) / 2;
        int sy = height - 22;
        SendlyFeatures.drawSmoothCard(ctx, sx, sy, searchW, searchH, 5.5f,
                SendlyFeatures.BG_COLUMN, SendlyFeatures.BORDER_GLASS);
        String label = searchQuery.isEmpty() ? "Поиск" : searchQuery;
        int lw = (int) (textRenderer.getWidth(label) * 0.70f);
        drawScaledText(ctx, label, sx + (searchW - lw) / 2, sy + 5, 0.70f,
                searchQuery.isEmpty() ? SendlyFeatures.TEXT_MUTED : SendlyFeatures.TEXT_MAIN);

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void drawPillToggle(DrawContext ctx, int x, int y, boolean on, int accent, int accentDark) {
        SendlyFeatures.drawRoundedPolygon(ctx, x, y, 15.0f, 8.0f, 4.0f, on ? accentDark : 0xFF3A3E45);
        float knobX = on ? x + 8.0f : x + 1.5f;
        SendlyFeatures.drawRoundedPolygon(ctx, knobX, y + 1.5f, 5.0f, 5.0f, 2.5f, on ? accent : 0xFF9AA0AA);
    }

    private void drawScaledText(DrawContext ctx, String text, int x, int y, float scale, int color) {
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0);
        ctx.getMatrices().scale(scale, scale, 1.0f);
        ctx.drawTextWithShadow(textRenderer, text, 0, 0, color);
        ctx.getMatrices().pop();
    }
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = COLUMNS.size() - 1; i >= 0; i--) {
            Column col = COLUMNS.get(i);

            if (button == 0 && mouseX >= col.x && mouseX <= col.x + COL_W
                    && mouseY >= col.y && mouseY <= col.y + HEADER_H + 2) {
                col.dragging = true;
                col.dragOffX = (int) mouseX - col.x;
                col.dragOffY = (int) mouseY - col.y;
                return true;
            }

            int curY = col.y + HEADER_H + 6;
            if (col.title.equals("Themes") && button == 0) {
                curY += 10;
                for (int t = 0; t < SendlyFeatures.THEME_NAMES.length; t++) {
                    if (mouseX >= col.x + 4 && mouseX <= col.x + COL_W - 4
                            && mouseY >= curY - 2 && mouseY <= curY + 13) {
                        SendlyFeatures.currentTheme = t;
                        SendlyFeatures.rainbowTheme = false;
                        return true;
                    }
                    curY += 16;
                }
                curY += 17;
                if (mouseX >= col.x + 4 && mouseX <= col.x + COL_W - 4
                        && mouseY >= curY - 1 && mouseY <= curY + 13) {
                    SendlyFeatures.rainbowTheme = !SendlyFeatures.rainbowTheme;
                    return true;
                }
            } else if (button == 0) {
                List<SendlyFeatures.ModuleInfo> modules = SendlyFeatures.getByCategory(col.title);
                for (SendlyFeatures.ModuleInfo mod : modules) {
                    boolean matchesSearch = searchQuery.isEmpty()
                            || mod.name().toLowerCase().contains(searchQuery.toLowerCase());
                    if (!matchesSearch) continue;

                    if (mouseX >= col.x + 4 && mouseX <= col.x + COL_W - 4
                            && mouseY >= curY && mouseY <= curY + ROW_H - 2) {
                        SendlyFeatures.toggle(mod.name());
                        return true;
                    }
                    curY += ROW_H;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button == 0) {
            for (Column col : COLUMNS) {
                if (col.dragging) {
                    col.x = (int) mouseX - col.dragOffX;
                    col.y = (int) mouseY - col.dragOffY;
                    return true;
                }
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        for (Column col : COLUMNS) col.dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (Character.isLetterOrDigit(chr) || chr == ' ') {
            if (searchQuery.length() < 14) searchQuery += chr;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !searchQuery.isEmpty()) {
            searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(null);
    }
}
