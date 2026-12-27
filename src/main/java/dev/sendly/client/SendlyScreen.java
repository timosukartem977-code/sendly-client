package dev.sendly.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class SendlyScreen extends Screen {

    // Перемикачі модулів. Їх можна читати з SendlyFeatures
    public static boolean showFps    = true;
    public static boolean showCoords = true;
    public static boolean showTime   = true;
    public static boolean showPing   = true;

    private static final String[] NAMES = {"FPS", "Coordinates", "Time", "Ping"};

    private static final int RED   = 0xFFE53935;
    private static final int GRAY  = 0xFF8A8A8A;
    private static final int PANEL = 0xDD101014;
    private static final int ROW   = 0xFF1B1B20;
    private static final int ROW_H = 20;
    private static final int W     = 170;
    private static final int PAD   = 8;
    private static final int TITLE_H = 26;

    public SendlyScreen() {
        super(Text.literal("Sendly"));
    }

    private static boolean get(int i) {
        return switch (i) {
            case 0 -> showFps;
            case 1 -> showCoords;
            case 2 -> showTime;
            default -> showPing;
        };
    }

    private static void toggle(int i) {
        switch (i) {
            case 0 -> showFps = !showFps;
            case 1 -> showCoords = !showCoords;
            case 2 -> showTime = !showTime;
            default -> showPing = !showPing;
        }
    }

    private int left()   { return (width - W) / 2; }
    private int panelH() { return TITLE_H + NAMES.length * (ROW_H + 4) + PAD; }
    private int top()    { return (height - panelH()) / 2; }
    private int rowY(int i) { return top() + TITLE_H + i * (ROW_H + 4); }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // затемнення фону
        ctx.fill(0, 0, width, height, 0x88000000);

        int x = left(), y = top();

        // панель і акцентна смужка зверху
        ctx.fill(x, y, x + W, y + panelH(), PANEL);
        ctx.fill(x, y, x + W, y + 2, RED);

        // заголовок
        ctx.drawTextWithShadow(textRenderer, "Sendly", x + PAD, y + 9, RED);

        // рядки модулів
        for (int i = 0; i < NAMES.length; i++) {
            int ry = rowY(i);
            boolean hover = mouseX >= x + PAD && mouseX <= x + W - PAD
                    && mouseY >= ry && mouseY < ry + ROW_H;
            boolean on = get(i);

            ctx.fill(x + PAD, ry, x + W - PAD, ry + ROW_H, hover ? 0xFF26262D : ROW);
            if (on) ctx.fill(x + PAD, ry, x + PAD + 2, ry + ROW_H, RED);

            ctx.drawTextWithShadow
