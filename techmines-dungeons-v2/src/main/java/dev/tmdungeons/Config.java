package dev.tmdungeons;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class Config {
    public static class Widget {
        public boolean enabled = true, background = true, border = true, title = true, rainbow = false;
        public float x, y, scale = 1f;
        public int textColor = 0xFFFFFFFF, accentColor = 0xFFFF55FF, bgColor = 0x90000000, borderColor = 0xFFFF55FF;
        Widget() {}
        Widget(float x, float y, boolean enabled) { this.x = x; this.y = y; this.enabled = enabled; }
    }

    public boolean enabled = true, lowHealthWarning = true, lowTimeWarning = true;
    public String server = "techmines";
    public String keyword = "dungeon";
    public String complete = "(?i)^\\W*dungeon (complete|cleared)";
    public String death = "(?i)^\\W*(you died|you were slain|you have fallen)";
    public String loot = "(?i)^\\W*(?:\\+|you (?:received|found|got) )(.+)";
    public String mode = "AUTO";
    public int runs, deaths;
    public long bestMillis;
    public Map<String, Widget> widgets = new LinkedHashMap<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final Path DIR = FabricLoader.getInstance().getConfigDir();
    private static final Path FILE = DIR.resolve("techmines_dungeons_v2.json");

    public static Config load() {
        Config c = null;
        try {
            if (Files.exists(FILE)) c = GSON.fromJson(Files.readString(FILE), Config.class);
        } catch (Exception e) {
            System.err.println("[TMD] bad config, using defaults: " + e);
        }
        if (c == null) c = new Config();
        c.addDefaults();
        return c;
    }

    void addDefaults() {
        widgets.putIfAbsent("Dungeon", new Widget(.01f, .22f, true));
        widgets.putIfAbsent("Timer", new Widget(.01f, .40f, true));
        widgets.putIfAbsent("Ability", new Widget(.55f, .54f, true));
        widgets.putIfAbsent("Health", new Widget(.42f, .66f, true));
        widgets.putIfAbsent("Stats", new Widget(.01f, .50f, true));
        widgets.putIfAbsent("Booster", new Widget(.72f, .10f, true));
        widgets.putIfAbsent("Loot", new Widget(.14f, .40f, true));
        widgets.putIfAbsent("Party", new Widget(.14f, .22f, false));
        widgets.putIfAbsent("Gear", new Widget(.78f, .80f, false));
    }

    public void save() {
        try { Files.writeString(FILE, GSON.toJson(this)); }
        catch (Exception e) { System.err.println("[TMD] save failed: " + e); }
    }
}
