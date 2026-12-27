package dev.sendly.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

public final class SendlyScreen extends Screen {
    private final String[] categories = {"Player", "Visuals", "HUD", "Misc"};
    private int selectedTab = 2; // Відкриваємо одразу вкладку HUD

    public SendlyScreen() {
        super(Text.literal("SENDLY MENU"));
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x660B0506);

        int winW = 360;
        int winH = 230;
        int x = (width - winW) / 2;
        int y = (height - winH) / 2;

        // Головна рамка вікна
        SendlyFeatures.drawCard(ctx, x, y, winW, winH, SendlyFeatures.BG_DARK, SendlyFeatures.BORDER_SUBTLE);

        // Верхня панель заголовка
        SendlyFeatures.drawCard(ctx, x + 8, y + 8, winW - 16, 26, SendlyFeatures.BG_CARD, SendlyFeatures.BORDER_SUBTLE);
        SendlyFeatures.drawCard(ctx, x + 14, y + 13, 16, 16, SendlyFeatures.ACCENT_RED, 0);
        ctx.drawTextWithShadow(textRenderer, "S", x + 19, y + 17, SendlyFeatures.TEXT_MAIN);
        ctx.drawTextWithShadow(textRenderer, "SENDLY", x + 36, y + 17, SendlyFeatures.TEXT_MAIN);
        ctx.drawTextWithShadow(textRenderer, "PVP HUD", x + 76, y + 17, SendlyFeatures.ACCENT_RED);

        String ver = "1.21.4";
        ctx.drawTextWithShadow(textRenderer, ver, x + winW - textRenderer.getWidth(ver) - 16, y + 17, SendlyFeatures.TEXT_MUTED);

        // Ліва колонка вкладок
        int navX = x + 8;
        int navY = y + 40;
        int navW = 86;
        SendlyFeatures.drawCard(ctx, navX, navY, navW, winH - 48, SendlyFeatures.BG_CARD, SendlyFeatures.BORDER_SUBTLE);

        for (int i = 0; i < categories.length; i++) {
            int tabY = navY + 8 + i * 24;
            boolean active = (i == selectedTab);
            boolean hov = mouseX >= navX + 5 && mouseX <= navX + navW - 5 && mouseY >= tabY && mouseY <= tabY + 20;

            if (active) {
                SendlyFeatures.drawCard(ctx, navX + 5, tabY, navW - 10, 20, SendlyFeatures.BG_ELEVATED, SendlyFeatures.ACCENT_RED);
            } else if (hov) {
                SendlyFeatures.drawCard(ctx, navX + 5, tabY, navW - 10, 20, SendlyFeatures.BG_ELEVATED, 0);
            }
            ctx.drawTextWithShadow(textRenderer, categories[i], navX + 13, tabY + 6,
                    active ? SendlyFeatures.ACCENT_RED : SendlyFeatures.TEXT_MAIN);
        }

        // Права зона: сітка карток модулів 2x4
        int gridX = navX + navW + 8;
        int gridY = navY;
        int gridW = winW - navW - 24;
        SendlyFeatures.drawCard(ctx, gridX, gridY, gridW, winH - 48, SendlyFeatures.BG_CARD, SendlyFeatures.BORDER_SUBTLE);

        List<SendlyFeatures.ModuleInfo> list = SendlyFeatures.getByCategory(categories[selectedTab]);
        int cardW = (gridW - 22) / 2;
        int cardH = 34;

        for (int i = 0; i < list.size(); i++) {
            SendlyFeatures.ModuleInfo mod = list.get(i);
            int col = i % 2;
            int row = i / 2;
            int cx = gridX + 8 + col * (cardW + 6);
            int cy = gridY + 8 + row * (cardH + 6);

            boolean enabled = SendlyFeatures.isEnabled(mod.name());
            boolean hov = mouseX >= cx && mouseX <= cx + cardW && mouseY >= cy && mouseY <= cy + cardH;

            SendlyFeatures.drawCard(ctx, cx, cy, cardW, cardH,
                    hov ? SendlyFeatures.BG_ELEVATED : SendlyFeatures.BG_DARK,
                    enabled ? SendlyFeatures.ACCENT_RED : SendlyFeatures.BORDER_SUBTLE);

            ctx.drawTextWithShadow(textRenderer, mod.name(), cx + 8, cy + 7, SendlyFeatures.TEXT_MAIN);

            String sub = mod.keyLabel().equals("NONE") ? "HUD Widget" : "Bind: " + mod.keyLabel();
            ctx.drawTextWithShadow(textRenderer, sub, cx + 8, cy + 19, SendlyFeatures.TEXT_MUTED);

            // Тумблер справа
            int swX = cx + cardW - 28;
            int swY = cy + 11;
            SendlyFeatures.drawCard(ctx, swX, swY, 22, 11,
                    enabled ? SendlyFeatures.ACCENT_DARK : 0xFF28181A, 0);
            int dotX = enabled ? swX + 12 : swX + 2;
            ctx.fill(dotX, swY + 2, dotX + 8, swY + 9, enabled ? SendlyFeatures.ACCENT_RED : SendlyFeatures.TEXT_MUTED);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        int winW = 360, winH = 230;
        int x = (width - winW) / 2, y = (height - winH) / 2;
        int navX = x + 8, navY = y + 40, navW = 86;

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
        int cardH = 34;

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

