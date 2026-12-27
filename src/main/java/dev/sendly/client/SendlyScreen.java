package dev.sendly.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class SendlyScreen extends Screen {

    private static final int BG_WINDOW = 0xEE140B0C;
    private static final int SIDEBAR = 0xFF1A0E0F;
    private static final int PANEL = 0xD91F1113;
    private static final int PANEL_HOVER = 0xE62E171A;
    private static final int ACCENT_RED = 0xFFE84A38;
    private static final int ACCENT_DARK = 0xFF6B1E18;
    private static final int WHITE = 0xFFF2ECEC;
    private static final int MUTED = 0xFFA69898;
    private static final int BORDER_GLOW = 0x33FF4D3D;

    private final String[] pages = {
            "HOME", "VISUALS", "HUD", "HELPERS", "SETTINGS"
    };

    private int page = 0;
    private int scroll = 0;

    private static final Module[] VISUALS = {
            new Module("Fullbright", "Максимальна яскравість світу", "WORLD")
    };

    private static final Module[] HUD = {
            new Module("Watermark", "Верхня панель (нік, FPS, координати, пінг)", "HUD"),
            new Module("Hotkeys", "Список активних біндів та функцій", "HUD"),
            new Module("Potion Status", "Таймери активних ефектів зілля", "HUD"),
            new Module("Cooldowns", "Перезарядка перлів, хорусів, сніжків", "HUD"),
            new Module("TargetHUD", "Інформація та HP цілі у правому куті", "HUD")
    };

    private static final Module[] HELPERS = {
            new Module("Durability Alerts", "Сповіщення про низьку міцність броні", "HELPER")
    };

    private static final class Module {
        final String name;
        final String description;
        final String category;

        Module(String name, String description, String category) {
            this.name = name;
            this.description = description;
            this.category = category;
        }
    }

    public SendlyScreen() {
        super(Text.literal("DELUXE HUD MENU"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private void drawText(DrawContext ctx, String value, int x, int y, int color) {
        ctx.drawTextWithShadow(textRenderer, value, x, y, color);
    }
    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);

        int w = 590;
        int h = 370;
        int x = (width - w) / 2;
        int y = (height - h) / 2;

        // Головне заокруглене вікно
        SendlyFeatures.drawPillPanel(ctx, x, y, w, h, BG_WINDOW, BORDER_GLOW);

        // Ліва панель навігації
        SendlyFeatures.drawPillPanel(ctx, x + 6, y + 6, 148, h - 12, SIDEBAR, BORDER_GLOW);

        // Шапка вікна
        SendlyFeatures.drawPillPanel(ctx, x + 6, y + 6, w - 12, 38, PANEL, BORDER_GLOW);

        // Червоний логотип "D"
        SendlyFeatures.drawPillPanel(ctx, x + 16, y + 14, 22, 22, ACCENT_RED, 0);
        drawText(ctx, "D", x + 24, y + 21, WHITE);

        drawText(ctx, "DELUXE", x + 46, y + 17, WHITE);
        drawText(ctx, "STYLE", x + 92, y + 17, ACCENT_RED);
        drawText(ctx, "1.21.4", x + w - 55, y + 21, MUTED);

        drawText(ctx, "NAVIGATION", x + 18, y + 58, MUTED);

        for (int i = 0; i < pages.length; i++) {
            int py = y + 78 + i * 34;
            boolean active = page == i;
            boolean hovered = mouseX >= x + 12 && mouseX <= x + 146
                    && mouseY >= py - 4 && mouseY <= py + 22;

            if (active) {
                SendlyFeatures.drawPillPanel(ctx, x + 12, py - 4, 134, 26, PANEL_HOVER, BORDER_GLOW);
                ctx.fill(x + 15, py + 2, x + 18, py + 16, ACCENT_RED);
            } else if (hovered) {
                SendlyFeatures.drawPillPanel(ctx, x + 12, py - 4, 134, 26, 0x802E171A, 0);
            }

            drawText(ctx, pages[i], x + 26, py + 5, active ? ACCENT_RED : WHITE);
        }

        // Низ бічної панелі
        ctx.fill(x + 16, y + h - 50, x + 142, y + h - 49, BORDER_GLOW);
        drawText(ctx, "SENDLY x DELUXE", x + 18, y + h - 38, ACCENT_RED);
        drawText(ctx, "KEY: RIGHT SHIFT", x + 18, y + h - 23, MUTED);

        // Основна зона контенту
        int cx = x + 172;
        drawText(ctx, pages[page], cx, y + 58, WHITE);
        drawText(ctx, subtitle(), cx, y + 75, MUTED);

        if (page == 0) {
            SendlyFeatures.drawPillPanel(ctx, cx, y + 104, 398, 84, PANEL, BORDER_GLOW);
            drawText(ctx, "DELUXE HUD EDITION", cx + 14, y + 120, ACCENT_RED);
            drawText(ctx, "Єдиний темно-бордовий стиль клієнта.", cx + 14, y + 141, WHITE);
            drawText(ctx, "Усі віджети керуються у вкладці HUD.", cx + 14, y + 159, MUTED);

            SendlyFeatures.drawPillPanel(ctx, cx, y + 200, 398, 86, PANEL, BORDER_GLOW);
            drawText(ctx, "ШВИДКИЙ ДОСТУП", cx + 14, y + 216, ACCENT_RED);
            drawText(ctx, "VISUALS  •  HUD  •  HELPERS", cx + 14, y + 239, WHITE);
            drawText(ctx, "Оберіть категорію зліва для налаштування.", cx + 14, y + 260, MUTED);

        } else if (page == 4) {
            SendlyFeatures.drawPillPanel(ctx, cx, y + 104, 398, 182, PANEL, BORDER_GLOW);
            drawText(ctx, "НАЛАШТУВАННЯ КЛІЄНТА", cx + 14, y + 120, ACCENT_RED);
            drawText(ctx, "Клавіша меню: RIGHT SHIFT", cx + 14, y + 150, WHITE);
            drawText(ctx, "Версія гри: Fabric 1.21.4", cx + 14, y + 174, WHITE);
            drawText(ctx, "Тема оформлення: DELUXE CRIMSON", cx + 14, y + 198, WHITE);
            drawText(ctx, "Усі елементи синхронізовані з HUD.", cx + 14, y + 250, MUTED);

        } else {
            Module[] modules = getModules();
            int cardW = 193;
            int cardH = 66;
            int gapX = 12;
            int gapY = 10;
            int startY = y + 102 - scroll;

            for (int i = 0; i < modules.length; i++) {
                int col = i % 2;
                int row = i / 2;
                int px = cx + col * (cardW + gapX);
                int py = startY + row * (cardH + gapY);

                if (py < y + 92 || py + cardH > y + h - 14) continue;

                boolean enabled = SendlyFeatures.isEnabled(modules[i].name);
                boolean hovered = mouseX >= px && mouseX <= px + cardW
                        && mouseY >= py && mouseY <= py + cardH;

                SendlyFeatures.drawPillPanel(ctx, px, py, cardW, cardH,
                        hovered ? PANEL_HOVER : PANEL, enabled ? ACCENT_RED : BORDER_GLOW);

                drawText(ctx, modules[i].name, px + 10, py + 10, WHITE);
                drawText(ctx, modules[i].description, px + 10, py + 27, MUTED);

                // Перемикач ON / OFF
                int sx = px + cardW - 42;
                int sy = py + 46;
                SendlyFeatures.drawPillPanel(ctx, sx, sy, 32, 13,
                        enabled ? ACCENT_DARK : 0xFF26181A, 0);

                int knobX = enabled ? sx + 20 : sx + 3;
                ctx.fill(knobX, sy + 2, knobX + 9, sy + 11, enabled ? ACCENT_RED : MUTED);

                drawText(ctx, enabled ? "ON" : "OFF", px + 10, py + 48,
                        enabled ? ACCENT_RED : MUTED);
            }

            drawText(ctx, "НАТИСНІТЬ НА КАРТКУ, ЩОБ УВІМКНУТИ / ВИМКНУТИ", cx, y + h - 18, MUTED);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }
    private String subtitle() {
        return switch (page) {
            case 1 -> "Візуальні модифікації";
            case 2 -> "Керування елементами HUD";
            case 3 -> "Корисні помічники";
            case 4 -> "Конфігурація інтерфейсу";
            default -> "Головна панель клієнта";
        };
    }

    private Module[] getModules() {
        return switch (page) {
            case 1 -> VISUALS;
            case 2 -> HUD;
            case 3 -> HELPERS;
            default -> new Module[0];
        };
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        int x = (width - 590) / 2;
        int y = (height - 370) / 2;

        for (int i = 0; i < pages.length; i++) {
            int py = y + 78 + i * 34;
            if (mouseX >= x + 12 && mouseX <= x + 146
                    && mouseY >= py - 4 && mouseY <= py + 22) {
                page = i;
                scroll = 0;
                return true;
            }
        }

        if (page >= 1 && page <= 3) {
            Module[] modules = getModules();
            int cx = x + 172;
            int startY = y + 102 - scroll;

            for (int i = 0; i < modules.length; i++) {
                int px = cx + (i % 2) * 205;
                int py = startY + (i / 2) * 76;

                if (mouseX >= px && mouseX <= px + 193
                        && mouseY >= py && mouseY <= py + 66) {
                    SendlyFeatures.toggle(modules[i].name);
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (page >= 1 && page <= 3) {
            scroll = Math.max(0, Math.min(100, scroll - (int) (verticalAmount * 24)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(null);
    }
}
