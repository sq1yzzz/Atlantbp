package world.atlant.quest.bp;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import world.atlant.quest.AtlantQuestPro;
import world.atlant.quest.model.PlayerData;
import world.atlant.quest.util.Text;
import java.util.Map;

public final class BattlePass {
    private final AtlantQuestPro pl;
    private YamlConfiguration y;

    public BattlePass(AtlantQuestPro pl) { this.pl = pl; }
    public void load() { y = pl.yaml("battlepass.yml"); }
    public int season() { return y.getInt("season", 1); }
    public int levels() { return y.getInt("levels", 28); }
    public int perLevel() { return Math.max(1, y.getInt("xp-per-level", 500)); }
    public int level(PlayerData d) { return Math.min(levels(), d.xp / perLevel()); }
    public String title() { return y.getString("title", "ʙᴀᴛᴛʟᴇ ᴘᴀss"); }
    public boolean vip(Player p, PlayerData d) { return d.vipBought || p.hasPermission("aqp.battlepass.vip"); }

    public ConfigurationSection reward(int level, boolean vip) {
        String branch = vip ? "vip" : "free";
        ConfigurationSection o = y.getConfigurationSection("overrides." + level + "." + branch);
        if (o != null) return o;
        var list = y.getMapList("cycle." + branch);
        if (list.isEmpty()) return null;
        Map<?, ?> m = list.get((level - 1) % list.size());
        return new YamlConfiguration().createSection("r", m);
    }
    public Material icon(ConfigurationSection r) { return Material.matchMaterial(r.getString("icon", "CHEST")); }

    public void addXp(Player p, int amount) {
        PlayerData d = pl.data(p);
        if (d == null) return;
        int before = level(d);
        d.xp = (int) Math.max(0, Math.min(Integer.MAX_VALUE, (long) d.xp + amount));
        int now = level(d);
        if (now <= before) return;
        pl.msg(p, "level-up", Placeholder.unparsed("level", String.valueOf(now)));
        p.showTitle(Title.title(Text.c(title()), Text.c("<gradient:#FFD700:#FF6EC7>★ уровень " + now + " ★")));
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1.2f);
    }
    public boolean claimable(Player p, PlayerData d, int level, boolean vip) {
        return level <= level(d) && (!vip || vip(p, d)) && reward(level, vip) != null && !d.claimed.contains((vip ? "v" : "f") + level);
    }
    private boolean give(Player p, PlayerData d, int level, boolean vip) {
        if (!claimable(p, d, level, vip)) return false;
        d.claimed.add((vip ? "v" : "f") + level);
        reward(level, vip).getStringList("commands").forEach(c -> pl.console(p, c));
        return true;
    }
    public void claim(Player p, int level, boolean vip) {
        PlayerData d = pl.data(p);
        if (d != null && give(p, d, level, vip)) finish(p, d, 1);
    }
    public void claimAll(Player p) {
        PlayerData d = pl.data(p);
        if (d == null) return;
        int n = 0;
        for (int l = 1; l <= level(d); l++) {
            if (give(p, d, l, false)) n++;
            if (give(p, d, l, true)) n++;
        }
        if (n > 0) finish(p, d, n);
    }
    private void finish(Player p, PlayerData d, int n) {
        pl.save(p.getUniqueId(), d);
        pl.msg(p, "claimed", Placeholder.unparsed("amount", String.valueOf(n)));
        p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1, 1);
    }
    public void buyVip(Player p) {
        PlayerData d = pl.data(p);
        if (d == null || vip(p, d)) return;
        var c = pl.getConfig();
        if (!pl.economy().take(p, c.getString("vip-purchase.currency", "ATLANTS"), c.getDouble("vip-purchase.price", 500))) {
            pl.msg(p, "no-money");
            return;
        }
        d.vipBought = true;
        c.getStringList("vip-purchase.commands").forEach(cmd -> pl.console(p, cmd));
        pl.save(p.getUniqueId(), d);
        pl.msg(p, "bought", Placeholder.parsed("item", "ᴠɪᴘ ᴘᴀss"));
        p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1, 1);
    }
}
