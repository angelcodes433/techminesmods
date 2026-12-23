package dev.tmdungeons;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class Mod implements ClientModInitializer {
    public static Config config;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        var category = KeyBinding.Category.create(Identifier.of("techmines_dungeons", "keys"));
        KeyBinding menu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.tmd.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, category));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Tracker.tick(mc);
            while (menu.wasPressed()) mc.setScreen(new MenuScreen());
        });

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) Tracker.onMessage(message.getString());
        });

        HudElementRegistry.addLast(Identifier.of("techmines_dungeons", "hud"), (ctx, ticks) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (!config.enabled || !Tracker.inDungeon || mc.options.hudHidden
                    || mc.currentScreen instanceof EditorScreen || mc.currentScreen instanceof ColorScreen) return;
            config.widgets.forEach((name, w) -> { if (w.enabled) Hud.draw(ctx, name, w, false); });
        });
    }
}
