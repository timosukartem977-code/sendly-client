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
    private static final float HUD_SCALE = 0.78f;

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

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new SendlyScreen());
            }
            while (toggleFullbright.wasPressed()) {
                SendlyFeatures.toggle("Fullbright");
            }
        });

        HudRenderCallback.EVENT.register(this::renderDeluxeHud);
    }

    private void renderDeluxeHud(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        TextRenderer tr = client.textRenderer;
        int scaledWidth = (int) (client.getWindow().getScaledWidth() / HUD_SCALE);
        int scaledHeight = (int) (client.getWindow().getScaledHeight() / HUD_SCALE);

        context.getMatrices().push();
        context.getMatrices().scale(HUD_SCALE, HUD_SCALE, 1.0f);

        if (SendlyFeatures.isEnabled("Watermark")) renderTopWatermark(context, client, tr, scaledWidth);
        if (SendlyFeatures.isEnabled("Hotkeys")) renderHotkeys(context, tr, scaledWidth, scaledHeight);
        if (SendlyFeatures.isEnabled("Potion Status")) renderPotions(context, client, tr, scaledHeight);
        if (SendlyFeatures.isEnabled("Cooldowns")) renderCooldowns(context, client, tr, scaledWidth, scaledHeight);
        if (SendlyFeatures.isEnabled("TargetHUD")) renderTargetHud(context, client, tr, scaledWidth);
        if (SendlyFeatures.isEnabled("Keystrokes")) renderKeystrokes(context, client, tr, scaledHeight);

        context.getMatrices().pop();
    }

    private void renderTopWatermark(DrawContext ctx, MinecraftClient client, TextRenderer tr, int screenW) {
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

        int x = (screenW - totalW) / 2;
        int y = 26;

        SendlyFeatures.drawPillPanel(ctx, x, y, totalW, 16, SendlyFeatures.BG_MAIN, SendlyFeatures.BORDER_GLOW);

        int curX = x + 8;
        int textY = y + 4;
        int iconY = y + 5;

        ctx.drawTextWithShadow(tr, "D", curX, textY, SendlyFeatures.ICON_RED);
        curX += logoW + 6;

        PlayerSkinDrawer.draw(ctx, client.player.getSkinTextures(), curX, y + 3, 10);
        curX += 16;

        SendlyFeatures.drawUserIcon(ctx, curX, iconY, SendlyFeatures.ICON_RED);
        ctx.drawTextWithShadow(tr, name, curX + 10, textY, SendlyFeatures.TEXT_MAIN);
        curX += 10 + tr.getWidth(name) + 7;

        drawFpsIcon(ctx, curX, iconY, SendlyFeatures.ICON_RED);
        ctx.drawTextWithShadow(tr, fpsText, curX + 10, textY, SendlyFeatures.TEXT_MAIN);
        curX += 10 + tr.getWidth(fpsText) + 7;

        drawPinIcon(ctx, curX, iconY, SendlyFeatures.ICON_RED);
        ctx.drawTextWithShadow(tr, coordsText, curX + 10, textY, SendlyFeatures.TEXT_MAIN);
        curX += 10 + tr.getWidth(coordsText) + 7;

        SendlyFeatures.drawClockIcon(ctx, curX, iconY, SendlyFeatures.ICON_RED);
        ctx.drawTextWithShadow(tr, timeText, curX + 10, textY, SendlyFeatures.TEXT_MAIN);
        curX += 10 + tr.getWidth(timeText) + 7;

        drawPingIcon(ctx, curX, iconY, SendlyFeatures.ICON_RED);
        ctx.drawTextWithShadow(tr, pingText, curX + 10, textY, SendlyFeatures.TEXT_MAIN);
    }

    private void renderHotkeys(DrawContext ctx, TextRenderer tr, int screenW, int screenH) {
        int x = (int) (screenW * 0.21f), y = (int) (screenH * 0.16f), width = 104;
        SendlyFeatures.drawPillPanel(ctx, x, y, width, 14, SendlyFeatures.BG_MAIN, SendlyFeatures.BORDER_GLOW);
        SendlyFeatures.drawUserIcon(ctx, x + 5, y + 4, SendlyFeatures.ICON_RED);
        ctx.drawTextWithShadow(tr, "Hotkeys", x + 15, y + 3, SendlyFeatures.TEXT_MAIN);

        int rowY = y + 15;
        for (SendlyFeatures.ModuleInfo mod : SendlyFeatures.getModules()) {
            if (!SendlyFeatures.isEnabled(mod.name()) || mod.category().equals("HUD")) continue;
            ctx.fill(x + 2, rowY, x + width - 2, rowY + 13, SendlyFeatures.BG_LIST);
            String key = mod.keyLabel().equals("NONE") ? "ON" : mod.keyLabel();
            ctx.drawTextWithShadow(tr, key, x + 6, rowY + 3, SendlyFeatures.ICON_RED);
            ctx.drawTextWithShadow(tr, mod.name(), x + 36, rowY + 3, SendlyFeatures.TEXT_MAIN);
            rowY += 13;
        }
    }

    private void renderPotions(DrawContext ctx, MinecraftClient client, TextRenderer tr, int screenH) {
        Collection<StatusEffectInstance> effects = client.player.getStatusEffects();
        if (effects.isEmpty()) return;

        int x = 14, y = (int) (screenH * 0.40f), width = 110;
        SendlyFeatures.drawPillPanel(ctx, x, y, width, 14, SendlyFeatures.BG_MAIN, SendlyFeatures.BORDER_GLOW);
        SendlyFeatures.drawClockIcon(ctx, x + 5, y + 4, SendlyFeatures.ICON_RED);
        ctx.drawTextWithShadow(tr, "Potions", x + 15, y + 3, SendlyFeatures.TEXT_MAIN);

        int curY = y + 15;
        for (StatusEffectInstance effect : effects) {
            String effectName = effect.getEffectType().value().getName().getString();
            int sec = effect.getDuration() / 20;
            String timeStr = (sec >= 60) ? (sec / 60) + "м " + (sec % 60) + "с" : sec + "с";

            ctx.fill(x + 2, curY, x + width - 2, curY + 13, SendlyFeatures.BG_LIST);
            ctx.drawTextWithShadow(tr, timeStr, x + 6, curY + 3, SendlyFeatures.TEXT_MUTED);
            ctx.drawTextWithShadow(tr, effectName, x + 36, curY + 3, SendlyFeatures.TEXT_MAIN);
            curY += 13;
        }
    }

    private void renderCooldowns(DrawContext ctx, MinecraftClient client, TextRenderer tr, int screenW, int screenH) {
        List<ItemStack> activeCooldowns = new ArrayList<>();
        for (Item item : TRACKED_COOLDOWN_ITEMS) {
            ItemStack stack = new ItemStack(item);
            if (client.player.getItemCooldownManager().isCoolingDown(stack)) activeCooldowns.add(stack);
        }
        if (activeCooldowns.isEmpty()) return;

        int x = (int) (screenW * 0.65f), y = (int) (screenH * 0.52f), width = 118;
        SendlyFeatures.drawPillPanel(ctx, x, y, width, 14, SendlyFeatures.BG_MAIN, SendlyFeatures.BORDER_GLOW);
        SendlyFeatures.drawClockIcon(ctx, x + 5, y + 4, SendlyFeatures.ICON_RED);
        ctx.drawTextWithShadow(tr, "Cooldowns", x + 15, y + 3, SendlyFeatures.TEXT_MAIN);

        int curY = y + 15;
        float tickDelta = client.getRenderTickCounter().getTickDelta(false);
        for (ItemStack stack : activeCooldowns) {
            float progress = client.player.getItemCooldownManager().getCooldownProgress(stack, tickDelta);
            int approxSeconds = Math.max(1, (int) Math.ceil(progress * 15.0f));
            String itemName = stack.getName().getString();
            if (itemName.length() > 13) itemName = itemName.substring(0, 13) + "..";

            ctx.fill(x + 2, curY, x + width - 2, curY + 13, SendlyFeatures.BG_LIST);
            ctx.drawTextWithShadow(tr, approxSeconds + "с", x + 6, curY + 3, SendlyFeatures.TEXT_MUTED);
            ctx.drawTextWithShadow(tr, itemName, x + 28, curY + 3, SendlyFeatures.TEXT_MAIN);
            curY += 13;
        }
    }

    private void renderTargetHud(DrawContext ctx, MinecraftClient client, TextRenderer tr, int screenW) {
        Entity targetEntity = client.targetedEntity;
        if (!(targetEntity instanceof LivingEntity target)) return;

        int width = 112, height = 30, x = screenW - width - 14, y = 26;
        SendlyFeatures.drawUserIcon(ctx, x + 2, y - 11, SendlyFeatures.ICON_RED);
        ctx.drawTextWithShadow(tr, "Target", x + 11, y - 12, SendlyFeatures.TEXT_MAIN);

        SendlyFeatures.drawPillPanel(ctx, x, y, width, height, SendlyFeatures.BG_MAIN, SendlyFeatures.BORDER_GLOW);
        if (target instanceof AbstractClientPlayerEntity playerTarget) {
            PlayerSkinDrawer.draw(ctx, playerTarget.getSkinTextures(), x + 4, y + 4, 18);
        } else {
            ctx.fill(x + 4, y + 4, x + 22, y + 22, 0xFF2B1618);
        }

        String targetName = target.getName().getString();
        if (targetName.length() > 12) targetName = targetName.substring(0, 12);
        float hp = target.getHealth();
        float hpRatio = Math.min(1f, Math.max(0f, hp / Math.max(1f, target.getMaxHealth())));

        ctx.drawTextWithShadow(tr, targetName, x + 26, y + 4, SendlyFeatures.TEXT_MAIN);
        ctx.drawTextWithShadow(tr, String.format("%.0f HP", hp), x + 26, y + 14, SendlyFeatures.ICON_RED);

        int barX = x + 4, barY = y + 24, barW = width - 8, barH = 2;
        ctx.fill(barX, barY, barX + barW, barY + barH, 0xFF2A1416);
        int filledW = (int) (barW * hpRatio);
        if (filledW > 0) drawHorizontalGradient(ctx, barX, barY, filledW, barH, SendlyFeatures.ACCENT_DARK, SendlyFeatures.ICON_RED);
    }

    private void renderKeystrokes(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int screenH) {
        int x = 14, y = screenH - 58, size = 20, gap = 2;
        drawKey(ctx, tr, "W", x + size + gap, y, size, mc.options.forwardKey.isPressed());
        drawKey(ctx, tr, "A", x, y + size + gap, size, mc.options.leftKey.isPressed());
        drawKey(ctx, tr, "S", x + size + gap, y + size + gap, size, mc.options.backKey.isPressed());
        drawKey(ctx, tr, "D", x + (size + gap) * 2, y + size + gap, size, mc.options.rightKey.isPressed());
    }

    private void drawKey(DrawContext ctx, TextRenderer tr, String label, int x, int y, int size, boolean pressed) {
        SendlyFeatures.drawPillPanel(ctx, x, y, size, size,
                pressed ? SendlyFeatures.ACCENT_DARK : SendlyFeatures.BG_MAIN,
                pressed ? SendlyFeatures.ICON_RED : SendlyFeatures.BORDER_GLOW);
        int tw = tr.getWidth(label);
        ctx.drawTextWithShadow(tr, label, x + (size - tw) / 2, y + 6,
                pressed ? SendlyFeatures.ICON_RED : SendlyFeatures.TEXT_MAIN);
    }

    private void drawFpsIcon(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x, y + 1, x + 7, y + 5, c);
        ctx.fill(x + 2, y + 2, x + 3, y + 4, SendlyFeatures.BG_MAIN);
        ctx.fill(x + 4, y + 2, x + 5, y + 4, SendlyFeatures.BG_MAIN);
    }

    private void drawPinIcon(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 1, y, x + 6, y + 4, c);
        ctx.fill(x + 3, y + 1, x + 4, y + 2, SendlyFeatures.BG_MAIN);
        ctx.fill(x + 2, y + 4, x + 5, y + 5, c);
        ctx.fill(x + 3, y + 5, x + 4, y + 6, c);
    }

    private void drawPingIcon(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x, y + 4, x + 1, y + 6, c);
        ctx.fill(x + 2, y + 3, x + 3, y + 6, c);
        ctx.fill(x + 4, y + 1, x + 5, y + 6, c);
        ctx.fill(x + 6, y, x + 7, y + 6, c);
    }

    private void drawHorizontalGradient(DrawContext ctx, int x, int y, int width, int height, int c1, int c2) {
        for (int i = 0; i < width; i++) {
            float ratio = (float) i / Math.max(1, width - 1);
            int r = (int) (((c1 >> 16) & 0xFF) + (((c2 >> 16) & 0xFF) - ((c1 >> 16) & 0xFF)) * ratio);
            int g = (int) (((c1 >> 8) & 0xFF) + (((c2 >> 8) & 0xFF) - ((c1 >> 8) & 0xFF)) * ratio);
            int b = (int) ((c1 & 0xFF) + ((c2 & 0xFF) - (c1 & 0xFF)) * ratio);
            ctx.fill(x + i, y, x + i + 1, y + height, (0xFF << 24) | (r << 16) | (g << 8) | b);
        }
    }

    private int getPing(MinecraftClient client) {
        if (client.getNetworkHandler() == null || client.player == null) return 0;
        PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        return entry != null ? entry.getLatency() : 0;
    }
}
