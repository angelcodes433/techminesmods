package dev.tmdungeons;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

public class EditorScreen extends Screen {
    private final Map<String, int[]> boxes = new HashMap<>();
    private String selected;
    private boolean dragging;
    private double grabX, grabY;

    public EditorScreen() { super(Text.literal("Dungeon HUD Editor")); }

    @Override
    protected void init() {
        int y = height - 26, x = width / 2 - 154;
        addDrawableChild(ButtonWidget.builder(Text.literal("Patterns"), b -> client.setScreen(new PatternScreen(this)))
            .dimensions(x, y, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Capture"), b -> {
            Tracker.capture(client);
            b.setMessage(Text.literal("Saved!"));
        }).dimensions(x + 104, y, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Reset layout"), b -> {
            Mod.config.widgets.clear();
            Mod.config.addDefaults();
        }).dimensions(x + 208, y, 100, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        Mod.config.widgets.forEach((name, w) -> {
            int[] b = Hud.draw(ctx, name, w, true);
            boxes.put(name, b);
            int border = !w.enabled ? 0xFFFF3333 : name.equals(selected) ? 0xFFFFFF00 : 0xFF888888;
            ctx.drawStrokedRectangle(b[0], b[1], b[2], b[3], border);
        });
        ctx.drawCenteredTextWithShadow(textRenderer,
            "Drag: move | Scroll: resize | Right-click: on/off | C: color | B: background",
            width / 2, height - 40, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;
        for (var e : boxes.entrySet()) {
            int[] b = e.getValue();
            if (click.x() >= b[0] && click.x() <= b[0] + b[2] && click.y() >= b[1] && click.y() <= b[1] + b[3]) {
                selected = e.getKey();
                var w = Mod.config.widgets.get(selected);
                if (click.button() == 1) w.enabled = !w.enabled;
                else { dragging = true; grabX = click.x() - b[0]; grabY = click.y() - b[1]; }
                return true;
            }
        }
        selected = null;
        return false;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (dragging && selected != null) {
            var w = Mod.config.widgets.get(selected);
            w.x = (float) Math.max(0, Math.min(.98, (click.x() - grabX) / width));
            w.y = (float) Math.max(0, Math.min(.96, (click.y() - grabY) / height));
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = false;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (selected == null) return false;
        var w = Mod.config.widgets.get(selected);
        w.scale = (float) Math.max(.5, Math.min(3, w.scale + vertical * .1));
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (selected != null) {
            var w = Mod.config.widgets.get(selected);
            if (input.key() == GLFW.GLFW_KEY_C) { w.color = (w.color + 1) % Hud.COLORS.length; return true; }
            if (input.key() == GLFW.GLFW_KEY_B) { w.background = !w.background; return true; }
        }
        return super.keyPressed(input);
    }

    @Override
    public void close() { Mod.config.save(); super.close(); }

    @Override
    public boolean shouldPause() { return false; }
}
