package dev.tmdungeons;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

public class ColorScreen extends Screen {
    private static final String[] TARGETS = {"Text", "Title", "Border", "Background"};
    private static final String[] CHANNELS = {"Red", "Green", "Blue", "Opacity"};
    private static final int[] SHIFTS = {16, 8, 0, 24};
    private static final int[] PRESETS = {0xFFFFFF, 0xFF5555, 0xFFAA00, 0xFFFF55, 0x55FF55, 0x55FFFF, 0x5555FF, 0xFF55FF, 0x000000};
    private static final String[] PRESET_NAMES = {"Wht", "Red", "Org", "Yel", "Grn", "Aqu", "Blu", "Pnk", "Blk"};

    private final Screen parent;
    private final String name;
    private int target;

    public ColorScreen(Screen parent, String name) {
        super(Text.literal("Colors"));
        this.parent = parent;
        this.name = name;
    }

    private Config.Widget widget() { return Mod.config.widgets.get(name); }

    private int get() {
        var w = widget();
        return switch (target) { case 0 -> w.textColor; case 1 -> w.accentColor; case 2 -> w.borderColor; default -> w.bgColor; };
    }

    private void set(int color) {
        var w = widget();
        switch (target) {
            case 0 -> w.textColor = color;
            case 1 -> w.accentColor = color;
            case 2 -> w.borderColor = color;
            default -> w.bgColor = color;
        }
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> action.run()).dimensions(x, y, w, 18).build());
    }

    @Override
    protected void init() {
        var w = widget();
        int left = width / 2 - 154;
        for (int i = 0; i < 4; i++) {
            int t = i;
            button((target == i ? "> " : "") + TARGETS[i], left + i * 78, 24, 74, () -> { target = t; clearAndInit(); });
        }
        for (int i = 0; i < 4; i++) {
            if (i == 3 && target != 3) continue;
            addDrawableChild(new Channel(width / 2 - 100, 48 + i * 20, i));
        }
        for (int i = 0; i < PRESETS.length; i++) {
            int rgb = PRESETS[i];
            button(PRESET_NAMES[i], left + i * 34, 130, 32, () -> { set((get() & 0xFF000000) | rgb); clearAndInit(); });
        }
        button("Rainbow: " + (w.rainbow ? "ON" : "OFF"), left, 154, 100, () -> { w.rainbow = !w.rainbow; clearAndInit(); });
        button("Title: " + (w.title ? "ON" : "OFF"), left + 104, 154, 100, () -> { w.title = !w.title; clearAndInit(); });
        button("Border: " + (w.border ? "ON" : "OFF"), left + 208, 154, 100, () -> { w.border = !w.border; clearAndInit(); });
        button("Background: " + (w.background ? "ON" : "OFF"), left, 176, 100, () -> { w.background = !w.background; clearAndInit(); });
        button("Copy to all", left + 104, 176, 100, () -> Mod.config.widgets.values().forEach(o -> {
            o.textColor = w.textColor; o.accentColor = w.accentColor; o.borderColor = w.borderColor;
            o.bgColor = w.bgColor; o.rainbow = w.rainbow; o.title = w.title;
            o.border = w.border; o.background = w.background;
        }));
        button("Back", left + 208, 176, 100, this::close);
    }

    private class Channel extends SliderWidget {
        private final int channel;

        Channel(int x, int y, int channel) {
            super(x, y, 200, 18, Text.empty(), ((get() >>> SHIFTS[channel]) & 255) / 255.0);
            this.channel = channel;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal(CHANNELS[channel] + ": " + (int) Math.round(value * 255)));
        }

        @Override
        protected void applyValue() {
            int shift = SHIFTS[channel];
            set((get() & ~(255 << shift)) | ((int) Math.round(value * 255) << shift));
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, name + " colors", width / 2, 10, 0xFFFFFFFF);
        var saved = widget();
        float x = saved.x, y = saved.y, scale = saved.scale;
        saved.x = .02f; saved.y = .04f; saved.scale = .8f;
        Hud.draw(ctx, name, saved, true);
        saved.x = x; saved.y = y; saved.scale = scale;
    }

    @Override
    public void close() {
        Mod.config.save();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() { return false; }
}
