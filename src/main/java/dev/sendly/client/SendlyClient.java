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

    private static final int BG_HEADER = 0xE6181416;
    private static final int BG_BODY = 0xCC110E10;
    private static final int BORDER_SUBTLE = 0x22FFFFFF;
    private static final int ACCENT_RED = 0xFFFF5A5A;
    private static final int ACCENT_DARK = 0xFF7A2222;
    private static final int TEXT_MAIN = 0xFFEAE6EA;
    private static final int TEXT_MUTED = 0xFF9A949A;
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

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new SendlyScreen());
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

        renderTopWatermark(context, client, tr, scaledWidth);
        renderHotkeys(context, tr, scaledWidth, scaledHeight);
        renderPotions(context, client, tr, scaledHeight);
        renderCooldowns(context, client, tr, scaledWidth, scaledHeight);
        renderTargetHud(context, client, tr, scaledWidth);

        context.getMatrices().pop();
    }
    private void renderTopWatermark(DrawContext ctx, MinecraftClient client, TextRenderer tr, int screenW) {
        String name = client.player.getName().getString();
        int fps = client.getCurrentFps();
        BlockPos pos = client.player.getBlockPos();
        String coords = pos.getX() + " " + pos.getY() + " " + pos.getZ();
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        int ping = getPing(client);

        String[] parts = { "D", name, fps + " FPS", coords, time, ping + " ms" };
        int padX = 5, gap = 3, h = 14, totalW = 0;
        for (int i = 0; i < parts.length; i++) {
            totalW += tr.getWidth(parts[i]) + padX * 2 + (i < parts.length - 1 ? gap : 0);
        }

        int curX = (screenW - totalW) / 2;
        int y = 26;
        for (int i = 0; i < parts.length; i++) {
            int w = tr.getWidth(parts[i]) + padX * 2;
            drawRoundedPanel(ctx, curX, y, w, h, BG_BODY, BORDER_SUBTLE);
            ctx.drawTextWithShadow(tr, parts[i], curX + padX, y + 3, (i == 0) ? ACCENT_RED : TEXT_MAIN);
            curX += w + gap;
        }
    }

    private void renderHotkeys(DrawContext ctx, TextRenderer tr, int screenW, int screenH) {
        int x = (int) (screenW * 0.21f), y = (int) (screenH * 0.16f), width = 102;
        drawRoundedPanel(ctx, x, y, width, 14, BG_HEADER, BORDER_SUBTLE);
        drawDot(ctx, x + 5, y + 5, ACCENT_RED);
        ctx.drawTextWithShadow(tr, "Hotkeys", x + 13, y + 3, TEXT_MAIN);

        int rowY = y + 15;
        drawRoundedPanel(ctx, x, rowY, width, 13, BG_BODY, 0);
        ctx.drawTextWithShadow(tr, "RSHIFT", x + 5, rowY + 3, ACCENT_RED);
        ctx.drawTextWithShadow(tr, "ClickGUI", x + 46, rowY + 3, TEXT_MAIN);
    }

    private void renderPotions(DrawContext ctx, MinecraftClient client, TextRenderer tr, int screenH) {
        Collection<StatusEffectInstance> effects = client.player.getStatusEffects();
        if (effects.isEmpty()) return;

        int x = 14, y = (int) (screenH * 0.40f), width = 112;
        drawRoundedPanel(ctx, x, y, width, 14, BG_HEADER, BORDER_SUBTLE);
        drawDot(ctx, x + 5, y + 5, ACCENT_RED);
        ctx.drawTextWithShadow(tr, "Potions", x + 13, y + 3, TEXT_MAIN);

        int curY = y + 15;
        for (StatusEffectInstance effect : effects) {
            String effectName = effect.getEffectType().value().getName().getString();
            int sec = effect.getDuration() / 20;
            String timeStr = (sec >= 60) ? (sec / 60) + "м " + (sec % 60) + "с" : sec + "с";

            drawRoundedPanel(ctx, x, curY, width, 13, BG_BODY, 0);
            ctx.drawTextWithShadow(tr, timeStr, x + 5, curY + 3, TEXT_MUTED);
            ctx.drawTextWithShadow(tr, effectName, x + 36, curY + 3, TEXT_MAIN);
            curY += 14;
        }
    }
    private void renderCooldowns(DrawContext ctx, MinecraftClient client, TextRenderer tr, int screenW, int screenH) {
        List<ItemStack> activeCooldowns = new ArrayList<>();
        for (Item item : TRACKED_COOLDOWN_ITEMS) {
            ItemStack stack = new ItemStack(item);
            if (client.player.getItemCooldownManager().isCoolingDown(stack)) activeCooldowns.add(stack);
        }
        if (activeCooldowns.isEmpty()) return;

        int x = (int) (screenW * 0.65f), y = (int) (screenH * 0.52f), width = 122;
        drawRoundedPanel(ctx, x, y, width, 14, BG_HEADER, BORDER_SUBTLE);
        drawDot(ctx, x + 5, y + 5, ACCENT_RED);
        ctx.drawTextWithShadow(tr, "Cooldowns", x + 13, y + 3, TEXT_MAIN);

        int curY = y + 15;
        float tickDelta = client.getRenderTickCounter().getTickDelta(false);
        for (ItemStack stack : activeCooldowns) {
            float progress = client.player.getItemCooldownManager().getCooldownProgress(stack, tickDelta);
            int approxSeconds = Math.max(1, (int) Math.ceil(progress * 15.0f));
            String itemName = stack.getName().getString();
            if (itemName.length() > 13) itemName = itemName.substring(0, 13) + "..";

            drawRoundedPanel(ctx, x, curY, width, 13, BG_BODY, 0);
            ctx.drawTextWithShadow(tr, approxSeconds + "с", x + 5, curY + 3, TEXT_MUTED);
            ctx.drawTextWithShadow(tr, itemName, x + 28, curY + 3, TEXT_MAIN);
            curY += 14;
        }
    }

    private void renderTargetHud(DrawContext ctx, MinecraftClient client, TextRenderer tr, int screenW) {
        Entity targetEntity = client.targetedEntity;
        if (!(targetEntity instanceof LivingEntity target)) return;

        int width = 114, height = 34, x = screenW - width - 14, y = 26;
        drawRoundedPanel(ctx, x, y - 15, 46, 13, BG_HEADER, BORDER_SUBTLE);
        drawDot(ctx, x + 5, y - 10, ACCENT_RED);
        ctx.drawTextWithShadow(tr, "Target", x + 12, y - 12, TEXT_MAIN);

        drawRoundedPanel(ctx, x, y, width, height, BG_BODY, BORDER_SUBTLE);
        if (target instanceof AbstractClientPlayerEntity playerTarget) {
            PlayerSkinDrawer.draw(ctx, playerTarget.getSkinTextures(), x + 4, y + 4, 20);
        } else {
            ctx.fill(x + 4, y + 4, x + 24, y + 24, 0xFF252023);
        }

        String targetName = target.getName().getString();
        if (targetName.length() > 12) targetName = targetName.substring(0, 12);
        float hp = target.getHealth();
        float hpRatio = Math.min(1f, Math.max(0f, hp / Math.max(1f, target.getMaxHealth())));

        ctx.drawTextWithShadow(tr, targetName, x + 28, y + 5, TEXT_MAIN);
        ctx.drawTextWithShadow(tr, String.format("%.1f HP", hp), x + 28, y + 15, ACCENT_RED);

        int barX = x + 4, barY = y + 27, barW = width - 8, barH = 3;
        ctx.fill(barX, barY, barX + barW, barY + barH, 0xFF221C1F);
        int filledW = (int) (barW * hpRatio);
        if (filledW > 0) drawHorizontalGradient(ctx, barX, barY, filledW, barH, ACCENT_DARK, ACCENT_RED);
    }

    private void drawDot(DrawContext ctx, int x, int y, int color) { ctx.fill(x, y, x + 4, y + 4, color); }

    private void drawRoundedPanel(DrawContext ctx, int x, int y, int w, int h, int bgColor, int borderColor) {
        ctx.fill(x + 1, y, x + w - 1, y + h, bgColor);
        ctx.fill(x, y + 1, x + 1, y + h - 1, bgColor);
        ctx.fill(x + w - 1, y + 1, x + w, y + h - 1, bgColor);
        if (borderColor != 0) {
            ctx.fill(x + 1, y, x + w - 1, y + 1, borderColor);
            ctx.fill(x + 1, y + h - 1, x + w - 1, y + h, borderColor);
            ctx.fill(x, y + 1, x + 1, y + h - 1, borderColor);
            ctx.fill(x + w - 1, y + 1, x + w, y + h - 1, borderColor);
        }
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
