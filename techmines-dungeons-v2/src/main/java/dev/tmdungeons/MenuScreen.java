package dev.tmdungeons;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    public MenuScreen() { super(Text.literal("TechMines Dungeons")); }

    private static String onOff(boolean b) { return b ? "§aON" : "§cOFF"; }

    private ButtonWidget button(String label, int x, int y, int w, Runnable action) {
        return addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> action.run())
            .dimensions(x, y, w, 18).build());
    }

    private void toggle(String label, int x, int y, int w, Runnable action) {
        button(label, x, y, w, () -> { action.run(); Mod.config.save(); clearAndInit(); });
    }

    @Override
    protected void init() {
        Config c = Mod.config;
        int left = width / 2 - 155, y = 24;
        for (var e : c.widgets.entrySet()) {
            var w = e.getValue();
            toggle(e.getKey() + ": " + onOff(w.enabled), left, y, 150, () -> w.enabled = !w.enabled);
            button("Colors", left + 154, y, 50, () -> client.setScreen(new ColorScreen(this, e.getKey())));
            y += 20;
        }
        int right = left + 210;
        toggle("HUD: " + onOff(c.enabled), right, 24, 100, () -> c.enabled = !c.enabled);
        toggle("Mode: " + c.mode, right, 44, 100,
            () -> c.mode = switch (c.mode) { case "AUTO" -> "ON"; case "ON" -> "OFF"; default -> "AUTO"; });
        toggle("HP alert: " + onOff(c.lowHealthWarning), right, 64, 100, () -> c.lowHealthWarning = !c.lowHealthWarning);
        toggle("Time alert: " + onOff(c.lowTimeWarning), right, 84, 100, () -> c.lowTimeWarning = !c.lowTimeWarning);
        button("Move / resize", right, 104, 100, () -> client.setScreen(new EditorScreen(this)));
        button("Patterns", right, 124, 100, () -> client.setScreen(new PatternScreen(this)));
        toggle("Reset all", right, 144, 100, () -> { c.widgets.clear(); c.addDefaults(); });
        button("Done", right, 184, 100, this::close);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "TechMines Dungeons", width / 2, 10, 0xFFFF55FF);
    }

    @Override
    public boolean shouldPause() { return false; }
}
