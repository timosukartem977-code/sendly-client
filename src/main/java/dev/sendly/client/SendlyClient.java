package com.example.sendly;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class SendlyClient implements ClientModInitializer {

    private static final int RED   = 0xFFE53935;
    private static final int BG    = 0xB4101014;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int Y     = 20;   // відступ зверху
    private static final int H     = 18;   // висота панелі
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private static boolean enabled = true;
    private static KeyBinding toggleKey;

    @Override
    public void onInitializeClient() {
        // Right Shift вмикає/вимикає панель
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.sendly.toggle", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT, "category.sendly"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.wasPressed()) enabled = !enabled;
        });

        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (!enabled || mc.player == null || mc.options.hudHidden) return;
            renderBar(
