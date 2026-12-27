package dev.sendly.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class SendlyClient implements ClientModInitializer {
    private static KeyBinding openMenu;
    private static KeyBinding toggleFullbright;
    private static KeyBinding zoomKey;
    private static final float HUD_SCALE = 0.72f;

    private static final Item[] TRACKED_COOLDOWN_ITEMS = {
            Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.SNOWBALL, Items.WIND_CHARGE,
            Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.EXPERIENCE_BOTTLE, Items.TOTEM_OF_UNDYING
    };

    @Override
    public void onInitializeClient() {
        SendlyFeatures.init();
        openMenu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.sendly.open_menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "key.categories.misc"
        ));
        toggleFullbright = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.sendly.fullbright", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.misc"
        ));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.sendly.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "key.categories.misc"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new SendlyScreen());
            }
            while (toggleFullbright.wasPressed()) {
                SendlyFeatures.toggle("Fullbright");
            }
            SendlyFeatures.setZoom(zoomKey.isPressed() && client.currentScreen == null);
        });

        HudRenderCallback.EVENT.register(this::renderDeluxeHud);
    }

    private void renderDeluxeHud(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        TextRenderer tr = client.textRenderer;
        int sw = (int) (client.getWindow().getScaledWidth() / HUD_SCALE);
        int sh = (int) (client.getWindow().getScaledHeight() / HUD_SCALE);

        context.getMatrices().push();
        context.getMatrices().scale(HUD_SCALE, HUD_SCALE, 1.0f);

        if (SendlyFeatures.isEnabled("Watermark")) renderTopWatermark(context, client, tr, sw);
        if (SendlyFeatures.isEnabled("Hotkeys")) renderHotkeys(context, tr, sw, sh);
        if (SendlyFeatures.isEnabled("Potions")) renderPotions(context, client, tr, sh);
        if (SendlyFeatures.isEnabled("Cooldowns")) renderCooldowns(context, client, tr, sw, sh);
        if (SendlyFeatures.isEnabled("TargetHUD")) renderTopRightTarget(context, client, tr, sw);
        if (SendlyFeatures.isEnabled("CrosshairTarget")) renderCenterMiniTarget(context, client, tr, sw, sh);
        if (SendlyFeatures.isEnabled("TotemCounter")) renderTotemCounter(context, client, tr, sw, sh);
        if (SendlyFeatures.isEnabled("ArmorHUD")) renderArmorHud(context, client, tr, sw, sh);
        if (SendlyFeatures.isEnabled("Keystrokes")) renderKeystrokes(context, client, tr, sh);

        context.getMatrices().pop();
    }

    // 1. ВЕРХНЯ СУЦІЛЬНА ВАТЕРМАРКА ПО ЦЕНТРУ (як на скріншоті)
    private void renderTopWatermark(DrawContext ctx, MinecraftClient client, TextRenderer tr, int sw) {
        int accent = SendlyFeatures.getAccentColor();
        String name = client.player.getName().getString();
        String fpsText = client.getCurrentFps() + " FPS";
        BlockPos pos = client.player.getBlockPos();
        String coordsText = pos.getX() + " " + pos.getY() + " " + pos.getZ();
        String timeText = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        String pingText = getPing(client) + " ms";

        int logoW = tr.getWidth("D");
        int totalW = 8 + logoW + 6 + 10 + 6
                + (10 + tr.getWidth(name)) + 7
                + (10 + tr.getWidth(fpsText)) + 7
                + (10 + tr.getWidth(coordsText)) + 7
                + (10 + tr.getWidth(timeText)) + 7
                + (10 + tr.getWidth(pingText)) + 8;

        int x = (sw - totalW) / 2;
        int y = 26;

        SendlyFeatures.drawSmoothCard(ctx, x, y, totalW, 16, 8.0f, SendlyFeatures.BG_HUD_DARK, 0x33FF4D3D);

        int curX = x + 8;
        int textY = y + 4;
        int iconY = y + 5;

        ctx.drawTextWithShadow(tr, "D", curX, textY, accent);
        curX += logoW + 6;

        PlayerSkinDrawer.draw(ctx, client.player.getSkinTextures(), curX, y + 3, 10);
        curX += 16;

        drawUserIcon(ctx, curX, iconY, accent);
        ctx.drawTextWithShadow(tr, name, curX + 10, textY, SendlyFeatures.TEXT_MAIN);
        curX += 10 + tr.getWidth(name) + 7;

        drawFpsIcon(ctx, curX, iconY, accent);
        ctx.drawTextWithShadow(tr, fpsText, curX + 10, textY, SendlyFeatures.TEXT_MAIN);
        curX += 10 + tr.getWidth(fpsText) + 7;

        drawPinIcon(ctx, curX, iconY, accent);
        ctx.drawTextWithShadow(tr, coordsText, curX + 10, textY, SendlyFeatures.TEXT_MAIN);
        curX += 10 + tr.getWidth(coordsText) + 7;

        drawClockIcon(ctx, curX, iconY, accent);
        ctx.drawTextWithShadow(tr, timeText, curX + 10, textY, SendlyFeatures.TEXT_MAIN);
        curX += 10 + tr.getWidth(timeText) + 7;

        drawPingIcon(ctx, curX, iconY, accent);
        ctx.drawTextWithShadow(tr, pingText, curX + 10, textY, SendlyFeatures.TEXT_MAIN);
    }

    // 2. HOTKEYS (Зліва зверху ближче до центру)
    private void renderHotkeys(DrawContext ctx, TextRenderer tr, int sw, int sh) {
        int accent = SendlyFeatures.getAccentColor();
        int x = (int) (sw * 0.21f), y = (int) (sh * 0.22f), width = 96;

        SendlyFeatures.drawSmoothCard(ctx, x, y, width, 13, 6.5f, SendlyFeatures.BG_HUD_DARK, 0x33FF4D3D);
        drawUserIcon(ctx, x + 5, y + 4, accent);
        ctx.drawTextWithShadow(tr, "Hotkeys", x + 14, y + 3, SendlyFeatures.TEXT_MAIN);

        int rowY = y + 14;
        for (SendlyFeatures.ModuleInfo mod : SendlyFeatures.getModules()) {
            if (!SendlyFeatures.isEnabled(mod.name()) || mod.keyLabel().equals("NONE")) continue;
            ctx.fill(x + 2, rowY, x + width - 2, rowY + 12, SendlyFeatures.BG_HUD_LIST);
            ctx.drawTextWithShadow(tr, mod.keyLabel(), x + 6, rowY + 2, accent);
            ctx.drawTextWithShadow(tr, mod.name(), x + 22, rowY + 2, SendlyFeatures.TEXT_MAIN);
            rowY += 12;
        }
    }

    // 3. POTIONS (Зліва по центру екрана, як на скріншоті)
    private void renderPotions(DrawContext ctx, MinecraftClient client, TextRenderer tr, int sh) {
        Collection<StatusEffectInstance> effects = client.player.getStatusEffects();
        if (effects.isEmpty()) return;

        int accent = SendlyFeatures.getAccentColor();
        int x = 14, y = (int) (sh * 0.43f), width = 108;
        SendlyFeatures.drawSmoothCard(ctx, x, y, width, 13, 6.5f, SendlyFeatures.BG_HUD_DARK, 0x33FF4D3D);
        drawClockIcon(ctx, x + 5, y + 4, accent);
        ctx.drawTextWithShadow(tr, "Potions", x + 14, y + 3, SendlyFeatures.TEXT_MAIN);

        int curY = y + 14;
        for (StatusEffectInstance effect : effects) {
            String name = effect.getEffectType().value().getName().getString();
            int sec = effect.getDuration() / 20;
            String time = (sec >= 60) ? (sec / 60) + "м " + (sec % 60) + "с" : sec + "с";
            ctx.fill(x + 2, curY, x + width - 2, curY + 12, SendlyFeatures.BG_HUD_LIST);
            ctx.drawTextWithShadow(tr, time, x + 6, curY + 2, SendlyFeatures.TEXT_MUTED);
            ctx.drawTextWithShadow(tr, name, x + 36, curY + 2, SendlyFeatures.TEXT_MAIN);
            curY += 12;
        }
    }

    // 4. COOLDOWNS (Справа знизу від прицілу, як на скріншоті)
    private void renderCooldowns(DrawContext ctx, MinecraftClient client, TextRenderer tr, int sw, int sh) {
        List<ItemStack> active = new ArrayList<>();
        for (Item item : TRACKED_COOLDOWN_ITEMS) {
            ItemStack stack = new ItemStack(item);
            if (client.player.getItemCooldownManager().isCoolingDown(stack)) active.add(stack);
        }
        if (active.isEmpty()) return;

        int accent = SendlyFeatures.getAccentColor();
        int x = (int) (sw * 0.65f), y = (int) (sh * 0.52f), width = 116;
        SendlyFeatures.drawSmoothCard(ctx, x, y, width, 13, 6.5f, SendlyFeatures.BG_HUD_DARK, 0x33FF4D3D);
        drawClockIcon(ctx, x + 5, y + 4, accent);
        ctx.drawTextWithShadow(tr, "Cooldowns", x + 14, y + 3, SendlyFeatures.TEXT_MAIN);

        int curY = y + 14;
        float tickDelta = client.getRenderTickCounter().getTickDelta(false);
        for (ItemStack stack : active) {
            float progress = client.player.getItemCooldownManager().getCooldownProgress(stack, tickDelta);
            int sec = Math.max(1, (int) Math.ceil(progress * 15.0f));
            String name = stack.getName().getString();
            if (name.length() > 13) name = name.substring(0, 13) + "..";
            ctx.fill(x + 2, curY, x + width - 2, curY + 12, SendlyFeatures.BG_HUD_LIST);
            ctx.drawTextWithShadow(tr, sec + "с", x + 6, curY + 2, SendlyFeatures.TEXT_MUTED);
            ctx.drawTextWithShadow(tr, name, x + 28, curY + 2, SendlyFeatures.TEXT_MAIN);
            curY += 12;
        }
    }

    // 5. TARGET HUD У ПРАВОМУ ВЕРХНЬОМУ КУТІ (надкомпактний як на скріншоті)
    private void renderTopRightTarget(DrawContext ctx, MinecraftClient client, TextRenderer tr, int sw) {
        Entity targetEntity = client.targetedEntity;
        if (!(targetEntity instanceof LivingEntity target)) return;

        int accent = SendlyFeatures.getAccentColor();
        int accentDark = SendlyFeatures.getAccentDark();
        int w = 96, h = 24, x = sw - w - 14, y = 26;

        drawUserIcon(ctx, x + 2, y - 10, accent);
        ctx.drawTextWithShadow(tr, "Target", x + 11, y - 11, SendlyFeatures.TEXT_MAIN);

        SendlyFeatures.drawSmoothCard(ctx, x, y, w, h, 5.0f, SendlyFeatures.BG_HUD_DARK, 0x33FF4D3D);
        if (target instanceof AbstractClientPlayerEntity playerTarget) {
            PlayerSkinDrawer.draw(ctx, playerTarget.getSkinTextures(), x + 4, y + 3, 14);
        }

        String name = target.getName().getString();
        if (name.length() > 11) name = name.substring(0, 11);
        float hp = target.getHealth();
        float ratio = Math.min(1f, Math.max(0f, hp / Math.max(1f, target.getMaxHealth())));

        ctx.drawTextWithShadow(tr, String.format("%.0fHP", hp), x + 21, y + 3, accent);
        ctx.drawTextWithShadow(tr, name, x + 44, y + 3, SendlyFeatures.TEXT_MAIN);

        int barX = x + 4, barY = y + 19, barW = w - 8;
        SendlyFeatures.drawRoundedPolygon(ctx, barX, barY, barW, 2.0f, 1.0f, 0xFF2B1618);
        if (barW * ratio > 1.0f) {
            SendlyFeatures.drawSmoothGradient(ctx, barX, barY, barW * ratio, 2.0f, accentDark, accent);
        }
    }

    // 6. МІНІ-КАРТКА ЦІЛІ ПІД ПРИЦІЛОМ (як по центру скріншоту)
    private void renderCenterMiniTarget(DrawContext ctx, MinecraftClient client, TextRenderer tr, int sw, int sh) {
        Entity targetEntity = client.targetedEntity;
        if (!(targetEntity instanceof LivingEntity target)) return;

        int accent = SendlyFeatures.getAccentColor();
        int accentDark = SendlyFeatures.getAccentDark();
        int w = 78, h = 22, x = (sw - w) / 2, y = sh / 2 + 24;

        SendlyFeatures.drawSmoothCard(ctx, x, y, w, h, 5.0f, SendlyFeatures.BG_HUD_DARK, 0x33FF4D3D);
        if (target instanceof AbstractClientPlayerEntity playerTarget) {
            PlayerSkinDrawer.draw(ctx, playerTarget.getSkinTextures(), x + 3, y + 3, 16);
        }
        String name = target.getName().getString();
        if (name.length() > 9) name = name.substring(0, 9);
        float hp = target.getHealth();
        float ratio = Math.min(1f, Math.max(0f, hp / Math.max(1f, target.getMaxHealth())));

        ctx.drawTextWithShadow(tr, name, x + 22, y + 3, SendlyFeatures.TEXT_MAIN);
        ctx.drawTextWithShadow(tr, String.format("%.0f", hp), x + 22, y + 12, accent);
        if ((w - 38) * ratio > 1.0f) {
            SendlyFeatures.drawSmoothGradient(ctx, x + 35, y + 15, (w - 38) * ratio, 2.5f, accentDark, accent);
        }
    }

    private void renderTotemCounter(DrawContext ctx, MinecraftClient client, TextRenderer tr, int sw, int sh) {
        int totems = SendlyFeatures.countTotems(client);
        int x = sw / 2 - 14, y = sh - 68;
        SendlyFeatures.drawSmoothCard(ctx, x, y, 28, 22, 6.0f, SendlyFeatures.BG_HUD_DARK, 0x33FF4D3D);
        ctx.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), x + 6, y + 2);
        String s = String.valueOf(totems);
        ctx.drawTextWithShadow(tr, s, x + 25 - tr.getWidth(s), y + 13, SendlyFeatures.getAccentColor());
    }

    private void renderArmorHud(DrawContext ctx, MinecraftClient client, TextRenderer tr, int sw, int sh) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int startX = sw / 2 + 112, y = sh - 28;
        for (int i = 0; i < slots.length; i++) {
            ItemStack stack = client.player.getEquippedStack(slots[i]);
            if (stack.isEmpty()) continue;
            int x = startX + i * 24;
            SendlyFeatures.drawSmoothCard(ctx, x, y, 22, 23, 5.0f, SendlyFeatures.BG_HUD_DARK, 0x33FF4D3D);
            ctx.drawItem(stack, x + 3, y + 1);
            if (stack.isDamageable()) {
                int pct = Math.max(0, (int) (((stack.getMaxDamage() - stack.getDamage()) / (float) stack.getMaxDamage()) * 100));
                String s = pct + "%";
                ctx.drawTextWithShadow(tr, s, x + (22 - tr.getWidth(s)) / 2, y + 14, SendlyFeatures.TEXT_MUTED);
            }
        }
    }

    private void renderKeystrokes(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int sh) {
        int x = 14, y = sh - 76, s = 20, g = 2;
        drawKey(ctx, tr, "W", x + s + g, y, s, 20, mc.options.forwardKey.isPressed());
        drawKey(ctx, tr, "A", x, y + s + g, s, 20, mc.options.leftKey.isPressed());
        drawKey(ctx, tr, "S", x + s + g, y + s + g, s, 20, mc.options.backKey.isPressed());
        drawKey(ctx, tr, "D", x + (s + g) * 2, y + s + g, s, 20, mc.options.rightKey.isPressed());
    }

    private void drawKey(DrawContext ctx, TextRenderer tr, String label, int x, int y, int w, int h, boolean pressed) {
        int accent = SendlyFeatures.getAccentColor();
        SendlyFeatures.drawSmoothCard(ctx, x, y, w, h, 5.0f,
                pressed ? SendlyFeatures.getAccentDark() : SendlyFeatures.BG_HUD_DARK, 0x33FF4D3D);
        ctx.drawTextWithShadow(tr, label, x + (w - tr.getWidth(label)) / 2, y + (h - 8) / 2,
                pressed ? accent : SendlyFeatures.TEXT_MAIN);
    }

    private void drawUserIcon(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 2, y, x + 5, y + 3, c);
        ctx.fill(x + 1, y + 4, x + 6, y + 6, c);
    }

    private void drawFpsIcon(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x, y + 1, x + 7, y + 5, c);
        ctx.fill(x + 2, y + 2, x + 3, y + 4, SendlyFeatures.BG_HUD_DARK);
        ctx.fill(x + 4, y + 2, x + 5, y + 4, SendlyFeatures.BG_HUD_DARK);
    }

    private void drawPinIcon(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 1, y, x + 6, y + 4, c);
        ctx.fill(x + 3, y + 1, x + 4, y + 2, SendlyFeatures.BG_HUD_DARK);
        ctx.fill(x + 2, y + 4, x + 5, y + 5, c);
        ctx.fill(x + 3, y + 5, x + 4, y + 6, c);
    }

    private void drawClockIcon(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 1, y, x + 6, y + 6, c);
        ctx.fill(x + 3, y + 1, x + 4, y + 4, SendlyFeatures.BG_HUD_DARK);
        ctx.fill(x + 3, y + 3, x + 5, y + 4, SendlyFeatures.BG_HUD_DARK);
    }

    private void drawPingIcon(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x, y + 4, x + 1, y + 6, c);
        ctx.fill(x + 2, y + 3, x + 3, y + 6, c);
        ctx.fill(x + 4, y + 1, x + 5, y + 6, c);
        ctx.fill(x + 6, y, x + 7, y + 6, c);
    }

    private int getPing(MinecraftClient client) {
        if (client.getNetworkHandler() == null || client.player == null) return 0;
        PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        return entry != null ? entry.getLatency() : 0;
    }
}

