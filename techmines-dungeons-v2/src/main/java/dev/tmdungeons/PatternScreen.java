package dev.tmdungeons;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class PatternScreen extends Screen {
    private static final String[] LABELS = {"Server address contains", "Dungeon keyword",
        "Run complete (regex)", "Death (regex)", "Loot (regex, group 1 = item)"};
    private final Screen parent;
    private final TextFieldWidget[] fields = new TextFieldWidget[5];

    public PatternScreen(Screen parent) {
        super(Text.literal("Patterns"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Config c = Mod.config;
        String[] values = {c.server, c.keyword, c.complete, c.death, c.loot};
        for (int i = 0; i < 5; i++) {
            fields[i] = new TextFieldWidget(textRenderer, width / 2 - 150, 24 + i * 34, 300, 18, Text.literal(LABELS[i]));
            fields[i].setMaxLength(300);
            fields[i].setText(values[i]);
            addDrawableChild(fields[i]);
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Save"), b -> close())
            .dimensions(width / 2 - 50, 196, 100, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        for (int i = 0; i < 5; i++)
            ctx.drawTextWithShadow(textRenderer, LABELS[i], width / 2 - 150, 14 + i * 34, 0xFFFFFFFF);
    }

    @Override
    public void close() {
        Config c = Mod.config;
        c.server = fields[0].getText();
        c.keyword = fields[1].getText();
        c.complete = fields[2].getText();
        c.death = fields[3].getText();
        c.loot = fields[4].getText();
        c.save();
        client.setScreen(parent);
    }
}
