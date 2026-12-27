package dev.sendly.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class SendlyScreen extends Screen {

    private static final class Panel {
        final String category;
        int x, y;
        boolean expanded = true;
        boolean dragging = false;
        int dragOffsetX, dragOffsetY;

        Panel(String category, int x, int y) {
            this.category = category;
            this.x = x;
            this.y = y;
        }
    }

    private static final List<Panel> PANELS = new ArrayList<>();
    private static boolean initialized = false;

    private static final int PANEL_W = 106;
    private static final int HEADER_H = 18;
    private static final int ROW_H = 16;

    public SendlyScreen() {
        super(Text.literal("DELUXE CLICKGUI"));
    }

    @Override
    protected void init() {
        if (!initialized) {
            String[] categories = {"Combat", "Visuals", "Player", "HUD", "Misc"};
            int totalW = categories.length * PANEL_W + (categories.length - 1) * 8;
            int startX = Math.max(12, (width - totalW) / 2);
            int startY = 48;

            PANELS.clear();
            for (int i = 0; i < categories.length; i++) {
                PANELS.add(new Panel(categories[i], startX + i * (PANEL_W + 8), startY));
            }
            initialized = true;
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Легке затемнення фону
        ctx.fill(0, 0, width, height, 0x550D0607);

        for (Panel panel : PANELS) {
            List<SendlyFeatures.ModuleInfo> modules = SendlyFeatures.getByCategory(panel.category);

            // Шапка колонки
            SendlyFeatures.drawPillPanel(ctx, panel.x, panel.y, PANEL_W, HEADER_H,
                    SendlyFeatures.BG_HEADER, SendlyFeatures.BORDER_GLOW);

            // Маленький червоний індикатор категорії
            ctx.fill(panel.x + 6, panel.y + 7, panel.x + 10, panel.y + 11, SendlyFeatures.ICON_RED);
            ctx.drawTextWithShadow(textRenderer, panel.category, panel.x + 15, panel.y + 5, SendlyFeatures.TEXT_MAIN);

            // Значок згортання (+/-)
            String arrow = panel.expanded ? "-" : "+";
            ctx.drawTextWithShadow(textRenderer, arrow, panel.x + PANEL_W - 11, panel.y + 5, SendlyFeatures.TEXT_MUTED);

            if (!panel.expanded) continue;

            int curY = panel.y + HEADER_H + 2;
            for (int i = 0; i < modules.size(); i++) {
                SendlyFeatures.ModuleInfo mod = modules.get(i);
                boolean enabled = SendlyFeatures.isEnabled(mod.name());
                boolean hovered = mouseX >= panel.x + 1 && mouseX <= panel.x + PANEL_W - 1
                        && mouseY >= curY && mouseY < curY + ROW_H;

                int bg = enabled ? 0xCC2B1416 : (hovered ? SendlyFeatures.BG_HOVER : SendlyFeatures.BG_LIST);
                ctx.fill(panel.x + 2, curY, panel.x + PANEL_W - 2, curY + ROW_H, bg);

                if (enabled) {
                    ctx.fill(panel.x + 2, curY + 2, panel.x + 4, curY + ROW_H - 2, SendlyFeatures.ICON_RED);
                }

                int textColor = enabled ? SendlyFeatures.ICON_RED : SendlyFeatures.TEXT_MAIN;
                ctx.drawTextWithShadow(textRenderer, mod.name(), panel.x + 8, curY + 4, textColor);

                if (!mod.keyLabel().equals("NONE")) {
                    String bind = "[" + mod.keyLabel() + "]";
                    int bw = textRenderer.getWidth(bind);
                    ctx.drawTextWithShadow(textRenderer, bind, panel.x + PANEL_W - bw - 5, curY + 4, SendlyFeatures.TEXT_MUTED);
                }

                curY += ROW_H;
            }

            // Нижній закруглений край колонки
            ctx.fill(panel.x + 3, curY, panel.x + PANEL_W - 3, curY + 2, SendlyFeatures.BG_LIST);
        }

        // Підказка знизу по центру
        String hint = "DELUXE GUI  •  ЛКМ: Вкл/Перетянуть  •  ПКМ: Свернуть";
        int hw = textRenderer.getWidth(hint);
        SendlyFeatures.drawPillPanel(ctx, (width - hw) / 2 - 8, height - 24, hw + 16, 15,
                SendlyFeatures.BG_MAIN, SendlyFeatures.BORDER_GLOW);
        ctx.drawTextWithShadow(textRenderer, hint, (width - hw) / 2, height - 20, SendlyFeatures.TEXT_MUTED);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // Проходимо у зворотному порядку, щоб верхня колонка мала пріоритет
        for (int pIdx = PANELS.size() - 1; pIdx >= 0; pIdx--) {
            Panel panel = PANELS.get(pIdx);

            // Клік по шапці колонки
            if (mouseX >= panel.x && mouseX <= panel.x + PANEL_W
                    && mouseY >= panel.y && mouseY <= panel.y + HEADER_H) {
                if (button == 0) {
                    panel.dragging = true;
                    panel.dragOffsetX = (int) mouseX - panel.x;
                    panel.dragOffsetY = (int) mouseY - panel.y;
                    return true;
                } else if (button == 1) {
                    panel.expanded = !panel.expanded;
                    return true;
                }
            }

            // Клік по модулях усередині колонки
            if (panel.expanded && button == 0) {
                List<SendlyFeatures.ModuleInfo> modules = SendlyFeatures.getByCategory(panel.category);
                int curY = panel.y + HEADER_H + 2;
                for (SendlyFeatures.ModuleInfo mod : modules) {
                    if (mouseX >= panel.x + 1 && mouseX <= panel.x + PANEL_W - 1
                            && mouseY >= curY && mouseY < curY + ROW_H) {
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
            for (Panel panel : PANELS) {
                if (panel.dragging) {
                    panel.x = (int) mouseX - panel.dragOffsetX;
                    panel.y = (int) mouseY - panel.dragOffsetY;
                    return true;
                }
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        for (Panel panel : PANELS) {
            panel.dragging = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(null);
    }
}
