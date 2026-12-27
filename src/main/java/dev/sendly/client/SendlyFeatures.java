package dev.sendly.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SendlyFeatures {
    public record ModuleInfo(String name, String category, String keyLabel) {}

    private static final Map<String, Boolean> STATES = new LinkedHashMap<>();
    private static final List<ModuleInfo> MODULES = new ArrayList<>();

    public static final int BG_MAIN = 0xE61A0E0F;
    public static final int BG_HEADER = 0xF2211113;
    public static final int BG_LIST = 0xB8140B0C;
    public static final int BG_HOVER = 0xD92E171A;
    public static final int BORDER_GLOW = 0x40FF4D3D;
    public static final int ICON_RED = 0xFFE84A38;
    public static final int ACCENT_DARK = 0xFF7A1F18;
    public static final int TEXT_MAIN = 0xFFF2ECEC;
    public static final int TEXT_MUTED = 0xFFA69898;

    private static double oldGamma = -1;
    private static long lastDurabilityNotice = 0;

    static {
        register("HitBox Info", "Combat", "NONE", false);
        register("AutoClicker", "Combat", "NONE", false);

        register("Fullbright", "Visuals", "B", false);
        register("NoHurtCam", "Visuals", "NONE", true);
        register("AspectRatio", "Visuals", "NONE", false);
        register("NightVision", "Visuals", "NONE", false);

        register("AutoSprint", "Player", "R", true);
        register("DurabilityAlert", "Player", "NONE", true);
        register("FastPlace", "Player", "NONE", false);

        register("Watermark", "HUD", "NONE", true);
        register("Hotkeys", "HUD", "NONE", true);
        register("Potion Status", "HUD", "NONE", true);
        register("Cooldowns", "HUD", "NONE", true);
        register("TargetHUD", "HUD", "NONE", true);
        register("Keystrokes", "HUD", "NONE", false);

        register("ClickGUI", "Misc", "RSHIFT", false);
        register("ChatTime", "Misc", "NONE", true);
    }

    private static void register(String name, String category, String key, boolean defState) {
        MODULES.add(new ModuleInfo(name, category, key));
        STATES.put(name, defState);
    }

    private SendlyFeatures() {}

    public static List<ModuleInfo> getModules() {
        return MODULES;
    }

    public static List<ModuleInfo> getByCategory(String category) {
        List<ModuleInfo> list = new ArrayList<>();
        for (ModuleInfo m : MODULES) {
            if (m.category().equalsIgnoreCase(category)) list.add(m);
        }
        return list;
    }

    public static boolean isEnabled(String id) {
        return STATES.getOrDefault(id, false);
    }

    public static void toggle(String id) {
        if (id.equals("ClickGUI")) return;
        boolean next = !isEnabled(id);
        STATES.put(id, next);

        if (id.equals("Fullbright") && !next) {
            restoreGamma();
        }
    }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            if (isEnabled("Fullbright")) {
                if (oldGamma < 0) oldGamma = client.options.getGamma().getValue();
                client.options.getGamma().setValue(16.0);
            } else if (oldGamma >= 0) {
                restoreGamma();
            }

            if (isEnabled("AutoSprint") && client.player.forwardSpeed > 0
                    && !client.player.isSneaking() && !client.player.horizontalCollision) {
                client.player.setSprinting(true);
            }

            if (isEnabled("DurabilityAlert") && System.currentTimeMillis() - lastDurabilityNotice > 15000) {
                for (EquipmentSlot slot : new EquipmentSlot[]{
                        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
                }) {
                    ItemStack stack = client.player.getEquippedStack(slot);
                    if (!stack.isEmpty() && stack.isDamageable()
                            && stack.getMaxDamage() - stack.getDamage() <= Math.max(1, stack.getMaxDamage() / 10)) {
                        client.player.sendMessage(
                                Text.literal("DELUXE  •  Низкая прочность: " + stack.getName().getString())
                                        .formatted(Formatting.RED), true);
                        lastDurabilityNotice = System.currentTimeMillis();
                        break;
                    }
                }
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
