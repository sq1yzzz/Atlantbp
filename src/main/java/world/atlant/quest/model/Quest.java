package world.atlant.quest.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import java.util.Locale;

public record Quest(String id, Type type, String target, String name, String location, int goal, int xp) {
    public enum Type { MENU, LOCATION, PROGRESS }

    public static Quest of(String id, ConfigurationSection s) {
        return new Quest(id, Type.valueOf(s.getString("type", "PROGRESS").toUpperCase(Locale.ROOT)), s.getString("target", id),
                s.getString("name", id), s.getString("location"), Math.max(1, s.getInt("goal", 1)), s.getInt("xp"));
    }
    public Location point() {
        if (location == null) return null;
        String[] a = location.split(",");
        World w = Bukkit.getWorld(a[0].trim());
        return w == null ? null : new Location(w, Double.parseDouble(a[1].trim()), Double.parseDouble(a[2].trim()), Double.parseDouble(a[3].trim()));
    }
}
