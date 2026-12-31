package world.atlant.quest.model;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.configuration.ConfigurationSection;
import java.util.List;
import java.util.Locale;

public record Cosmetic(String id, Type type, String name, double price, String currency, Material material,
                       List<Part> parts, boolean spin, boolean glow, Particle particle, Material item,
                       boolean dragon, Color from, Color to) {
    public enum Type { HAT, WINGS, PET, ARROW, TRAIL }

    /** Деталь модели: смещение, размер, поворот по Y и амплитуда взмаха (градусы) */
    public record Part(Material material, float x, float y, float z, float sx, float sy, float sz, float ry, float flap) {
        static Part parse(String line) {
            String[] a = line.trim().split("\\s+");
            float[] n = new float[8];
            for (int i = 1; i < a.length && i <= 8; i++) n[i - 1] = Float.parseFloat(a[i]);
            return new Part(icon(a[0]), n[0], n[1], n[2], n[3], n[4], n[5], n[6], n[7]);
        }
    }

    public static Cosmetic of(String id, ConfigurationSection s) {
        Particle p = Particle.END_ROD;
        try { p = Particle.valueOf(s.getString("particle", "END_ROD")); } catch (IllegalArgumentException ignored) { }
        if (p.getDataType() != Void.class) p = Particle.END_ROD;
        Material m = icon(s.getString("material", "PAPER"));
        List<Part> parts = s.getStringList("parts").stream().map(Part::parse).toList();
        if (parts.isEmpty()) { // простой предмет из одной детали
            float size = (float) s.getDouble("scale", 0.5);
            parts = List.of(new Part(m, 0, (float) s.getDouble("y", 0.3), 0, size, size, size,
                    (float) s.getDouble("rotate", 180), 0));
        }
        String[] colors = s.getString("colors", "#ffffff #9ad8ff").split(" ");
        return new Cosmetic(id, Type.valueOf(s.getString("type", "HAT").toUpperCase(Locale.ROOT)), s.getString("name", id),
                s.getDouble("price"), s.getString("currency", "MC_COINS"), m, parts, s.getBoolean("spin"), s.getBoolean("glow"), p,
                Material.matchMaterial(s.getString("item", "")), "DRAGON".equalsIgnoreCase(s.getString("shape")),
                color(colors[0]), color(colors[colors.length - 1]));
    }
    private static Material icon(String name) {
        Material m = Material.matchMaterial(name);
        return m == null || !m.isItem() ? Material.PAPER : m;
    }
    private static Color color(String hex) { return Color.fromRGB(Integer.parseInt(hex.replace("#", ""), 16)); }
}
