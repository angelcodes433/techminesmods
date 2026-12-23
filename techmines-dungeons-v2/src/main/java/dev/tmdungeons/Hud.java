package dev.tmdungeons;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

import java.util.*;

public class Hud {
    static String time(long ms) { return String.format("%d:%02d", ms / 60000, ms / 1000 % 60); }

    static List<String> lines(String name, MinecraftClient mc) {
        List<String> l = new ArrayList<>();
        Config c = Mod.config;
        switch (name) {
            case "Dungeon" -> {
                l.add("Map: " + Tracker.map);
                l.add("Difficulty: " + Tracker.difficulty);
                l.add("Time left: " + Tracker.timeLeft);
                l.add("Enemies: " + Tracker.enemies);
                l.add("Waves cleared: " + Tracker.waves);
            }
            case "Timer" -> l.add(time(Tracker.elapsed));
            case "Ability" -> { if (!Tracker.ability.isEmpty()) l.add(Tracker.ability); }
            case "Booster" -> { if (!Tracker.booster.isEmpty()) l.add(Tracker.booster); }
            case "Health" -> {
                if (Tracker.maxHealth > 0) l.add(String.format("%,d / %,d (%d%%)", Tracker.health,
                    Tracker.maxHealth, Math.round(Tracker.health * 100.0 / Tracker.maxHealth)));
            }
            case "Stats" -> {
                l.add("Runs: " + c.runs);
                l.add("Deaths: " + c.deaths);
                l.add("Best: " + (c.bestMillis == 0 ? "-" : time(c.bestMillis)));
            }
            case "Loot" -> Tracker.loot.forEach((k, v) -> l.add(v + "x " + k));
            case "Party" -> {
                if (mc.world != null) mc.world.getPlayers().stream()
                    .filter(p -> p != mc.player && !p.isInvisible() && p.distanceTo(mc.player) < 32)
                    .limit(6)
                    .forEach(p -> l.add(p.getName().getString() + "  " + (int) Math.ceil(p.getHealth()) + " HP"));
            }
            case "Gear" -> {
                if (mc.player != null) for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD,
                        EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND}) {
                    ItemStack i = mc.player.getEquippedStack(s);
                    if (i.isDamageable()) l.add(i.getName().getString() + "  "
                        + (i.getMaxDamage() - i.getDamage()) * 100 / i.getMaxDamage() + "%");
                }
            }
        }
        return l;
    }

    static int rainbow() {
        float h = (System.currentTimeMillis() % 4000) / 4000f;
        return 0xFF000000 | (java.awt.Color.HSBtoRGB(h, .7f, 1f) & 0xFFFFFF);
    }

    private static boolean lowTime() {
        return Tracker.timeLeft.startsWith("0:");
    }

    /** Returns {x, y, width, height} in screen pixels. */
    static int[] draw(DrawContext ctx, String name, Config.Widget w, boolean preview) {
        MinecraftClient mc = MinecraftClient.getInstance();
        List<String> l = lines(name, mc);
        if (l.isEmpty()) {
            if (!preview) return new int[]{0, 0, 0, 0};
            l.add("(no data yet)");
        }
        int width = l.stream().mapToInt(mc.textRenderer::getWidth).max().orElse(0);
        if (w.title) width = Math.max(width, mc.textRenderer.getWidth(name));
        width += 8;
        int top = w.title ? 14 : 3;
        int height = top + l.size() * 10 + 2;
        int x = (int) (w.x * ctx.getScaledWindowWidth()), y = (int) (w.y * ctx.getScaledWindowHeight());

        int text = w.textColor;
        boolean danger = (name.equals("Health") && Mod.config.lowHealthWarning && Tracker.maxHealth > 0
                && Tracker.health * 100.0 / Tracker.maxHealth < 30)
            || (name.equals("Dungeon") && Mod.config.lowTimeWarning && lowTime());
        if (danger) text = 0xFFFF4444;

        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(w.scale, w.scale);
        if (w.background) ctx.fill(0, 0, width, height, w.bgColor);
        if (w.border) ctx.drawStrokedRectangle(0, 0, width, height, w.rainbow ? rainbow() : w.borderColor);
        if (w.title) ctx.drawTextWithShadow(mc.textRenderer, name, 4, 3, w.rainbow ? rainbow() : w.accentColor);
        for (int i = 0; i < l.size(); i++)
            ctx.drawTextWithShadow(mc.textRenderer, l.get(i), 4, top + i * 10, text);
        m.popMatrix();
        return new int[]{x, y, (int) (width * w.scale), (int) (height * w.scale)};
    }
}
