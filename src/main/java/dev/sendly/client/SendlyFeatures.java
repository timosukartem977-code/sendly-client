
package dev.sendly.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.LinkedHashMap;
import java.util.Map;

public final class SendlyFeatures {
    private static final Map<String, Boolean> STATES = new LinkedHashMap<>();

    private static final int PANEL = 0xB8100D18;
    private static final int PANEL_LIGHT = 0xD0181220;
    private static final int PURPLE = 0xFFC58BFF;
    private static final int WHITE = 0xFFF4F0FA;
    private static final int MUTED = 0xFFAAA0B8;
    private static final int LINE = 0xFF59366D;

    private static double oldGamma = -1;
    private static long sessionStart = System.currentTimeMillis();
    private static long lastDurabilityNotice = 0;

    static {
        STATES.put("Watermark", true);
        STATES.put("FPS Counter", true);
        STATES.put("Coordinates", true);
        STATES.put("Session Time", false);
        STATES.put("Keystrokes", true);
        STATES.put("Armor Status", true);
        STATES.put("Potion Status", true);
        STATES.put("Fullbright", false);
        STATES.put("Durability Alerts", false);
    }

    private SendlyFeatures() {}

    public static boolean isEnabled(String id) {
        return STATES.getOrDefault(id, false);
    }

    public static void toggle(String id) {
        boolean next = !isEnabled(id);
        STATES.put(id, next);

        if (id.equals("Fullbright") && !next) {
            restoreGamma();
        }
    }

    public static Map<String, Boolean> states() {
        return STATES;
    }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            if (isEnabled("Fullbright")) {
                if (oldGamma < 0) {
                    oldGamma = client.options.getGamma().getValue();
                }
                client.options.getGamma().setValue(16.0);
            }

            if (isEnabled("Durability Alerts")
                    && System.currentTimeMillis() - lastDurabilityNotice > 15000) {
                for (EquipmentSlot slot : new EquipmentSlot[]{
                        EquipmentSlot.HEAD,
                        EquipmentSlot.CHEST,
                        EquipmentSlot.LEGS,
                        EquipmentSlot.FEET
                }) {
                    ItemStack stack = client.player.getEquippedStack(slot);

                    if (!stack.isEmpty() && stack.isDamageable()
                            && stack.getMaxDamage() - stack.getDamage()
                            <= Math.max(1, stack.getMaxDamage() / 10)) {

                        client.player.sendMessage(
                                Text.literal("SENDLY  •  Low durability: "
                                        + stack.getName().getString())
                                        .formatted(Formatting.LIGHT_PURPLE),
                                true
                        );

                        lastDurabilityNotice = System.currentTimeMillis();
                        break;
                    }
                }
            }

            if (!isEnabled("Fullbright") && oldGamma >= 0) {
                restoreGamma();
            }
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> renderHud(context));
    }

    private static void restoreGamma() {
        MinecraftClient mc = MinecraftClient.getInstance();

        if (oldGamma >= 0) {
            mc.options.getGamma().setValue(oldGamma);
            oldGamma = -1;
        }
    }

    private static void panel(DrawContext ctx, int x, int y, int w, int h) {
        ctx.fill(x, y, x + w, y + h, PANEL);
        ctx.fill(x, y, x + w, y + 1, LINE);
        ctx.fill(x, y, x + 2, y + h, PURPLE);
    }

    private static void text(DrawContext ctx, MinecraftClient mc,
                             String value, int x, int y, int color) {
        ctx.drawTextWithShadow(mc.textRenderer, value, x, y, color);
    }

    private static void renderHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();

        if (mc.player == null || mc.options.hudHidden) return;

        int left = 8;
        int top = 8;
        int screenW = ctx.getScaledWindowWidth();
        int screenH = ctx.getScaledWindowHeight();

        // WATERMARK
        if (isEnabled("Watermark")) {
            String brand = "SENDLY";
            String sub = "CLIENT";

            panel(ctx, left, top, 112, 24);
            text(ctx, mc, "✦", left + 9, top + 8, PURPLE);
            text(ctx, mc, brand, left + 23, top + 8, WHITE);
            text(ctx, mc, sub, left + 68, top + 8, PURPLE);
        }

        int y = top + 32;

        // FPS
        if (isEnabled("FPS Counter")) {
            panel(ctx, left, y, 91, 20);
            text(ctx, mc, "FPS", left + 8, y + 6, PURPLE);
            text(ctx, mc, String.valueOf(mc.getCurrentFps()),
                    left + 43, y + 6, WHITE);
            y += 25;
        }

        // COORDINATES
        if (isEnabled("Coordinates")) {
            String coords = String.format(
                    "X %.1f  Y %.1f  Z %.1f",
                    mc.player.getX(),
                    mc.player.getY(),
                    mc.player.getZ()
            );

            int w = mc.textRenderer.getWidth(coords) + 18;
            panel(ctx, left, y, w, 20);
            text(ctx, mc, coords, left + 8, y + 6, WHITE);
            y += 25;
        }

        // SESSION
        if (isEnabled("Session Time")) {
            long seconds = (System.currentTimeMillis() - sessionStart) / 1000;
            String time = String.format(
                    "%02d:%02d:%02d",
                    seconds / 3600,
                    (seconds / 60) % 60,
                    seconds % 60
            );

            panel(ctx, left, y, 110, 20);
            text(ctx, mc, "SESSION", left + 8, y + 6, PURPLE);
            text(ctx, mc, time, left + 57, y + 6, WHITE);
        }

        // KEYSTROKES
        if (isEnabled("Keystrokes")) {
            int ky = screenH - 65;
            panel(ctx, left, ky, 112, 55);

            String w = mc.options.forwardKey.isPressed() ? "[W]" : " W ";
            String a = mc.options.leftKey.isPressed() ? "[A]" : " A ";
            String s = mc.options.backKey.isPressed() ? "[S]" : " S ";
            String d = mc.options.rightKey.isPressed() ? "[D]" : " D ";

            text(ctx, mc, w, left + 47, ky + 7,
                    mc.options.forwardKey.isPressed() ? PURPLE : WHITE);
            text(ctx, mc, a, left + 22, ky + 25,
                    mc.options.leftKey.isPressed() ? PURPLE : WHITE);
            text(ctx, mc, s, left + 47, ky + 25,
                    mc.options.backKey.isPressed() ? PURPLE : WHITE);
            text(ctx, mc, d, left + 72, ky + 25,
                    mc.options.rightKey.isPressed() ? PURPLE : WHITE);
        }

        // ARMOR STATUS
        if (isEnabled("Armor Status")) {
            int ax = screenW - 118;
            int ay = screenH - 43;

            panel(ctx, ax, ay, 110, 34);

            EquipmentSlot[] slots = {
                    EquipmentSlot.HEAD,
                    EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS,
                    EquipmentSlot.FEET
            };

            String[] labels = {"H", "C", "L", "B"};

            for (int i = 0; i < slots.length; i++) {
                ItemStack stack = mc.player.getEquippedStack(slots[i]);
                String value = "--";
                int color = MUTED;

                if (!stack.isEmpty()) {
                    if (stack.isDamageable()) {
                        int remaining = stack.getMaxDamage() - stack.getDamage();
                        value = String.valueOf(remaining);
                        color = remaining < stack.getMaxDamage() * 0.2
                                ? 0xFFFF7777 : WHITE;
                    } else {
                        value = "OK";
                        color = PURPLE;
                    }
                }

                int px = ax + 8 + i * 26;
                text(ctx, mc, labels[i], px, ay + 6, PURPLE);
                text(ctx, mc, value, px, ay + 19, color);
            }
        }

        // POTION STATUS
        if (isEnabled("Potion Status")
                && !mc.player.getStatusEffects().isEmpty()) {

            int px = screenW - 150;
            int py = 8;
            int count = Math.min(mc.player.getStatusEffects().size(), 6);

            panel(ctx, px, py, 142, 20 + count * 15);
            text(ctx, mc, "ACTIVE EFFECTS", px + 9, py + 6, PURPLE);

            int ey = py + 23;

            for (var effect : mc.player.getStatusEffects()) {
                if (ey > screenH - 15) break;

                String name = effect.getEffectType().value()
                        .getName().getString();

                int seconds = effect.getDuration() / 20;
                String duration = seconds >= 3600
                        ? String.format("%dh", seconds / 3600)
                        : String.format("%dm %02ds", seconds / 60, seconds % 60);

                text(ctx, mc, name, px + 9, ey, WHITE);
                int dw = mc.textRenderer.getWidth(duration);
                text(ctx, mc, duration, px + 133 - dw, ey, MUTED);

                ey += 15;
            }
        }
    }
}
