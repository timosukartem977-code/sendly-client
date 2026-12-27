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
    private static final float HUD_SCALE = 0.74f;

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

        HudRenderCallback.EVENT.register(this::renderSmoothHud);
    }

    private void renderSmoothHud(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        TextRenderer tr = client.textRenderer;
        int sw = (int) (client.getWindow().getScaledWidth() / HUD_SCALE);
        int sh = (int) (client.getWindow().getScaledHeight() / HUD_SCALE);

        context.getMatrices().push();
        context.getMatrices().scale(HUD_SCALE, HUD_SCALE, 1.0f);

        if (SendlyFeatures.isEnabled("Watermark")) renderSmoothWatermark(context, client, tr, sw);
        if (SendlyFeatures.isEnabled("ActiveList")) renderActiveList(context, tr, sw);
        if (SendlyFeatures.isEnabled("TargetHUD")) renderTargetHud(context, client, tr, sw, sh);
        if (SendlyFeatures.isEnabled("TotemCounter")) renderTotemCounter(context, client, tr, sw, sh);
        if (SendlyFeatures.isEnabled("ArmorHUD")) renderArmorHud(context, client, tr, sw, sh);
        if (SendlyFeatures.isEnabled("Cooldowns")) renderCooldowns(context, client, tr, sw, sh);
        if (SendlyFeatures.isEnabled("Potions")) renderPotions(context, client, tr, sh);
        if (SendlyFeatures.isEnabled("Keystrokes")) renderKeystrokes(context, client, tr, sh);

        context.getMatrices().pop();
    }

    // 1. ГЛАДКА ВЕРХНЯ ВАТЕРМАРКА-ПІГУЛКА ПО ЦЕНТРУ
    private void renderSmoothWatermark(DrawContext ctx, MinecraftClient client, TextRenderer tr, int sw) {
        BlockPos pos = client.player.getBlockPos();
        String name = client.player.getName().getString();
        String rest = String.format("  •  %d FPS  •  %d %d %d  •  %s  •  %d ms",
                client.getCurrentFps(),
                pos.getX(), pos.getY(), pos.getZ(),
                LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
                getPing(client));

        int logoW = tr.getWidth("D");
        int totalW = 10 + logoW + 8 + 12 + 6 + tr.getWidth(name + rest) + 10;
        int x = (sw - totalW) / 2;
        int y = 26;

        SendlyFeatures.drawSmoothCard(ctx, x, y, totalW, 18, 9.0f, SendlyFeatures.BG_DARK, SendlyFeatures.BORDER_SUBTLE);
        ctx.drawTextWithShadow(tr, "D", x + 10, y + 5, SendlyFeatures.ACCENT_RED);

        PlayerSkinDrawer.draw(ctx, client.player.getSkinTextures(), x + 10 + logoW + 7, y + 3, 12);

        int textX = x + 10 + logoW + 7 + 12 + 6;
        ctx.drawTextWithShadow(tr, name, textX, y + 5, SendlyFeatures.TEXT_MAIN);
        ctx.drawTextWithShadow(tr, rest, textX + tr.getWidth(name), y + 5, SendlyFeatures.TEXT_MUTED);
    }

    // 2. ACTIVE LIST (Зліва зверху як Hotkeys)
    private void renderActiveList(DrawContext ctx, TextRenderer tr, int sw) {
        int x = (int) (sw * 0.21f);
        int y = 62;
        int w = 108;

        SendlyFeatures.drawSmoothCard(ctx, x, y, w, 16, 6.0f, SendlyFeatures.BG_CARD, SendlyFeatures.BORDER_SUBTLE);
        SendlyFeatures.drawRoundedPolygon(ctx, x + 6, y + 6, 4.5f, 4.5f, 2.25f, SendlyFeatures.ACCENT_RED);
        ctx.drawTextWithShadow(tr, "Hotkeys", x + 14, y + 4, SendlyFeatures.TEXT_MAIN);

        int curY = y + 18;
        for (SendlyFeatures.ModuleInfo mod : SendlyFeatures.getModules()) {
            if (!SendlyFeatures.isEnabled(mod.name()) || mod.category().equals("HUD")) continue;
            SendlyFeatures.drawSmoothCard(ctx, x, curY, w, 15, 5.0f, SendlyFeatures.BG_DARK, 0);
            String key = mod.keyLabel().equals("NONE") ? "ON" : mod.keyLabel();
            ctx.drawTextWithShadow(tr, key, x + 7, curY + 4, SendlyFeatures.ACCENT_RED);
            ctx.drawTextWithShadow(tr, mod.name(), x + 38, curY + 4, SendlyFeatures.TEXT_MAIN);
            curY += 16;
        }
    }
    // 3. ГЛАДКИЙ TARGET HUD (Справа зверху, як на вашому фото)
    private void renderTargetHud(DrawContext ctx, MinecraftClient client, TextRenderer tr, int sw, int sh) {
        Entity targetEntity = client.targetedEntity;
        if (!(targetEntity instanceof LivingEntity target)) return;

        int w = 122, h = 34;
        int x = sw - w - 16;
        int y = 26;

        SendlyFeatures.drawSmoothCard(ctx, x, y, w, h, 7.0f, SendlyFeatures.BG_DARK, SendlyFeatures.BORDER_SUBTLE);

        if (target instanceof AbstractClientPlayerEntity playerTarget) {
            PlayerSkinDrawer.draw(ctx, playerTarget.getSkinTextures(), x + 6, y + 6, 22);
        } else {
            SendlyFeatures.drawRoundedPolygon(ctx, x + 6, y + 6, 22, 22, 4.0f, SendlyFeatures.BG_ELEVATED);
        }

        String name = target.getName().getString();
        if (name.length() > 13) name = name.substring(0, 13);
        float hp = target.getHealth();
        float ratio = Math.min(1f, Math.max(0f, hp / Math.max(1f, target.getMaxHealth())));

        ctx.drawTextWithShadow(tr, name, x + 33, y + 6, SendlyFeatures.TEXT_MAIN);
        ctx.drawTextWithShadow(tr, String.format("%.1f HP", hp), x + 33, y + 16, SendlyFeatures.ACCENT_RED);

        int barX = x + 33, barY = y + 26, barW = w - 40;
        SendlyFeatures.drawRoundedPolygon(ctx, barX, barY, barW, 3.5f, 1.75f, SendlyFeatures.BG_ELEVATED);
        float fillW = barW * ratio;
        if (fillW > 1.0f) {
            SendlyFeatures.drawSmoothGradient(ctx, barX, barY, fillW, 3.5f, SendlyFeatures.ACCENT_DARK, SendlyFeatures.ACCENT_RED);
        }
    }

    // 4. TOTEM COUNTER
    private void renderTotemCounter(DrawContext ctx, MinecraftClient client, TextRenderer tr, int sw, int sh) {
        int totems = SendlyFeatures.countTotems(client);
        int x = sw / 2 - 14;
        int y = sh - 68;
        SendlyFeatures.drawSmoothCard(ctx, x, y, 28, 22, 6.0f, SendlyFeatures.BG_DARK,
                totems <= 1 ? SendlyFeatures.ACCENT_RED : SendlyFeatures.BORDER_SUBTLE);
        ctx.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), x + 6, y + 2);
        String countStr = String.valueOf(totems);
        ctx.drawTextWithShadow(tr, countStr, x + 25 - tr.getWidth(countStr), y + 13,
                totems <= 1 ? SendlyFeatures.ACCENT_RED : SendlyFeatures.TEXT_MAIN);
    }

    // 5. ARMOR HUD
    private void renderArmorHud(DrawContext ctx, MinecraftClient client, TextRenderer tr, int sw, int sh) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int startX = sw / 2 + 112;
        int y = sh - 28;
        for (int i = 0; i < slots.length; i++) {
            ItemStack stack = client.player.getEquippedStack(slots[i]);
            if (stack.isEmpty()) continue;
            int x = startX + i * 24;
            SendlyFeatures.drawSmoothCard(ctx, x, y, 22, 23, 5.0f, SendlyFeatures.BG_DARK, SendlyFeatures.BORDER_SUBTLE);
            ctx.drawItem(stack, x + 3, y + 1);
            if (stack.isDamageable()) {
                int pct = Math.max(0, (int) (((stack.getMaxDamage() - stack.getDamage()) / (float) stack.getMaxDamage()) * 100));
                String s = pct + "%";
                ctx.drawTextWithShadow(tr, s, x + (22 - tr.getWidth(s)) / 2, y + 14,
                        pct < 25 ? SendlyFeatures.ACCENT_RED : SendlyFeatures.TEXT_MUTED);
            }
        }
    }

    // 6. COOLDOWNS
    private void renderCooldowns(DrawContext ctx, MinecraftClient client, TextRenderer tr, int sw, int sh) {
        List<ItemStack> active = new ArrayList<>();
        for (Item item : TRACKED_COOLDOWN_ITEMS) {
            ItemStack stack = new ItemStack(item);
            if (client.player.getItemCooldownManager().isCoolingDown(stack)) active.add(stack);
        }
        if (active.isEmpty()) return;

        int w = 118, x = (int) (sw * 0.65f), y = (int) (sh * 0.52f);
        SendlyFeatures.drawSmoothCard(ctx, x, y, w, 16, 6.0f, SendlyFeatures.BG_CARD, SendlyFeatures.BORDER_SUBTLE);
        SendlyFeatures.drawRoundedPolygon(ctx, x + 6, y + 6, 4.5f, 4.5f, 2.25f, SendlyFeatures.ACCENT_RED);
        ctx.drawTextWithShadow(tr, "Cooldowns", x + 14, y + 4, SendlyFeatures.TEXT_MAIN);

        int curY = y + 18;
        float tickDelta = client.getRenderTickCounter().getTickDelta(false);
        for (ItemStack stack : active) {
            float progress = client.player.getItemCooldownManager().getCooldownProgress(stack, tickDelta);
            int sec = Math.max(1, (int) Math.ceil(progress * 15.0f));
            SendlyFeatures.drawSmoothCard(ctx, x, curY, w, 15, 5.0f, SendlyFeatures.BG_DARK, 0);
            ctx.drawTextWithShadow(tr, sec + "с", x + 7, curY + 4, SendlyFeatures.TEXT_MUTED);
            ctx.drawTextWithShadow(tr, stack.getName().getString(), x + 30, curY + 4, SendlyFeatures.TEXT_MAIN);
            curY += 16;
        }
    }

    // 7. POTIONS
    private void renderPotions(DrawContext ctx, MinecraftClient client, TextRenderer tr, int sh) {
        Collection<StatusEffectInstance> effects = client.player.getStatusEffects();
        if (effects.isEmpty()) return;

        int w = 118, x = 14, y = (int) (sh * 0.40f);
        SendlyFeatures.drawSmoothCard(ctx, x, y, w, 16, 6.0f, SendlyFeatures.BG_CARD, SendlyFeatures.BORDER_SUBTLE);
        SendlyFeatures.drawRoundedPolygon(ctx, x + 6, y + 6, 4.5f, 4.5f, 2.25f, SendlyFeatures.ACCENT_RED);
        ctx.drawTextWithShadow(tr, "Potions", x + 14, y + 4, SendlyFeatures.TEXT_MAIN);

        int curY = y + 18;
        for (StatusEffectInstance effect : effects) {
            String name = effect.getEffectType().value().getName().getString();
            int sec = effect.getDuration() / 20;
            String time = (sec >= 60) ? (sec / 60) + "м " + (sec % 60) + "с" : sec + "с";
            SendlyFeatures.drawSmoothCard(ctx, x, curY, w, 15, 5.0f, SendlyFeatures.BG_DARK, 0);
            ctx.drawTextWithShadow(tr, time, x + 7, curY + 4, SendlyFeatures.TEXT_MUTED);
            ctx.drawTextWithShadow(tr, name, x + 38, curY + 4, SendlyFeatures.TEXT_MAIN);
            curY += 16;
        }
    }

    // 8. KEYSTROKES + CPS
    private void renderKeystrokes(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int sh) {
        int x = 14, y = sh - 76, s = 20, g = 2;
        drawKey(ctx, tr, "W", x + s + g, y, s, 20, mc.options.forwardKey.isPressed());
        drawKey(ctx, tr, "A", x, y + s + g, s, 20, mc.options.leftKey.isPressed());
        drawKey(ctx, tr, "S", x + s + g, y + s + g, s, 20, mc.options.backKey.isPressed());
        drawKey(ctx, tr, "D", x + (s + g) * 2, y + s + g, s, 20, mc.options.rightKey.isPressed());

        int halfW = (s * 3 + g * 2 - g) / 2;
        drawKey(ctx, tr, "LMB " + SendlyFeatures.getLeftCps(), x, y + (s + g) * 2, halfW, 16, mc.options.attackKey.isPressed());
        drawKey(ctx, tr, "RMB " + SendlyFeatures.getRightCps(), x + halfW + g, y + (s + g) * 2, halfW, 16, mc.options.useKey.isPressed());
    }

    private void drawKey(DrawContext ctx, TextRenderer tr, String label, int x, int y, int w, int h, boolean pressed) {
        SendlyFeatures.drawSmoothCard(ctx, x, y, w, h, 5.0f,
                pressed ? SendlyFeatures.ACCENT_DARK : SendlyFeatures.BG_DARK,
                pressed ? SendlyFeatures.ACCENT_RED : SendlyFeatures.BORDER_SUBTLE);
        int tw = tr.getWidth(label);
        ctx.drawTextWithShadow(tr, label, x + (w - tw) / 2, y + (h - 8) / 2,
                pressed ? SendlyFeatures.ACCENT_RED : SendlyFeatures.TEXT_MAIN);
    }

    private int getPing(MinecraftClient client) {
        if (client.getNetworkHandler() == null || client.player == null) return 0;
        PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        return entry != null ? entry.getLatency() : 0;
    }
}
