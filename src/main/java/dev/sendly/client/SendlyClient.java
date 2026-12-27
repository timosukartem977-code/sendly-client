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
    private static final float HUD_SCALE = 0.80f;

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

        HudRenderCallback.EVENT.register(this::renderSplitHud);
    }

    private void renderSplitHud(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        TextRenderer tr = client.textRenderer;
        int sw = (int) (client.getWindow().getScaledWidth() / HUD_SCALE);
        int sh = (int) (client.getWindow().getScaledHeight() / HUD_SCALE);

        context.getMatrices().push();
        context.getMatrices().scale(HUD_SCALE, HUD_SCALE, 1.0f);

        if (SendlyFeatures.isEnabled("Watermark")) renderSplitWatermark(context, client, tr);
        if (SendlyFeatures.isEnabled("ActiveList")) renderActiveList(context, tr, sw);
        if (SendlyFeatures.isEnabled("TargetHUD")) renderTargetHud(context, client, tr, sw, sh);
        if (SendlyFeatures.isEnabled("TotemCounter")) renderTotemCounter(context, client, tr, sw, sh);
        if (SendlyFeatures.isEnabled("ArmorHUD")) renderArmorHud(context, client, tr, sw, sh);
        if (SendlyFeatures.isEnabled("Cooldowns")) renderCooldowns(context, client, tr, sw, sh);
        if (SendlyFeatures.isEnabled("Potions")) renderPotions(context, client, tr, sh);
        if (SendlyFeatures.isEnabled("Keystrokes")) renderKeystrokes(context, client, tr, sh);

        context.getMatrices().pop();
    }

    // 1. SPLIT-BADGE WATERMARK (Червоний бейдж + розділена інформаційна панель)
    private void renderSplitWatermark(DrawContext ctx, MinecraftClient client, TextRenderer tr) {
        SendlyFeatures.drawCard(ctx, 10, 10, 20, 18, SendlyFeatures.ACCENT_RED, 0);
        ctx.drawTextWithShadow(tr, "S", 17, 15, SendlyFeatures.TEXT_MAIN);

        BlockPos pos = client.player.getBlockPos();
        String info = String.format("%s  |  %d FPS  |  %dms  |  %d %d %d  |  %s",
                client.player.getName().getString(),
                client.getCurrentFps(),
                getPing(client),
                pos.getX(), pos.getY(), pos.getZ(),
                LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));

        int infoW = tr.getWidth(info) + 14;
        SendlyFeatures.drawCard(ctx, 33, 10, infoW, 18, SendlyFeatures.BG_DARK, SendlyFeatures.BORDER_SUBTLE);
        ctx.drawTextWithShadow(tr, info, 40, 15, SendlyFeatures.TEXT_MAIN);
    }

    // 2. ACTIVE LIST (Справа зверху з бічним червоним маркером)
    private void renderActiveList(DrawContext ctx, TextRenderer tr, int sw) {
        int y = 10;
        for (SendlyFeatures.ModuleInfo mod : SendlyFeatures.getModules()) {
            if (!SendlyFeatures.isEnabled(mod.name()) || mod.category().equals("HUD")) continue;
            String label = mod.name();
            int w = tr.getWidth(label) + 12;
            int x = sw - w - 10;
            SendlyFeatures.drawCard(ctx, x, y, w, 14, SendlyFeatures.BG_DARK, 0);
            ctx.fill(x + w - 2, y + 2, x + w, y + 12, SendlyFeatures.ACCENT_RED);
            ctx.drawTextWithShadow(tr, label, x + 5, y + 3, SendlyFeatures.TEXT_MAIN);
            y += 15;
        }
    }

    // 3. TARGET HUD (Справа від прицілу, з аватаркою в рамці та подвійною смужкою HP)
    private void renderTargetHud(DrawContext ctx, MinecraftClient client, TextRenderer tr, int sw, int sh) {
        Entity targetEntity = client.targetedEntity;
        if (!(targetEntity instanceof LivingEntity target)) return;

        int w = 126, h = 36;
        int x = sw / 2 + 18;
        int y = sh / 2 + 12;

        SendlyFeatures.drawCard(ctx, x, y, w, h, SendlyFeatures.BG_DARK, SendlyFeatures.BORDER_SUBTLE);
        SendlyFeatures.drawCard(ctx, x + 5, y + 5, 24, 24, SendlyFeatures.BG_ELEVATED, SendlyFeatures.ACCENT_RED);

        if (target instanceof AbstractClientPlayerEntity playerTarget) {
            PlayerSkinDrawer.draw(ctx, playerTarget.getSkinTextures(), x + 7, y + 7, 20);
        }

        String name = target.getName().getString();
        if (name.length() > 12) name = name.substring(0, 12);
        float hp = target.getHealth();
        float maxHp = Math.max(1f, target.getMaxHealth());
        float ratio = Math.min(1f, Math.max(0f, hp / maxHp));

        ctx.drawTextWithShadow(tr, name, x + 34, y + 6, SendlyFeatures.TEXT_MAIN);
        String hpStr = String.format("%.1f HP", hp);
        ctx.drawTextWithShadow(tr, hpStr, x + 34, y + 16, SendlyFeatures.ACCENT_RED);

        int barX = x + 34, barY = y + 26, barW = w - 40;
        ctx.fill(barX, barY, barX + barW, barY + 4, SendlyFeatures.BG_ELEVATED);
        int fillW = (int) (barW * ratio);
        if (fillW > 0) SendlyFeatures.drawGradient(ctx, barX, barY, fillW, 4, SendlyFeatures.ACCENT_DARK, SendlyFeatures.ACCENT_RED);
    }

    // 4. TOTEM COUNTER (Над хотбаром)
    private void renderTotemCounter(DrawContext ctx, MinecraftClient client, TextRenderer tr, int sw, int sh) {
        int totems = SendlyFeatures.countTotems(client);
        int x = sw / 2 - 14;
        int y = sh - 66;
        SendlyFeatures.drawCard(ctx, x, y, 28, 22, SendlyFeatures.BG_DARK,
                totems <= 1 ? SendlyFeatures.ACCENT_RED : SendlyFeatures.BORDER_SUBTLE);
        ctx.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), x + 6, y + 2);
        String countStr = String.valueOf(totems);
        ctx.drawTextWithShadow(tr, countStr, x + 26 - tr.getWidth(countStr), y + 13,
                totems <= 1 ? SendlyFeatures.ACCENT_RED : SendlyFeatures.TEXT_MAIN);
    }

    // 5. ARMOR HUD (Справа від хотбару)
    private void renderArmorHud(DrawContext ctx, MinecraftClient client, TextRenderer tr, int sw, int sh) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int startX = sw / 2 + 106;
        int y = sh - 28;
        for (int i = 0; i < slots.length; i++) {
            ItemStack stack = client.player.getEquippedStack(slots[i]);
            if (stack.isEmpty()) continue;
            int x = startX + i * 23;
            SendlyFeatures.drawCard(ctx, x, y, 21, 23, SendlyFeatures.BG_DARK, SendlyFeatures.BORDER_SUBTLE);
            ctx.drawItem(stack, x + 2, y + 1);
            if (stack.isDamageable()) {
                int pct = Math.max(0, (int) (((stack.getMaxDamage() - stack.getDamage()) / (float) stack.getMaxDamage()) * 100));
                String s = pct + "%";
                ctx.drawTextWithShadow(tr, s, x + (21 - tr.getWidth(s)) / 2, y + 14,
                        pct < 25 ? SendlyFeatures.ACCENT_RED : SendlyFeatures.TEXT_MUTED);
            }
        }
    }

    // 6. COOLDOWNS (Справа по центру)
    private void renderCooldowns(DrawContext ctx, MinecraftClient client, TextRenderer tr, int sw, int sh) {
        List<ItemStack> active = new ArrayList<>();
        for (Item item : TRACKED_COOLDOWN_ITEMS) {
            ItemStack stack = new ItemStack(item);
            if (client.player.getItemCooldownManager().isCoolingDown(stack)) active.add(stack);
        }
        if (active.isEmpty()) return;

        int w = 118, x = sw - w - 10, y = sh / 2;
        SendlyFeatures.drawCard(ctx, x, y, w, 16, SendlyFeatures.BG_CARD, SendlyFeatures.BORDER_SUBTLE);
        ctx.fill(x + 5, y + 5, x + 8, y + 11, SendlyFeatures.ACCENT_RED);
        ctx.drawTextWithShadow(tr, "COOLDOWNS", x + 12, y + 4, SendlyFeatures.TEXT_MAIN);

        int curY = y + 18;
        float tickDelta = client.getRenderTickCounter().getTickDelta(false);
        for (ItemStack stack : active) {
            float progress = client.player.getItemCooldownManager().getCooldownProgress(stack, tickDelta);
            int sec = Math.max(1, (int) Math.ceil(progress * 15.0f));
            SendlyFeatures.drawCard(ctx, x, curY, w, 15, SendlyFeatures.BG_DARK, 0);
            ctx.drawTextWithShadow(tr, stack.getName().getString(), x + 6, curY + 4, SendlyFeatures.TEXT_MAIN);
            String t = sec + "s";
            ctx.drawTextWithShadow(tr, t, x + w - tr.getWidth(t) - 6, curY + 4, SendlyFeatures.ACCENT_RED);
            curY += 16;
        }
    }

    // 7. POTIONS (Зліва по центру)
    private void renderPotions(DrawContext ctx, MinecraftClient client, TextRenderer tr, int sh) {
        Collection<StatusEffectInstance> effects = client.player.getStatusEffects();
        if (effects.isEmpty()) return;

        int w = 118, x = 10, y = sh / 2 - 30;
        SendlyFeatures.drawCard(ctx, x, y, w, 16, SendlyFeatures.BG_CARD, SendlyFeatures.BORDER_SUBTLE);
        ctx.fill(x + 5, y + 5, x + 8, y + 11, SendlyFeatures.ACCENT_RED);
        ctx.drawTextWithShadow(tr, "POTIONS", x + 12, y + 4, SendlyFeatures.TEXT_MAIN);

        int curY = y + 18;
        for (StatusEffectInstance effect : effects) {
            String name = effect.getEffectType().value().getName().getString();
            int sec = effect.getDuration() / 20;
            String time = String.format("%d:%02d", sec / 60, sec % 60);
            SendlyFeatures.drawCard(ctx, x, curY, w, 15, SendlyFeatures.BG_DARK, 0);
            ctx.drawTextWithShadow(tr, name, x + 6, curY + 4, SendlyFeatures.TEXT_MAIN);
            ctx.drawTextWithShadow(tr, time, x + w - tr.getWidth(time) - 6, curY + 4, SendlyFeatures.TEXT_MUTED);
            curY += 16;
        }
    }

    // 8. KEYSTROKES + CPS (Зліва знизу)
    private void renderKeystrokes(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int sh) {
        int x = 10, y = sh - 74, s = 20, g = 2;
        drawKey(ctx, tr, "W", x + s + g, y, s, 20, mc.options.forwardKey.isPressed());
        drawKey(ctx, tr, "A", x, y + s + g, s, 20, mc.options.leftKey.isPressed());
        drawKey(ctx, tr, "S", x + s + g, y + s + g, s, 20, mc.options.backKey.isPressed());
        drawKey(ctx, tr, "D", x + (s + g) * 2, y + s + g, s, 20, mc.options.rightKey.isPressed());

        int halfW = (s * 3 + g * 2 - g) / 2;
        drawKey(ctx, tr, "LMB " + SendlyFeatures.getLeftCps(), x, y + (s + g) * 2, halfW, 16, mc.options.attackKey.isPressed());
        drawKey(ctx, tr, "RMB " + SendlyFeatures.getRightCps(), x + halfW + g, y + (s + g) * 2, halfW, 16, mc.options.useKey.isPressed());
    }

    private void drawKey(DrawContext ctx, TextRenderer tr, String label, int x, int y, int w, int h, boolean pressed) {
        SendlyFeatures.drawCard(ctx, x, y, w, h,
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

