package dev.sendly.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

public final class SendlyScreen extends Screen {
    private final String[] categories = {"Player", "Visuals", "HUD", "Misc"};
    private int selectedTab = 2;

    public SendlyScreen() {
        super(Text.literal("DELUXE CLICKGUI"));
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x660A0405);

        int winW = 370;
        int winH = 236;
        int x = (width - winW) / 2;
        int y = (height - winH) / 2;

        // Гладке головне вікно з радіусом 8px
        SendlyFeatures.drawSmoothCard(ctx, x, y, winW, winH, 8.0f, SendlyFeatures.BG_DARK, SendlyFeatures.BORDER_SUBTLE);

        // Верхня шапка
        SendlyFeatures.drawSmoothCard(ctx, x + 8, y + 8, winW - 16, 26, 6.0f, SendlyFeatures.BG_CARD, SendlyFeatures.BORDER_SUBTLE);
        SendlyFeatures.drawSmoothCard(ctx, x + 14, y + 13, 16, 16, 4.0f, SendlyFeatures.ACCENT_RED, 0);
        ctx.drawTextWithShadow(textRenderer, "D", x + 19, y + 17, SendlyFeatures.TEXT_MAIN);
        ctx.drawTextWithShadow(textRenderer, "DELUXE", x + 36, y + 17, SendlyFeatures.TEXT_MAIN);
        ctx.drawTextWithShadow(textRenderer, "CLIENT", x + 76, y + 17, SendlyFeatures.ACCENT_RED);

        String ver = "1.21.4";
        ctx.drawTextWithShadow(textRenderer, ver, x + winW - textRenderer.getWidth(ver) - 16, y + 17, SendlyFeatures.TEXT_MUTED);

        // Ліва панель вкладок
        int navX = x + 8;
        int navY = y + 40;
        int navW = 88;
        SendlyFeatures.drawSmoothCard(ctx, navX, navY, navW, winH - 48, 6.0f, SendlyFeatures.BG_CARD, SendlyFeatures.BORDER_SUBTLE);

        for (int i = 0; i < categories.length; i++) {
            int tabY = navY + 8 + i * 24;
            boolean active = (i == selectedTab);
            boolean hov = mouseX >= navX + 5 && mouseX <= navX + navW - 5 && mouseY >= tabY && mouseY <= tabY + 20;

            if (active) {
                SendlyFeatures.drawSmoothCard(ctx, navX + 5, tabY, navW - 10, 20, 5.0f, SendlyFeatures.BG_ELEVATED, SendlyFeatures.ACCENT_RED);
            } else if (hov) {
                SendlyFeatures.drawSmoothCard(ctx, navX + 5, tabY, navW - 10, 20, 5.0f, SendlyFeatures.BG_ELEVATED, 0);
            }
            ctx.drawTextWithShadow(textRenderer, categories[i], navX + 13, tabY + 6,
                    active ? SendlyFeatures.ACCENT_RED : SendlyFeatures.TEXT_MAIN);
        }

        // Права зона карток
        int gridX = navX + navW + 8;
        int gridY = navY;
        int gridW = winW - navW - 24;
        SendlyFeatures.drawSmoothCard(ctx, gridX, gridY, gridW, winH - 48, 6.0f, SendlyFeatures.BG_CARD, SendlyFeatures.BORDER_SUBTLE);

        List<SendlyFeatures.ModuleInfo> list = SendlyFeatures.getByCategory(categories[selectedTab]);
        int cardW = (gridW - 22) / 2;
        int cardH = 35;

        for (int i = 0; i < list.size(); i++) {
            SendlyFeatures.ModuleInfo mod = list.get(i);
            int col = i % 2;
            int row = i / 2;
            int cx = gridX + 8 + col * (cardW + 6);
            int cy = gridY + 8 + row * (cardH + 6);

            boolean enabled = SendlyFeatures.isEnabled(mod.name());
            boolean hov = mouseX >= cx && mouseX <= cx + cardW && mouseY >= cy && mouseY <= cy + cardH;

            SendlyFeatures.drawSmoothCard(ctx, cx, cy, cardW, cardH, 5.0f,
                    hov ? SendlyFeatures.BG_ELEVATED : SendlyFeatures.BG_DARK,
                    enabled ? SendlyFeatures.ACCENT_RED : SendlyFeatures.BORDER_SUBTLE);

            ctx.drawTextWithShadow(textRenderer, mod.name(), cx + 8, cy + 7, SendlyFeatures.TEXT_MAIN);

            String sub = mod.keyLabel().equals("NONE") ? "HUD Element" : "Key: " + mod.keyLabel();
            ctx.drawTextWithShadow(textRenderer, sub, cx + 8, cy + 19, SendlyFeatures.TEXT_MUTED);

            // Гладкий тумблер-пігулка
            int swX = cx + cardW - 28;
            int swY = cy + 12;
            SendlyFeatures.drawSmoothCard(ctx, swX, swY, 22, 11, 5.5f,
                    enabled ? SendlyFeatures.ACCENT_DARK : 0xFF28181A, 0);
            float dotX = enabled ? swX + 12.5f : swX + 1.5f;
            SendlyFeatures.drawRoundedPolygon(ctx, dotX, swY + 1.5f, 8.0f, 8.0f, 4.0f,
                    enabled ? SendlyFeatures.ACCENT_RED : SendlyFeatures.TEXT_MUTED);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        int winW = 370, winH = 236;
        int x = (width - winW) / 2, y = (height - winH) / 2;
        int navX = x + 8, navY = y + 40, navW = 88;

        for (int i = 0; i < categories.length; i++) {
            int tabY = navY + 8 + i * 24;
            if (mouseX >= navX + 5 && mouseX <= navX + navW - 5 && mouseY >= tabY && mouseY <= tabY + 20) {
                selectedTab = i;
                return true;
            }
        }

        int gridX = navX + navW + 8;
        int gridW = winW - navW - 24;
        int cardW = (gridW - 22) / 2;
        int cardH = 35;

        List<SendlyFeatures.ModuleInfo> list = SendlyFeatures.getByCategory(categories[selectedTab]);
        for (int i = 0; i < list.size(); i++) {
            int cx = gridX + 8 + (i % 2) * (cardW + 6);
            int cy = navY + 8 + (i / 2) * (cardH + 6);
            if (mouseX >= cx && mouseX <= cx + cardW && mouseY >= cy && mouseY <= cy + cardH) {
                SendlyFeatures.toggle(list.get(i).name());
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(null);
    }
}
