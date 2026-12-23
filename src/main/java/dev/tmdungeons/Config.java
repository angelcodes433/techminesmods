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
        public boolean enabled = true, background = true;
        public float x, y, scale = 1f;
        public int color = 0;
        Widget() {}
        Widget(float x, float y) { this.x = x; this.y = y; }
    }

    public String server = "techmines";
    public String keyword = "dungeon";
    public String complete = "(?i)^.*dungeon (complete|cleared)";
    public String death = "(?i)^(you died|you were slain)";
    public String loot = "(?i)^(?:\\+|you (?:received|found|got) )(.+)";
    public String mode = "AUTO";
    public int runs, deaths;
    public long bestMillis;
    public Map<String, Widget> widgets = new LinkedHashMap<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final Path DIR = FabricLoader.getInstance().getConfigDir();
    private static final Path FILE = DIR.resolve("techmines_dungeons.json");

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
        widgets.putIfAbsent("Timer", new Widget(.01f, .02f));
        widgets.putIfAbsent("Stats", new Widget(.01f, .12f));
        widgets.putIfAbsent("Loot", new Widget(.01f, .30f));
        widgets.putIfAbsent("Boss", new Widget(.40f, .14f));
        widgets.putIfAbsent("Party", new Widget(.01f, .55f));
        widgets.putIfAbsent("Gear", new Widget(.80f, .75f));
        widgets.putIfAbsent("Sidebar", new Widget(.70f, .02f));
    }

    public void save() {
        try { Files.writeString(FILE, GSON.toJson(this)); }
        catch (Exception e) { System.err.println("[TMD] save failed: " + e); }
    }
}
