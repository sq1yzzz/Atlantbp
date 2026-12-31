package world.atlant.quest.quest;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import world.atlant.quest.AtlantQuestPro;
import world.atlant.quest.model.PlayerData;
import world.atlant.quest.model.Quest;
import world.atlant.quest.util.Text;
import java.util.*;

public final class QuestManager {
    public record Active(Quest quest, int progress) { }

    private final AtlantQuestPro pl;
    public final List<Quest> story = new ArrayList<>();
    public final Map<String, Quest> daily = new LinkedHashMap<>(), weekly = new LinkedHashMap<>();
    private final Map<UUID, BossBar> bars = new HashMap<>();

    public QuestManager(AtlantQuestPro pl) { this.pl = pl; }

    public void load() {
        YamlConfiguration y = pl.yaml("quests.yml");
        story.clear(); daily.clear(); weekly.clear();
        for (Map<?, ?> m : y.getMapList("story")) {
            ConfigurationSection s = new YamlConfiguration().createSection("q", m);
            story.add(Quest.of(s.getString("id"), s));
        }
        pool(y.getConfigurationSection("daily"), daily);
        pool(y.getConfigurationSection("weekly"), weekly);
    }
    private void pool(ConfigurationSection s, Map<String, Quest> out) {
        if (s != null) s.getKeys(false).forEach(k -> out.put(k, Quest.of(k, s.getConfigurationSection(k))));
    }
    public Quest current(PlayerData d) { return d.story < story.size() ? story.get(d.story) : null; }

    public void refresh(PlayerData d) {
        if (d.season != pl.bp().season()) {
            d.season = pl.bp().season(); d.xp = 0; d.claimed.clear(); d.vipBought = false;
        }
        long now = System.currentTimeMillis();
        if (now >= d.dailyReset) {
            d.daily.clear(); d.rerolls = 0;
            d.dailyReset = now + pl.getConfig().getLong("daily.reset-hours", 24) * 3_600_000;
        }
        if (now >= d.weeklyReset) {
            d.weekly.clear();
            d.weeklyReset = now + pl.getConfig().getLong("weekly.reset-hours", 168) * 3_600_000;
        }
        fill(d.daily, daily, pl.getConfig().getInt("daily.amount", 3), Set.of());
        fill(d.weekly, weekly, pl.getConfig().getInt("weekly.amount", 2), Set.of());
    }
    private void fill(Map<String, Integer> have, Map<String, Quest> pool, int amount, Set<String> avoid) {
        have.keySet().retainAll(pool.keySet());
        List<String> ids = new ArrayList<>(pool.keySet());
        Collections.shuffle(ids);
        ids.sort(Comparator.comparing(avoid::contains));
        for (String id : ids) {
            if (have.size() >= amount) break;
            have.putIfAbsent(id, 0);
        }
    }
    public void reroll(Player p) {
        PlayerData d = pl.data(p);
        if (d == null) return;
        if (!p.hasPermission("aqp.daily.reroll") || d.rerolls >= pl.getConfig().getInt("daily.rerolls", 1)) {
            pl.msg(p, "no-perm");
            return;
        }
        Set<String> old = new HashSet<>();
        d.daily.forEach((id, v) -> { if (daily.containsKey(id) && v < daily.get(id).goal()) old.add(id); });
        if (old.isEmpty()) return;
        d.daily.keySet().removeAll(old);
        fill(d.daily, daily, pl.getConfig().getInt("daily.amount", 3), old);
        d.rerolls++;
        p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1);
    }
    public void progress(Player p, String target, int amount) {
        PlayerData d = pl.data(p);
        if (d == null || amount <= 0) return;
        refresh(d);
        Quest q = current(d);
        if (q != null && q.type() == Quest.Type.PROGRESS && q.target().equalsIgnoreCase(target)) advance(p, d, q, amount);
        add(p, d.daily, daily, target, amount);
        add(p, d.weekly, weekly, target, amount);
        bar(p);
    }
    private void add(Player p, Map<String, Integer> have, Map<String, Quest> pool, String target, int amount) {
        for (var e : have.entrySet()) {
            Quest q = pool.get(e.getKey());
            if (q == null || e.getValue() >= q.goal() || !q.target().equalsIgnoreCase(target)) continue;
            e.setValue((int) Math.min(q.goal(), (long) e.getValue() + amount));
            if (e.getValue() >= q.goal()) done(p, q);
        }
    }
    private void advance(Player p, PlayerData d, Quest q, int amount) {
        d.storyProgress = (int) Math.min(q.goal(), (long) d.storyProgress + amount);
        if (d.storyProgress < q.goal()) return;
        d.story++;
        d.storyProgress = 0;
        pl.msg(p, "step");
        done(p, q);
    }
    private void done(Player p, Quest q) {
        pl.msg(p, "quest-done", Placeholder.parsed("quest", q.name()), Placeholder.unparsed("xp", String.valueOf(q.xp())));
        p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1);
        p.spawnParticle(Particle.TOTEM_OF_UNDYING, p.getLocation().add(0, 1, 0), 40, 0.5, 0.8, 0.5, 0.2);
        pl.bp().addXp(p, q.xp());
    }
    public void menuOpened(Player p) {
        PlayerData d = pl.data(p);
        if (d == null) return;
        Quest q = current(d);
        if (q != null && q.type() == Quest.Type.MENU) { advance(p, d, q, 1); bar(p); }
    }
    public void checkReach(Player p) {
        PlayerData d = pl.data(p);
        if (d == null || p.getGameMode() == GameMode.SPECTATOR || p.isDead()) return;
        Quest q = current(d);
        if (q == null || q.type() != Quest.Type.LOCATION) return;
        Location t = q.point();
        if (t != null && t.getWorld() == p.getWorld() && t.distance(p.getLocation()) < pl.getConfig().getDouble("render.reach-distance", 3.5)) {
            advance(p, d, q, q.goal());
            bar(p);
        }
    }
    public Active active(PlayerData d) {
        Quest q = current(d);
        if (q != null) return new Active(q, d.storyProgress);
        for (var e : d.daily.entrySet()) {
            Quest x = daily.get(e.getKey());
            if (x != null && e.getValue() < x.goal()) return new Active(x, e.getValue());
        }
        for (var e : d.weekly.entrySet()) {
            Quest x = weekly.get(e.getKey());
            if (x != null && e.getValue() < x.goal()) return new Active(x, e.getValue());
        }
        return null;
    }
    public void bar(Player p) {
        PlayerData d = pl.data(p);
        Active a = d == null ? null : active(d);
        if (a == null || !pl.getConfig().getBoolean("bossbar.enabled", true)) { hideBar(p); return; }
        var name = Text.c(pl.getConfig().getString("bossbar.text", "<quest> <progress>/<goal>"),
                Placeholder.parsed("quest", a.quest().name()), Placeholder.unparsed("progress", String.valueOf(a.progress())),
                Placeholder.unparsed("goal", String.valueOf(a.quest().goal())));
        BossBar b = bars.computeIfAbsent(p.getUniqueId(), k -> BossBar.bossBar(name, 0,
                BossBar.Color.valueOf(pl.getConfig().getString("bossbar.color", "BLUE")), BossBar.Overlay.PROGRESS));
        b.name(name);
        b.progress(Math.max(0, Math.min(1, (float) a.progress() / a.quest().goal())));
        p.showBossBar(b);
    }
    public void hideBar(Player p) {
        BossBar b = bars.remove(p.getUniqueId());
        if (b != null) p.hideBossBar(b);
    }
}
