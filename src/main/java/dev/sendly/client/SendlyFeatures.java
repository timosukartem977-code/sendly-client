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
    private static double oldGamma = -1;
    private static long sessionStart = System.currentTimeMillis();
    private static long lastDurabilityNotice = 0;

    static {
        for (String id : new String[]{"Watermark", "FPS Counter", "Coordinates", "Keystrokes", "Armor Status", "Potion Status", "Fullbright", "Durability Alerts", "Session Time"}) STATES.put(id, id.equals("Watermark"));
    }

    private SendlyFeatures() {}
    public static boolean isEnabled(String id) { return STATES.getOrDefault(id, false); }
    public static void toggle(String id) {
        boolean next = !isEnabled(id);
        STATES.put(id, next);
        if (id.equals("Fullbright") && !next) restoreGamma();
    }
    public static Map<String, Boolean> states() { return STATES; }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            if (isEnabled("Fullbright")) {
                if (oldGamma < 0) oldGamma = client.options.getGamma().getValue();
                client.options.getGamma().setValue(16.0);
            }
            if (isEnabled("Durability Alerts") && System.currentTimeMillis() - lastDurabilityNotice > 15000) {
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack stack = client.player.getEquippedStack(slot);
                    if (!stack.isEmpty() && stack.isDamageable() && stack.getMaxDamage() - stack.getDamage() <= Math.max(1, stack.getMaxDamage() / 10)) {
                        client.player.sendMessage(Text.literal("SENDLY  •  Low durability: " + stack.getName().getString()).formatted(Formatting.LIGHT_PURPLE), true);
                        lastDurabilityNotice = System.currentTimeMillis();
                        break;
                    }
                }
            }
            if (!isEnabled("Fullbright") && oldGamma >= 0) restoreGamma();
        });
        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> renderHud(drawContext));
    }

    private static void restoreGamma() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (oldGamma >= 0) {
            client.options.getGamma().setValue(oldGamma);
            oldGamma = -1;
        }
    }

    private static void renderHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        int x = 8, y = 8, white = 0xFFF1F0F8, purple = 0xFFC58BFF, muted = 0xFFB7B0C4;
        if (isEnabled("Watermark")) {
            String line = "SENDLY CLIENT  •  1.21.4";
            ctx.fill(x - 4, y - 3, x + mc.textRenderer.getWidth(line) + 5, y + 13, 0xA9100D18);
            ctx.fill(x - 4, y - 3, x - 1, y + 13, purple);
            ctx.drawTextWithShadow(mc.textRenderer, line, x, y, white);
            y += 21;
        }
        if (isEnabled("Session Time")) {
            long seconds = (System.currentTimeMillis() - sessionStart) / 1000;
            String s = String.format("SESSION  %02d:%02d:%02d", seconds / 3600, (seconds / 60) % 60, seconds % 60);
            ctx.drawTextWithShadow(mc.textRenderer, s, x, y, muted); y += 12;
        }
        if (isEnabled("FPS Counter")) {
            String s = "FPS  " + mc.getCurrentFps();
            ctx.drawTextWithShadow(mc.textRenderer, s, x, y, purple); y += 12;
        }
        if (isEnabled("Coordinates")) {
            String s = String.format("XYZ  %.1f  %.1f  %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
            ctx.drawTextWithShadow(mc.textRenderer, s, x, y, white); y += 12;
        }
        if (isEnabled("Keystrokes")) {
            String s = (mc.options.forwardKey.isPressed() ? "[W]" : " W ") + " " + (mc.options.leftKey.isPressed() ? "[A]" : " A ") + " " + (mc.options.backKey.isPressed() ? "[S]" : " S ") + " " + (mc.options.rightKey.isPressed() ? "[D]" : " D ") + "   " + (mc.options.jumpKey.isPressed() ? "[SPACE]" : " SPACE ");
            ctx.drawTextWithShadow(mc.textRenderer, s, x, y, muted); y += 12;
        }
        if (isEnabled("Armor Status")) {
            StringBuilder b = new StringBuilder("ARMOR  ");
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack stack = mc.player.getEquippedStack(slot);
                if (stack.isEmpty()) b.append("--  ");
                else if (stack.isDamageable()) b.append(Math.max(0, stack.getMaxDamage() - stack.getDamage())).append("  ");
                else b.append("OK  ");
            }
            ctx.drawTextWithShadow(mc.textRenderer, b.toString(), x, y, white); y += 12;
        }
        if (isEnabled("Potion Status") && !mc.player.getStatusEffects().isEmpty()) {
            ctx.drawTextWithShadow(mc.textRenderer, "EFFECTS", x, y, purple); y += 11;
            for (var effect : mc.player.getStatusEffects()) {
                if (y > ctx.getScaledWindowHeight() - 12) break;
                ctx.drawTextWithShadow(mc.textRenderer, effect.getEffectType().value().getName().getString() + "  " + (effect.getDuration() / 20) + "s", x, y, muted); y += 11;
            }
        }
    }
}
