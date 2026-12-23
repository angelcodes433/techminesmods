package dev.tmdungeons;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class Mod implements ClientModInitializer {
    public static Config config;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        var category = KeyBinding.Category.create(Identifier.of("techmines_dungeons", "keys"));
        KeyBinding edit = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.tmd.editor", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        KeyBinding mode = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.tmd.mode", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, category));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Tracker.tick(mc);
            while (edit.wasPressed()) mc.setScreen(new EditorScreen());
            while (mode.wasPressed()) {
                config.mode = switch (config.mode) { case "AUTO" -> "ON"; case "ON" -> "OFF"; default -> "AUTO"; };
                config.save();
                if (mc.player != null) mc.player.sendMessage(Text.literal("Dungeon HUD: " + config.mode), true);
            }
        });

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) Tracker.onMessage(message.getString());
        });

        HudElementRegistry.addLast(Identifier.of("techmines_dungeons", "hud"), (ctx, ticks) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (!Tracker.inDungeon || mc.options.hudHidden || mc.currentScreen instanceof EditorScreen) return;
            config.widgets.forEach((name, w) -> { if (w.enabled) Hud.draw(ctx, name, w, false); });
        });
    }
}
