package world.atlant.quest.hook;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.OfflinePlayer;
import world.atlant.quest.AtlantQuestPro;
import world.atlant.quest.util.Text;

public final class Papi extends PlaceholderExpansion {
    private final AtlantQuestPro pl;
    public Papi(AtlantQuestPro pl) { this.pl = pl; }

    @Override public String getIdentifier() { return "aqp"; }
    @Override public String getAuthor() { return "AtlantWorld"; }
    @Override public String getVersion() { return pl.getPluginMeta().getVersion(); }
    @Override public boolean persist() { return true; }

    @Override public String onRequest(OfflinePlayer p, String id) {
        var d = p == null ? null : pl.data(p.getUniqueId());
        if (d == null) return "";
        var a = pl.quests().active(d);
        return switch (id) {
            case "quest" -> a == null ? "—" : PlainTextComponentSerializer.plainText().serialize(Text.c(a.quest().name()));
            case "progress" -> a == null ? "" : a.progress() + "/" + a.quest().goal();
            case "bp_level" -> String.valueOf(pl.bp().level(d));
            case "bp_xp" -> String.valueOf(d.xp);
            default -> null;
        };
    }
}
