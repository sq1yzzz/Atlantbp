package world.atlant.quest.cosmetic;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import world.atlant.quest.AtlantQuestPro;
import world.atlant.quest.model.Cosmetic;
import world.atlant.quest.model.PlayerData;
import java.util.*;

public final class Cosmetics {
    private record Preview(String id, long until) { }

    private final AtlantQuestPro pl;
    public final Map<String, Cosmetic> all = new LinkedHashMap<>();
    private final Map<UUID, Preview> previews = new HashMap<>();
    private String title = "";

    public Cosmetics(AtlantQuestPro pl) { this.pl = pl; }

    public void load() {
        var y = pl.yaml("cosmetics.yml");
        title = y.getString("title", "ᴋᴏᴄʍᴇᴛиᴋᴀ");
        all.clear();
        ConfigurationSection s = y.getConfigurationSection("items");
        if (s == null) return;
        for (String id : s.getKeys(false)) {
            try { all.put(id, Cosmetic.of(id, s.getConfigurationSection(id))); }
            catch (RuntimeException e) { pl.getLogger().warning("Косметика " + id + ": " + e.getMessage()); }
        }
    }
    public String title() { return title; }
    public boolean owns(PlayerData d, Cosmetic c) { return c.price() <= 0 || d.owned.contains(c.id()); }

    /** То, что видно сейчас: примерка важнее надетого */
    public Cosmetic visible(Player p, PlayerData d, Cosmetic.Type t) {
        Preview v = previews.get(p.getUniqueId());
        if (v != null && v.until > System.currentTimeMillis()) {
            Cosmetic c = all.get(v.id);
            if (c != null && c.type() == t) return c;
        }
        Cosmetic c = all.get(d.equipped.getOrDefault(t, t == Cosmetic.Type.ARROW ? "arrow_default" : ""));
        return c != null && c.type() == t ? c : null;
    }
    public void preview(Player p, Cosmetic c) {
        previews.put(p.getUniqueId(), new Preview(c.id(), System.currentTimeMillis() + 10_000));
    }
    public void forget(Player p) { previews.remove(p.getUniqueId()); }

    public void click(Player p, Cosmetic c) {
        PlayerData d = pl.data(p);
        if (d == null) return;
        if (!owns(d, c)) {
            if (!pl.economy().take(p, c.currency(), c.price())) {
                pl.msg(p, "no-money");
                p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1, 1);
                return;
            }
            d.owned.add(c.id());
            pl.msg(p, "bought", Placeholder.parsed("item", c.name()));
            d.equipped.put(c.type(), c.id());
        } else if (c.id().equals(d.equipped.get(c.type()))) {
            d.equipped.remove(c.type());
        } else d.equipped.put(c.type(), c.id());
        forget(p);
        pl.save(p.getUniqueId(), d);
        p.playSound(p.getLocation(), Sound.ITEM_ARMOR_EQUIP_DIAMOND, 1, 1.2f);
    }
}
