
package dev.sendly.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class SendlyScreen extends Screen {

    private static final int BG = 0xF2090A10;
    private static final int SIDEBAR = 0xFF0E0D16;
    private static final int PANEL = 0xFF171421;
    private static final int PANEL_HOVER = 0xFF211A30;
    private static final int PURPLE = 0xFFC58BFF;
    private static final int WHITE = 0xFFF5F0FA;
    private static final int MUTED = 0xFF93899F;
    private static final int LINE = 0xFF30243D;

    private final String[] pages = {
            "HOME", "VISUALS", "HUD", "HELPERS", "SETTINGS"
    };

    private int page = 0;
    private int scroll = 0;

    private static final Module[] VISUALS = {
            new Module("Fullbright", "Brighten the entire world", "WORLD")
    };

    private static final Module[] HUD = {
            new Module("Watermark", "SENDLY client branding", "HUD"),
            new Module("FPS Counter", "Display current FPS", "HUD"),
            new Module("Coordinates", "Show player coordinates", "HUD"),
            new Module("Session Time", "Track your session time", "HUD"),
            new Module("Keystrokes", "Show pressed movement keys", "HUD"),
            new Module("Armor Status", "Display armor durability", "HUD"),
            new Module("Potion Status", "Show active effects", "HUD")
    };

    private static final Module[] HELPERS = {
            new Module("Durability Alerts", "Warn about low durability", "HELPER")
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
        super(Text.literal("SENDLY CLIENT"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private void drawText(DrawContext ctx, String value,
                          int x, int y, int color) {
        ctx.drawTextWithShadow(textRenderer, value, x, y, color);
    }

    private void drawPanel(DrawContext ctx, int x, int y,
                           int w, int h) {
        ctx.fill(x, y, x + w, y + h, PANEL);
        ctx.fill(x, y, x + w, y + 1, LINE);
    }

    @Override
    public void render(DrawContext ctx, int mouseX,
                       int mouseY, float delta) {

        renderBackground(ctx, mouseX, mouseY, delta);

        int w = 590;
        int h = 370;
        int x = (width - w) / 2;
        int y = (height - h) / 2;

        // Main window
        ctx.fill(x, y, x + w, y + h, BG);

        // Sidebar
        ctx.fill(x, y, x + 155, y + h, SIDEBAR);

        // Header
        ctx.fill(x, y, x + w, y + 43, PANEL);
        ctx.fill(x, y + 42, x + w, y + 43, LINE);

        // Logo
        ctx.fill(x + 16, y + 12, x + 35, y + 31, PURPLE);
        drawText(ctx, "S", x + 22, y + 17, BG);

        drawText(ctx, "SENDLY", x + 43, y + 15, WHITE);
        drawText(ctx, "CLIENT", x + 101, y + 15, PURPLE);

        drawText(ctx, "1.21.4", x + w - 85, y + 17, MUTED);

        // Sidebar title
        drawText(ctx, "NAVIGATION", x + 17, y + 58, MUTED);

        for (int i = 0; i < pages.length; i++) {
            int py = y + 78 + i * 36;
            boolean active = page == i;
            boolean hovered = mouseX >= x + 9 && mouseX <= x + 145
                    && mouseY >= py - 5 && mouseY <= py + 23;

            if (active) {
                ctx.fill(x + 9, py - 5, x + 145, py + 23,
                        0xFF281D38);
                ctx.fill(x + 9, py - 5, x + 12, py + 23, PURPLE);
            } else if (hovered) {
                ctx.fill(x + 9, py - 5, x + 145, py + 23,
                        PANEL_HOVER);
            }

            drawText(ctx, pages[i], x + 23, py + 4,
                    active ? PURPLE : WHITE);
        }

        // Sidebar footer
        ctx.fill(x + 15, y + h - 52, x + 140, y + h - 51, LINE);
        drawText(ctx, "SENDLY BETA", x + 17, y + h - 40, PURPLE);
        drawText(ctx, "RIGHT SHIFT", x + 17, y + h - 24, MUTED);

        // Main content
        int cx = x + 177;

        drawText(ctx, pages[page], cx, y + 59, WHITE);
        drawText(ctx, subtitle(), cx, y + 77, MUTED);

        if (page == 0) {
            drawPanel(ctx, cx, y + 108, 390, 83);

            drawText(ctx, "WELCOME TO SENDLY", cx + 14,
                    y + 124, PURPLE);

            drawText(ctx, "Your client. Your style.",
                    cx + 14, y + 145, WHITE);

            drawText(ctx, "Customize your experience.",
                    cx + 14, y + 163, MUTED);

            drawPanel(ctx, cx, y + 204, 390, 87);

            drawText(ctx, "QUICK ACCESS", cx + 14,
                    y + 220, PURPLE);

            drawText(ctx, "VISUALS  /  HUD  /  HELPERS",
                    cx + 14, y + 244, WHITE);

            drawText(ctx, "Select a category to get started.",
                    cx + 14, y + 266, MUTED);

        } else if (page == 4) {

            drawPanel(ctx, cx, y + 108, 390, 183);

            drawText(ctx, "CLIENT SETTINGS", cx + 14,
                    y + 124, PURPLE);

            drawText(ctx, "Menu key: RIGHT SHIFT",
                    cx + 14, y + 154, WHITE);

            drawText(ctx, "Minecraft: 1.21.4",
                    cx + 14, y + 178, WHITE);

            drawText(ctx, "Theme: DARK PURPLE",
                    cx + 14, y + 202, WHITE);

            drawText(ctx, "More settings coming soon.",
                    cx + 14, y + 253, MUTED);

        } else {
            Module[] modules = getModules();

            int cardW = 188;
            int cardH = 67;
            int gapX = 11;
            int gapY = 10;

            int startY = y + 105 - scroll;

            for (int i = 0; i < modules.length; i++) {
                int col = i % 2;
                int row = i / 2;

                int px = cx + col * (cardW + gapX);
                int py = startY + row * (cardH + gapY);

                if (py < y + 94 || py + cardH > y + h - 12) {
                    continue;
                }

                boolean enabled =
                        SendlyFeatures.isEnabled(modules[i].name);

                boolean hovered =
                        mouseX >= px && mouseX <= px + cardW
                        && mouseY >= py && mouseY <= py + cardH;

                ctx.fill(px, py, px + cardW, py + cardH,
                        hovered ? PANEL_HOVER : PANEL);

                ctx.fill(px, py, px + cardW, py + 1, LINE);

                drawText(ctx, modules[i].name,
                        px + 10, py + 10, WHITE);

                drawText(ctx, modules[i].description,
                        px + 10, py + 28, MUTED);

                // Toggle
                int sx = px + cardW - 42;
                int sy = py + 47;

                ctx.fill(sx, sy, sx + 32, sy + 14,
                        enabled ? 0xFF563477 : 0xFF34303C);

                int knobX = enabled ? sx + 20 : sx + 3;

                ctx.fill(knobX, sy + 3, knobX + 9,
                        sy + 11, enabled ? PURPLE : MUTED);

                drawText(ctx, enabled ? "ON" : "OFF",
                        px + 10, py + 49,
                        enabled ? PURPLE : MUTED);
            }

            drawText(ctx, "CLICK TO TOGGLE MODULES",
                    cx, y + h - 17, MUTED);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    private String subtitle() {
        return switch (page) {
            case 1 -> "Visual modifications";
            case 2 -> "Customize your HUD";
            case 3 -> "Useful client helpers";
            case 4 -> "Client configuration";
            default -> "Welcome to your workspace";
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
    public boolean mouseClicked(double mouseX,
                                double mouseY, int button) {

        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        int x = (width - 590) / 2;
        int y = (height - 370) / 2;

        // Navigation
        for (int i = 0; i < pages.length; i++) {
            int py = y + 78 + i * 36;

            if (mouseX >= x + 9 && mouseX <= x + 145
                    && mouseY >= py - 5 && mouseY <= py + 23) {

                page = i;
                scroll = 0;
                return true;
            }
        }

        // Module toggles
        if (page >= 1 && page <= 3) {
            Module[] modules = getModules();

            int cx = x + 177;
            int startY = y + 105 - scroll;

            for (int i = 0; i < modules.length; i++) {
                int px = cx + (i % 2) * 199;
                int py = startY + (i / 2) * 77;

                if (mouseX >= px && mouseX <= px + 188
                        && mouseY >= py && mouseY <= py + 67) {

                    SendlyFeatures.toggle(modules[i].name);
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY,
                                 double horizontalAmount,
                                 double verticalAmount) {

        if (page >= 1 && page <= 3) {
            scroll = Math.max(0,
                    Math.min(100, scroll - (int) (verticalAmount * 24)));
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY,
                horizontalAmount, verticalAmount);
    }

    @Override
    public void close() {
        if (client != null) {
            client.setScreen(null);
        }
    }
}
