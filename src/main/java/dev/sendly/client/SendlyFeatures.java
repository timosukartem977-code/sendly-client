package dev.sendly.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.joml.Matrix4f;

import java.awt.Color;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SendlyFeatures {
    public record ModuleInfo(String name, String category, String keyLabel, boolean hasDropdown) {}

    private static final Map<String, Boolean> STATES = new LinkedHashMap<>();
    private static final List<ModuleInfo> MODULES = new ArrayList<>();

    public static final String[] THEME_NAMES = {"Алый (Deluxe)", "Лавандовый", "Синий", "Золотой", "Изумрудный"};
    public static int currentTheme = 0; // Алый (Deluxe) як на другому скріншоті
    public static boolean rainbowTheme = false;

    // Палітра 6-колонкового меню (матове скло) + темно-бордова підкладка HUD
    public static final int BG_COLUMN = 0xCC222428;
    public static final int BG_HEADER = 0xE61C1E22;
    public static final int BG_ROW_ON = 0xD9303339;
    public static final int BG_HUD_DARK = 0xD91A0E0F;
    public static final int BG_HUD_LIST = 0x99140B0C;
    public static final int BORDER_GLASS = 0x30FFFFFF;
    public static final int TEXT_MAIN = 0xFFF2ECEC;
    public static final int TEXT_MUTED = 0xFFA69898;

    private static double oldGamma = -1;
    private static int oldFov = -1;
    private static boolean zooming = false;
    private static long lastDurabilityNotice = 0;

    private static final List<Long> LEFT_CLICKS = new ArrayList<>();
    private static final List<Long> RIGHT_CLICKS = new ArrayList<>();
    private static boolean wasAttackPressed = false;
    private static boolean wasUsePressed = false;

    static {
        // Combat (легітні бойові віджети)
        register("TargetHUD", "Combat", "NONE", true, true);
        register("CrosshairTarget", "Combat", "NONE", true, true);
        register("TotemCounter", "Combat", "NONE", true, false);
        register("CPSCounter", "Combat", "NONE", false, false);

        // Movement
        register("AutoSprint", "Movement", "R", false, true);
        register("Keystrokes", "Movement", "NONE", true, false);

        // Visuals
        register("Fullbright", "Visuals", "B", false, false);
        register("Zoom", "Visuals", "C", true, true);
        register("BlockOutline", "Visuals", "NONE", true, true);
        register("HandVisuals", "Visuals", "NONE", true, false);

        // Player
        register("DurabilityAlert", "Player", "NONE", true, true);
        register("ArmorHUD", "Player", "NONE", true, false);

        // Misc (віджети HUD зі скріншоту)
        register("Watermark", "Misc", "NONE", true, true);
        register("Hotkeys", "Misc", "NONE", true, true);
        register("Potions", "Misc", "NONE", true, true);
        register("Cooldowns", "Misc", "NONE", true, true);
    }

    private static void register(String name, String category, String key, boolean dropdown, boolean defState) {
        MODULES.add(new ModuleInfo(name, category, key, dropdown));
        STATES.put(name, defState);
    }

    private SendlyFeatures() {}

    public static int getAccentColor() {
        if (rainbowTheme) {
            float hue = (System.currentTimeMillis() % 4000L) / 4000.0f;
            return Color.HSBtoRGB(hue, 0.75f, 0.95f) | 0xFF000000;
        }
        return switch (currentTheme) {
            case 1 -> 0xFFB388FF; // Лавандовый
            case 2 -> 0xFF40C4FF; // Синий
            case 3 -> 0xFFFFD740; // Золотой
            case 4 -> 0xFF34C759; // Изумрудный
            default -> 0xFFE84A38; // Алый (Deluxe)
        };
    }

    public static int getAccentDark() {
        int c = getAccentColor();
        int r = ((c >> 16) & 0xFF) / 3;
        int g = ((c >> 8) & 0xFF) / 3;
        int b = (c & 0xFF) / 3;
        return (0xFF << 24) | (r << 16) | (g << 8) | b;
    }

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

    public static void drawSmoothCard(DrawContext ctx, float x, float y, float w, float h, float radius, int bgColor, int borderColor) {
        if (borderColor != 0) {
            drawRoundedPolygon(ctx, x - 0.6f, y - 0.6f, w + 1.2f, h + 1.2f, radius + 0.5f, borderColor);
        }
        drawRoundedPolygon(ctx, x, y, w, h, radius, bgColor);
    }

    public static void drawRoundedPolygon(DrawContext ctx, float x, float y, float w, float h, float r, int color) {
        r = Math.min(r, Math.min(w, h) / 2.0f);
        float a = ((color >> 24) & 0xFF) / 255.0f;
        float red = ((color >> 16) & 0xFF) / 255.0f;
        float g = ((color >> 8) & 0xFF) / 255.0f;
        float b = (color & 0xFF) / 255.0f;

        Matrix4f matrix = ctx.getMatrices().peek().getPositionMatrix();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        buffer.vertex(matrix, x + w / 2.0f, y + h / 2.0f, 0).color(red, g, b, a);

        int segments = 12;
        float[][] corners = {
                {x + w - r, y + r},
                {x + w - r, y + h - r},
                {x + r, y + h - r},
                {x + r, y + r}
        };
        double[] startAngles = {-Math.PI / 2, 0, Math.PI / 2, Math.PI};

        for (int c = 0; c < 4; c++) {
            for (int i = 0; i <= segments; i++) {
                double angle = startAngles[c] + (Math.PI / 2.0) * i / segments;
                float px = corners[c][0] + (float) Math.cos(angle) * r;
                float py = corners[c][1] + (float) Math.sin(angle) * r;
                buffer.vertex(matrix, px, py, 0).color(red, g, b, a);
            }
        }
        buffer.vertex(matrix, x + w - r, y, 0).color(red, g, b, a);
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        RenderSystem.disableBlend();
    }

    public static void drawSmoothGradient(DrawContext ctx, float x, float y, float w, float h, int c1, int c2) {
        float a1 = ((c1 >> 24) & 0xFF) / 255f, r1 = ((c1 >> 16) & 0xFF) / 255f, g1 = ((c1 >> 8) & 0xFF) / 255f, b1 = (c1 & 0xFF) / 255f;
        float a2 = ((c2 >> 24) & 0xFF) / 255f, r2 = ((c2 >> 16) & 0xFF) / 255f, g2 = ((c2 >> 8) & 0xFF) / 255f, b2 = (c2 & 0xFF) / 255f;

        Matrix4f matrix = ctx.getMatrices().peek().getPositionMatrix();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        buffer.vertex(matrix, x, y, 0).color(r1, g1, b1, a1);
        buffer.vertex(matrix, x, y + h, 0).color(r1, g1, b1, a1);
        buffer.vertex(matrix, x + w, y + h, 0).color(r2, g2, b2, a2);
        buffer.vertex(matrix, x + w, y, 0).color(r2, g2, b2, a2);
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        RenderSystem.disableBlend();
    }
}


