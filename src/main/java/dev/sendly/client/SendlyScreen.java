package dev.sendly.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class SendlyScreen extends Screen {
    private static final int BG = 0xF20A0D11;
    private static final int SIDEBAR = 0xFF10151A;
    private static final int PANEL = 0xFF151C22;
    private static final int PANEL_HOVER = 0xFF1C262D;
    private static final int LINE = 0xFF29343C;
    private static final int GREEN = 0xFF91E66A;
    private static final int WHITE = 0xFFF1F5F2;
    private static final int MUTED = 0xFF89969F;

    private final String[] pages = {"HOME", "VISUALS", "HUD", "HELPERS", "SETTINGS"};
    private int page = 0;
    private int scroll = 0;

    private static final Module[] VISUALS = {
        new Module("Player ESP", "Highlight players around you", "PLAYERS"),
        new Module("Tracers", "Draw lines toward player positions", "PLAYERS"),
        new Module("Name Tags", "Show clear player name labels", "PLAYERS"),
        new Module("Chams", "Custom player model shading", "PLAYERS"),
        new Module("Item ESP", "Highlight dropped items", "WORLD"),
        new Module("Mob ESP", "Highlight nearby creatures", "WORLD"),
        new Module("Storage ESP", "Mark chests and storage blocks", "WORLD"),
        new Module("Fullbright", "Increase world brightness", "WORLD")
    };
    private static final Module[] HUD = {
        new Module("Watermark", "Show SENDLY branding on screen", "OVERLAY"),
        new Module("FPS Counter", "Display current frame rate", "OVERLAY"),
        new Module("Coordinates", "Show your current coordinates", "OVERLAY"),
        new Module("Keystrokes", "Display movement key presses", "OVERLAY"),
        new Module("Armor Status", "Show equipped armor durability", "STATUS"),
        new Module("Potion Status", "Show active potion effects", "STATUS"),
        new Module("Target HUD", "Compact target information panel", "STATUS"),
        new Module("Crosshair", "Customize the center crosshair", "OVERLAY")
    };
    private static final Module[] HELPERS = {
        new Module("SpookyTime-style Panel", "A compact helper dashboard concept", "HELPERS"),
        new Module("Auto Tool", "Select a suitable tool for the block", "UTILITY"),
        new Module("Inventory Helper", "Quick inventory information", "UTILITY"),
        new Module("Totem Counter", "Display carried totem count", "STATUS"),
        new Module("Durability Alerts", "Warn when gear is wearing down", "ALERTS"),
        new Module("Item Alerts", "Show selected item pickup notices", "ALERTS"),
        new Module("Sound Alerts", "Toggle interface notification sounds", "ALERTS"),
        new Module("Waypoint List", "Keep a compact list of locations", "UTILITY")
    };

    private static final class Module {
        final String name, description, group;
        boolean enabled;
        Module(String name, String description, String group) {
            this.name = name; this.description = description; this.group = group;
        }
    }

    public SendlyScreen() { super(Text.literal("SENDLY CLIENT")); }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        int w = 590, h = 370;
        int x = (width - w) / 2, y = (height - h) / 2;

        ctx.fill(x, y, x + w, y + h, BG);
        ctx.fill(x, y, x + 158, y + h, SIDEBAR);
        ctx.fill(x, y, x + w, y + 42, PANEL);
        ctx.fill(x, y + 41, x + w, y + 42, LINE);

        ctx.fill(x + 15, y + 12, x + 33, y + 30, GREEN);
        ctx.drawText(textRenderer, "S", x + 20, y + 17, 0xFF0A0D11, false);
        ctx.drawTextWithShadow(textRenderer, "SENDLY", x + 41, y + 15, WHITE);
        ctx.drawTextWithShadow(textRenderer, "CLIENT", x + 98, y + 15, MUTED);
        ctx.drawTextWithShadow(textRenderer, "1.21.4  /  FABRIC", x + w - 117, y + 17, MUTED);

        ctx.drawTextWithShadow(textRenderer, "WORKSPACE", x + 17, y + 59, MUTED);
        for (int i = 0; i < pages.length; i++) {
            int ty = y + 78 + i * 34;
            boolean active = page == i;
            if (active) {
                ctx.fill(x + 9, ty - 5, x + 148, ty + 21, 0xFF202D25);
                ctx.fill(x + 9, ty - 5, x + 12, ty + 21, GREEN);
            }
            ctx.drawTextWithShadow(textRenderer, pages[i], x + 23, ty + 3, active ? GREEN : MUTED);
        }
        ctx.fill(x + 16, y + h - 54, x + 142, y + h - 53, LINE);
        ctx.drawTextWithShadow(textRenderer, "SENDLY BETA", x + 17, y + h - 41, GREEN);
        ctx.drawTextWithShadow(textRenderer, "Right Shift to toggle", x + 17, y + h - 26, MUTED);

        int cx = x + 178;
        ctx.drawTextWithShadow(textRenderer, pages[page], cx, y + 59, WHITE);
        ctx.drawTextWithShadow(textRenderer, subtitle(), cx, y + 76, MUTED);

        if (page == 0) {
            panel(ctx, cx, y + 108, x + w - 18, y + 190);
            ctx.drawTextWithShadow(textRenderer, "WELCOME BACK", cx + 14, y + 122, GREEN);
            ctx.drawTextWithShadow(textRenderer, "Your client workspace is ready.", cx + 14, y + 143, WHITE);
            ctx.drawTextWithShadow(textRenderer, "Choose a section from the left navigation.", cx + 14, y + 161, MUTED);
            panel(ctx, cx, y + 205, x + w - 18, y + 291);
            ctx.drawTextWithShadow(textRenderer, "QUICK ACCESS", cx + 14, y + 219, GREEN);
            ctx.drawTextWithShadow(textRenderer, "VISUALS   •   HUD   •   HELPERS   •   SETTINGS", cx + 14, y + 243, WHITE);
            ctx.drawTextWithShadow(textRenderer, "Module switches are interface previews in this build.", cx + 14, y + 264, MUTED);
        } else if (page == 4) {
            panel(ctx, cx, y + 108, x + w - 18, y + 291);
            ctx.drawTextWithShadow(textRenderer, "CLIENT SETTINGS", cx + 14, y + 123, GREEN);
            ctx.drawTextWithShadow(textRenderer, "Menu key: RIGHT SHIFT", cx + 14, y + 151, WHITE);
            ctx.drawTextWithShadow(textRenderer, "Theme: Dark / Green", cx + 14, y + 174, WHITE);
            ctx.drawTextWithShadow(textRenderer, "Minecraft: 1.21.4", cx + 14, y + 197, WHITE);
            ctx.drawTextWithShadow(textRenderer, "More settings will be added in later builds.", cx + 14, y + 235, MUTED);
        } else {
            Module[] modules = page == 1 ? VISUALS : page == 2 ? HUD : HELPERS;
            int cardW = 190, cardH = 65, gapX = 10, gapY = 9;
            int startY = y + 105 - scroll;
            for (int i = 0; i < modules.length; i++) {
                int col = i % 2, row = i / 2;
                int px = cx + col * (cardW + gapX);
                int py = startY + row * (cardH + gapY);
                if (py < y + 94 || py + cardH > y + h - 12) continue;
                panel(ctx, px, py, px + cardW, py + cardH);
                ctx.drawTextWithShadow(textRenderer, modules[i].name, px + 10, py + 10, WHITE);
                ctx.drawTextWithShadow(textRenderer, modules[i].description, px + 10, py + 27, MUTED);
                int sx = px + cardW - 42, sy = py + 45;
                ctx.fill(sx, sy, sx + 31, sy + 14, modules[i].enabled ? 0xFF385B32 : 0xFF303A41);
                ctx.fill(sx + (modules[i].enabled ? 19 : 3), sy + 3, sx + (modules[i].enabled ? 28 : 12), sy + 12,
                        modules[i].enabled ? GREEN : 0xFF9AA5AC);
                ctx.drawTextWithShadow(textRenderer, modules[i].enabled ? "ON" : "OFF",
                        px + 10, py + 47, modules[i].enabled ? GREEN : MUTED);
            }
            ctx.drawTextWithShadow(textRenderer, "CLICK A CARD TO TOGGLE  •  SCROLL FOR MORE",
                    cx, y + h - 17, MUTED);
        }
        super.render(ctx, mouseX, mouseY, delta);
    }

    private String subtitle() {
        return switch (page) {
            case 1 -> "Player and world visual modules";
            case 2 -> "Useful on-screen information";
            case 3 -> "Small quality-of-life helpers";
            case 4 -> "Interface and client preferences";
            default -> "A clean space for your setup";
        };
    }

    private void panel(DrawContext ctx, int x1, int y1, int x2, int y2) {
        ctx.fill(x1, y1, x2, y2, PANEL);
        ctx.fill(x1, y1, x2, y1 + 1, LINE);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int x = (width - 590) / 2, y = (height - 370) / 2;
        for (int i = 0; i < pages.length; i++) {
            int top = y + 73 + i * 34;
            if (mouseX >= x + 9 && mouseX <= x + 148 && mouseY >= top && mouseY <= top + 26) {
                page = i; scroll = 0; return true;
            }
        }
        if (page >= 1 && page <= 3) {
            Module[] modules = page == 1 ? VISUALS : page == 2 ? HUD : HELPERS;
            int cx = x + 178, startY = y + 105 - scroll;
            for (int i = 0; i < modules.length; i++) {
                int px = cx + (i % 2) * 200;
                int py = startY + (i / 2) * 74;
                if (mouseX >= px && mouseX <= px + 190 && mouseY >= py && mouseY <= py + 65) {
                    modules[i].enabled = !modules[i].enabled; return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (page >= 1 && page <= 3) {
            scroll = Math.max(0, Math.min(40, scroll - (int)(verticalAmount * 24)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override public void close() { if (client != null) client.setScreen(null); }
}
