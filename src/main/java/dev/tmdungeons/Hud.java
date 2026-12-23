package dev.tmdungeons;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

import java.util.*;

public class Hud {
    public static final int[] COLORS = {0xFFFFFFFF, 0xFF55FFFF, 0xFF55FF55, 0xFFFFFF55, 0xFFFFAA00, 0xFFFF5555, 0xFFFF55FF};

    static String time(long ms) { return String.format("%d:%02d", ms / 60000, ms / 1000 % 60); }

    static List<String> lines(String name, MinecraftClient mc, boolean preview) {
        List<String> l = new ArrayList<>();
        Config c = Mod.config;
        switch (name) {
            case "Timer" -> l.add("Run: " + time(Tracker.elapsed));
            case "Stats" -> {
                l.add("Runs: " + c.runs);
                l.add("Deaths: " + c.deaths);
                l.add("Best: " + (c.bestMillis == 0 ? "-" : time(c.bestMillis)));
            }
            case "Loot" -> Tracker.loot.forEach((k, v) -> l.add(v + "x " + k));
            case "Boss" -> {
                if (mc.world != null) Tracker.bossBars(mc).forEach(b ->
                    l.add(Tracker.plain(b.getName().getString()) + "  " + Math.round(b.getPercent() * 100) + "%"));
            }
            case "Party" -> {
                if (mc.world != null) mc.world.getPlayers().stream()
                    .filter(p -> p != mc.player && !p.isInvisible() && p.distanceTo(mc.player) < 32)
                    .limit(6)
                    .forEach(p -> l.add(p.getName().getString() + "  " + (int) Math.ceil(p.getHealth()) + " HP"));
            }
            case "Sidebar" -> l.addAll(Tracker.sidebar);
            case "Gear" -> {
                if (mc.player != null) for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD,
                        EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND}) {
                    ItemStack i = mc.player.getEquippedStack(s);
                    if (i.isDamageable()) l.add(i.getName().getString() + "  "
                        + (i.getMaxDamage() - i.getDamage()) * 100 / i.getMaxDamage() + "%");
                }
            }
        }
        if (preview) {
            if (l.isEmpty()) l.add("(no data yet)");
            l.add(0, "[" + name + "]");
        }
        return l;
    }

    /** Returns {x, y, width, height} in screen pixels. */
    static int[] draw(DrawContext ctx, String name, Config.Widget w, boolean preview) {
        MinecraftClient mc = MinecraftClient.getInstance();
        List<String> l = lines(name, mc, preview);
        if (l.isEmpty()) return new int[]{0, 0, 0, 0};
        int width = l.stream().mapToInt(mc.textRenderer::getWidth).max().orElse(0) + 6;
        int height = l.size() * 10 + 4;
        int x = (int) (w.x * ctx.getScaledWindowWidth()), y = (int) (w.y * ctx.getScaledWindowHeight());
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(w.scale, w.scale);
        if (w.background) ctx.fill(0, 0, width, height, 0x90000000);
        int color = COLORS[Math.floorMod(w.color, COLORS.length)];
        for (int i = 0; i < l.size(); i++) ctx.drawTextWithShadow(mc.textRenderer, l.get(i), 3, 3 + i * 10, color);
        m.popMatrix();
        return new int[]{x, y, (int) (width * w.scale), (int) (height * w.scale)};
    }
}
