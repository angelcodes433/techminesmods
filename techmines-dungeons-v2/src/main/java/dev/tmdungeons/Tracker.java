package dev.tmdungeons;

import dev.tmdungeons.mixin.BossBarHudAccessor;
import dev.tmdungeons.mixin.InGameHudAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.ClientBossBar;
import net.minecraft.scoreboard.*;

import java.nio.file.Files;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Tracker {
    public static boolean inDungeon;
    public static long start, elapsed;
    private static boolean running;
    public static final Map<String, Integer> loot = new LinkedHashMap<>();
    private static final Deque<String> chat = new ArrayDeque<>();
    public static List<String> sidebar = List.of();
    public static String title = "";
    private static int missing;

    public static String map = "-", difficulty = "-", timeLeft = "-", enemies = "-", ability = "", booster = "";
    public static int waves;
    public static long health, maxHealth;
    private static final Pattern START = Pattern.compile("(?i)^\\W*dungeon\\s*[-\u2013\u2014]\\s*(.+?)\\s*\\[(.+?)\\]");
    private static final Pattern WAVE = Pattern.compile("(?i)^\\W*wave cleared");
    private static final Pattern STATUS = Pattern.compile("(\\d+:\\d\\d) left\\D*?(\\d+) enem");
    private static final Pattern ABILITY = Pattern.compile("^(.+?)\\s*[-\u2013\u2014]\\s*(\\d+(?:\\.\\d+)?s)$");
    private static final Pattern HEALTH = Pattern.compile("([\\d,]+)\\s*/\\s*([\\d,]+)\\s*\u2764");

    private static void readLive(MinecraftClient mc) {
        timeLeft = "-"; enemies = "-"; ability = ""; booster = "";
        for (ClientBossBar bar : bossBars(mc)) {
            String n = plain(bar.getName().getString());
            Matcher m = STATUS.matcher(n);
            if (m.find()) { timeLeft = m.group(1); enemies = m.group(2); continue; }
            if (n.toLowerCase().contains("booster")) { booster = n; continue; }
            m = ABILITY.matcher(n);
            if (m.find()) ability = m.group(1) + ": " + m.group(2);
        }
        InGameHudAccessor hud = (InGameHudAccessor) mc.inGameHud;
        if (hud.tmd$overlay() != null && hud.tmd$overlayTicks() > 0) {
            Matcher m = HEALTH.matcher(plain(hud.tmd$overlay().getString()));
            if (m.find()) {
                try {
                    health = Long.parseLong(m.group(1).replace(",", ""));
                    maxHealth = Long.parseLong(m.group(2).replace(",", ""));
                } catch (NumberFormatException ignored) { }
            }
        }
    }

    /** Many servers use small-caps unicode, so fold it to plain letters before matching. */
    static String plain(String s) {
        String small = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡʏᴢ", normal = "abcdefghijklmnopqrstuvwyz";
        StringBuilder b = new StringBuilder();
        for (char ch : s.replaceAll("§.", "").toCharArray()) {
            int i = small.indexOf(ch);
            b.append(i < 0 ? ch : normal.charAt(i));
        }
        return b.toString().trim();
    }

    public static Collection<ClientBossBar> bossBars(MinecraftClient mc) {
        return ((BossBarHudAccessor) mc.inGameHud.getBossBarHud()).tmd$bars().values();
    }

    public static void tick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) { inDungeon = false; running = false; return; }
        readSidebar(mc);
        readLive(mc);
        Config c = Mod.config;
        var server = mc.getCurrentServerEntry();
        boolean onServer = server != null && server.address.toLowerCase().contains(c.server.toLowerCase());

        StringBuilder all = new StringBuilder(title);
        sidebar.forEach(l -> all.append('\n').append(l));
        bossBars(mc).forEach(b -> all.append('\n').append(plain(b.getName().getString())));
        boolean seen = all.toString().toLowerCase().contains(c.keyword.toLowerCase());

        boolean now = switch (c.mode) {
            case "ON" -> true;
            case "OFF" -> false;
            default -> onServer && seen;
        };
        // wait 3 seconds before leaving, so a flickering scoreboard doesn't reset the run
        if (!now && inDungeon && c.mode.equals("AUTO") && ++missing < 60) now = true;
        else if (now) missing = 0;

        if (now && !inDungeon) { start = System.currentTimeMillis(); elapsed = 0; running = true; loot.clear(); waves = 0; }
        if (!now) running = false;
        inDungeon = now;
        if (running) elapsed = System.currentTimeMillis() - start;
    }

    private static void readSidebar(MinecraftClient mc) {
        Scoreboard sb = mc.world.getScoreboard();
        ScoreboardObjective obj = sb.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
        if (obj == null) { sidebar = List.of(); title = ""; return; }
        title = plain(obj.getDisplayName().getString());
        sidebar = sb.getScoreboardEntries(obj).stream()
            .filter(e -> !e.hidden())
            .sorted(Comparator.comparingInt((ScoreboardEntry e) -> e.value()).reversed())
            .limit(15)
            .map(e -> plain(Team.decorateName(sb.getScoreHolderTeam(e.owner()), e.name()).getString()))
            .filter(s -> !s.isEmpty())
            .toList();
    }

    public static void onMessage(String raw) {
        String msg = plain(raw);
        chat.addLast(msg);
        if (chat.size() > 50) chat.removeFirst();
        Config c = Mod.config;
        Matcher begin = START.matcher(msg);
        if (begin.find()) {
            map = begin.group(1);
            difficulty = begin.group(2);
            waves = 0; loot.clear();
            start = System.currentTimeMillis(); elapsed = 0; running = true;
            inDungeon = !c.mode.equals("OFF"); missing = 0;
            return;
        }
        if (!inDungeon) return;
        if (WAVE.matcher(msg).find()) waves++;
        if (running && find(c.complete, msg) != null) {
            running = false;
            c.runs++;
            if (c.bestMillis == 0 || elapsed < c.bestMillis) c.bestMillis = elapsed;
            c.save();
        }
        if (find(c.death, msg) != null) { c.deaths++; c.save(); }
        Matcher m = find(c.loot, msg);
        if (m != null && m.groupCount() > 0 && m.group(1) != null) loot.merge(m.group(1), 1, Integer::sum);
    }

    private static Matcher find(String regex, String text) {
        if (regex.isBlank()) return null;
        try {
            Matcher m = Pattern.compile(regex).matcher(text);
            return m.find() ? m : null;
        } catch (Exception e) { return null; }
    }

    public static void capture(MinecraftClient mc) {
        List<String> out = new ArrayList<>(List.of("== TITLE ==", title, "== SIDEBAR =="));
        out.addAll(sidebar);
        out.add("== BOSS BARS ==");
        if (mc.world != null) bossBars(mc).forEach(b -> out.add(plain(b.getName().getString())));
        out.add("== MESSAGES ==");
        out.addAll(chat);
        try { Files.write(Config.DIR.resolve("techmines_dungeons_capture.txt"), out); }
        catch (Exception e) { System.err.println("[TMD] capture failed: " + e); }
    }
}
