package dev.sendly.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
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

    // Ваша темно-бордова + коралово-червона палітра
    public static final int BG_DARK = 0xE6140B0C;
    public static final int BG_CARD = 0xF01C0F11;
    public static final int BG_ELEVATED = 0xFF261417;
    public static final int BORDER_SUBTLE = 0x33FF4D3D;
    public static final int ACCENT_RED = 0xFFE84A38;
    public static final int ACCENT_DARK = 0xFF6B1E18;
    public static final int TEXT_MAIN = 0xFFF4EEEE;
    public static final int TEXT_MUTED = 0xFFA69595;

    private static double oldGamma = -1;
    private static int oldFov = -1;
    private static boolean zooming = false;
    private static long lastDurabilityNotice = 0;

    private static final List<Long> LEFT_CLICKS = new ArrayList<>();
    private static final List<Long> RIGHT_CLICKS = new ArrayList<>();
    private static boolean wasAttackPressed = false;
    private static boolean wasUsePressed = false;

    static {
        // Player
        register("AutoSprint", "Player", "R", true);
        register("DurabilityAlert", "Player", "NONE", true);

        // Visuals
        register("Fullbright", "Visuals", "B", false);
        register("Zoom", "Visuals", "C", true);

        // HUD
        register("Watermark", "HUD", "NONE", true);
        register("TargetHUD", "HUD", "NONE", true);
        register("TotemCounter", "HUD", "NONE", true);
        register("ArmorHUD", "HUD", "NONE", true);
        register("Cooldowns", "HUD", "NONE", true);
        register("Potions", "HUD", "NONE", true);
        register("Keystrokes", "HUD", "NONE", true);
        register("ActiveList", "HUD", "NONE", true);

        // Misc
        register("ClickGUI", "Misc", "RSHIFT", false);
    }

    private static void register(String name, String category, String key, boolean defState) {
        MODULES.add(new ModuleInfo(name, category, key));
        STATES.put(name, defState);
    }

    private SendlyFeatures() {}

    public static List<ModuleInfo> getModules() { return MODULES; }

    public static List<ModuleInfo> getByCategory(String category) {
        List<ModuleInfo> list = new ArrayList<>();
        for (ModuleInfo m : MODULES) {
            if (m.category().equalsIgnoreCase(category)) list.add(m);
        }
        return list;
    }

    public static boolean isEnabled(String id) { return STATES.getOrDefault(id, false); }

    public static void toggle(String id) {
        if (id.equals("ClickGUI")) return;
        boolean next = !isEnabled(id);
        STATES.put(id, next);
        if (id.equals("Fullbright") && !next) restoreGamma();
    }

    public static void setZoom(boolean active) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options == null) return;
        if (active && !zooming && isEnabled("Zoom")) {
            oldFov = mc.options.getFov().getValue();
            mc.options.getFov().setValue(30);
            zooming = true;
        } else if (!active && zooming) {
            if (oldFov > 0) mc.options.getFov().setValue(oldFov);
            zooming = false;
        }
    }

    public static int getLeftCps() {
        long now = System.currentTimeMillis();
        LEFT_CLICKS.removeIf(t -> now - t > 1000);
        return LEFT_CLICKS.size();
    }

    public static int getRightCps() {
        long now = System.currentTimeMillis();
        RIGHT_CLICKS.removeIf(t -> now - t > 1000);
        return RIGHT_CLICKS.size();
    }

    public static int countTotems(MinecraftClient mc) {
        if (mc.player == null) return 0;
        int count = 0;
        for (int i = 0; i < mc.player.getInventory().size(); i++) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (stack.isOf(Items.TOTEM_OF_UNDYING)) count += stack.getCount();
        }
        return count;
    }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            boolean atk = client.options.attackKey.isPressed();
            if (atk && !wasAttackPressed) LEFT_CLICKS.add(System.currentTimeMillis());
            wasAttackPressed = atk;

            boolean use = client.options.useKey.isPressed();
            if (use && !wasUsePressed) RIGHT_CLICKS.add(System.currentTimeMillis());
            wasUsePressed = use;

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
                                Text.literal("SENDLY  •  Низкая прочность: " + stack.getName().getString())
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

    // Нове оформлення карток: заокруглені кути 3px + рамка по периметру
    public static void drawCard(DrawContext ctx, int x, int y, int w, int h, int bg, int border) {
        ctx.fill(x + 3, y, x + w - 3, y + h, bg);
        ctx.fill(x + 1, y + 1, x + 3, y + h - 1, bg);
        ctx.fill(x + w - 3, y + 1, x + w - 1, y + h - 1, bg);
        ctx.fill(x, y + 3, x + 1, y + h - 3, bg);
        ctx.fill(x + w - 1, y + 3, x + w, y + h - 3, bg);

        if (border != 0) {
            ctx.fill(x + 3, y, x + w - 3, y + 1, border);
            ctx.fill(x + 3, y + h - 1, x + w - 3, y + h, border);
            ctx.fill(x, y + 3, x + 1, y + h - 3, border);
            ctx.fill(x + w - 1, y + 3, x + w, y + h - 3, border);
        }
    }

    public static void drawGradient(DrawContext ctx, int x, int y, int width, int height, int c1, int c2) {
        for (int i = 0; i < width; i++) {
            float ratio = (float) i / Math.max(1, width - 1);
            int r = (int) (((c1 >> 16) & 0xFF) + (((c2 >> 16) & 0xFF) - ((c1 >> 16) & 0xFF)) * ratio);
            int g = (int) (((c1 >> 8) & 0xFF) + (((c2 >> 8) & 0xFF) - ((c1 >> 8) & 0xFF)) * ratio);
            int b = (int) ((c1 & 0xFF) + ((c2 & 0xFF) - (c1 & 0xFF)) * ratio);
            ctx.fill(x + i, y, x + i + 1, y + height, (0xFF << 24) | (r << 16) | (g << 8) | b);
        }
    }
}

