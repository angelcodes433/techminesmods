package dev.tmdungeons;

import dev.tmdungeons.mixin.BossBarHudAccessor;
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

        if (now && !inDungeon) { start = System.currentTimeMillis(); elapsed = 0; running = true; loot.clear(); }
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
        if (!inDungeon) return;
        Config c = Mod.config;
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
