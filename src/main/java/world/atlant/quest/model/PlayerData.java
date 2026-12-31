package world.atlant.quest.model;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import java.util.*;

public final class PlayerData {
    public int story, storyProgress, rerolls, season, xp;
    public long dailyReset, weeklyReset;
    public boolean vipBought, arrowHidden;
    public final Map<String, Integer> daily = new LinkedHashMap<>(), weekly = new LinkedHashMap<>();
    public final Set<String> claimed = new HashSet<>(), owned = new HashSet<>();
    public final Map<Cosmetic.Type, String> equipped = new EnumMap<>(Cosmetic.Type.class);

    public String serialize() {
        YamlConfiguration y = new YamlConfiguration();
        y.set("story", story); y.set("storyProgress", storyProgress); y.set("rerolls", rerolls);
        y.set("season", season); y.set("xp", xp); y.set("dailyReset", dailyReset); y.set("weeklyReset", weeklyReset);
        y.set("vipBought", vipBought); y.set("arrowHidden", arrowHidden);
        y.createSection("daily", daily); y.createSection("weekly", weekly);
        y.set("claimed", List.copyOf(claimed)); y.set("owned", List.copyOf(owned));
        equipped.forEach((k, v) -> y.set("equipped." + k.name(), v));
        return y.saveToString();
    }
    public static PlayerData parse(String s) {
        PlayerData d = new PlayerData();
        if (s == null) return d;
        YamlConfiguration y = new YamlConfiguration();
        try { y.loadFromString(s); } catch (InvalidConfigurationException e) { throw new IllegalStateException(e); }
        d.story = y.getInt("story"); d.storyProgress = y.getInt("storyProgress"); d.rerolls = y.getInt("rerolls");
        d.season = y.getInt("season"); d.xp = y.getInt("xp"); d.dailyReset = y.getLong("dailyReset"); d.weeklyReset = y.getLong("weeklyReset");
        d.vipBought = y.getBoolean("vipBought"); d.arrowHidden = y.getBoolean("arrowHidden");
        read(y.getConfigurationSection("daily"), d.daily); read(y.getConfigurationSection("weekly"), d.weekly);
        d.claimed.addAll(y.getStringList("claimed")); d.owned.addAll(y.getStringList("owned"));
        for (Cosmetic.Type t : Cosmetic.Type.values()) {
            String id = y.getString("equipped." + t.name());
            if (id != null) d.equipped.put(t, id);
        }
        return d;
    }
    private static void read(ConfigurationSection s, Map<String, Integer> out) {
        if (s != null) s.getKeys(false).forEach(k -> out.put(k, s.getInt(k)));
    }
}
