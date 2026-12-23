package dev.tmdungeons;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.Map;

public class EditorScreen extends Screen {
    private final Map<String, int[]> boxes = new HashMap<>();
    private String selected;
    private boolean dragging;
    private double grabX, grabY;

    private final Screen parent;

    public EditorScreen(Screen parent) {
        super(Text.literal("Dungeon HUD Editor"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("Capture"), btn -> {
            Tracker.capture(client);
            btn.setMessage(Text.literal("Saved!"));
        }).dimensions(width / 2 - 104, height - 26, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Back"), btn -> close())
            .dimensions(width / 2 + 4, height - 26, 100, 20).build());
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
            "Drag: move | Scroll: resize | Right-click: on/off",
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
    public void close() { Mod.config.save(); client.setScreen(parent); }

    @Override
    public boolean shouldPause() { return false; }
}
