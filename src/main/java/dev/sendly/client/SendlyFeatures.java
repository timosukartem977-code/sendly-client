package dev.sendly.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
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

    public static final int BG_MAIN = 0xD91A0E0F;
    public static final int BG_LIST = 0x99140B0C;
    public static final int BG_HOVER = 0xCC281416;
    public static final int BORDER_GLOW = 0x33FF4D3D;
    public static final int ICON_RED = 0xFFE84A38;
    public static final int ACCENT_DARK = 0xFF7A1F18;
    public static final int TEXT_MAIN = 0xFFF2ECEC;
    public static final int TEXT_MUTED = 0xFFA69898;

    private static double oldGamma = -1;
    private static long lastDurabilityNotice = 0;

    static {
        STATES.put("Watermark", true);
        STATES.put("Hotkeys", true);
        STATES.put("Potion Status", true);
        STATES.put("Cooldowns", true);
        STATES.put("TargetHUD", true);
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
                                Text.literal("DELUXE  •  Низкая прочность: "
                                        + stack.getName().getString())
                                        .formatted(Formatting.RED),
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
    }

    private static void restoreGamma() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (oldGamma >= 0) {
            mc.options.getGamma().setValue(oldGamma);
            oldGamma = -1;
        }
    }

    public static void drawPillPanel(DrawContext ctx, int x, int y, int w, int h, int bgColor, int borderColor) {
        ctx.fill(x + 2, y, x + w - 2, y + h, bgColor);
        ctx.fill(x + 1, y + 1, x + 2, y + h - 1, bgColor);
        ctx.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, bgColor);
        ctx.fill(x, y + 2, x + 1, y + h - 2, bgColor);
        ctx.fill(x + w - 1, y + 2, x + w, y + h - 2, bgColor);
        if (borderColor != 0) {
            ctx.fill(x + 2, y, x + w - 2, y + 1, borderColor);
            ctx.fill(x + 2, y + h - 1, x + w - 2, y + h, borderColor);
        }
    }

    public static void drawUserIcon(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 2, y, x + 5, y + 3, c);
        ctx.fill(x + 1, y + 4, x + 6, y + 6, c);
    }

    public static void drawClockIcon(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 1, y, x + 6, y + 6, c);
        ctx.fill(x + 3, y + 1, x + 4, y + 4, BG_MAIN);
        ctx.fill(x + 3, y + 3, x + 5, y + 4, BG_MAIN);
    }
}
