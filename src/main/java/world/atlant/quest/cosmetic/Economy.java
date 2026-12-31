package world.atlant.quest.cosmetic;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import world.atlant.quest.AtlantQuestPro;

public final class Economy {
    private final AtlantQuestPro pl;
    public Economy(AtlantQuestPro pl) { this.pl = pl; }

    public String name(String cur) { return pl.getConfig().getString("currencies." + cur + ".name", cur); }
    private boolean isVault(String cur) { return "VAULT".equalsIgnoreCase(pl.getConfig().getString("currencies." + cur + ".provider")); }

    private net.milkbowl.vault.economy.Economy vault() {
        if (!Bukkit.getPluginManager().isPluginEnabled("Vault")) return null;
        RegisteredServiceProvider<net.milkbowl.vault.economy.Economy> r =
                Bukkit.getServicesManager().getRegistration(net.milkbowl.vault.economy.Economy.class);
        return r == null ? null : r.getProvider();
    }
    /** @return баланс или null, если его нельзя узнать */
    public Double balance(Player p, String cur) {
        if (isVault(cur)) {
            var v = vault();
            return v == null ? null : v.getBalance(p);
        }
        String ph = pl.getConfig().getString("currencies." + cur + ".balance");
        if (ph == null || !Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) return null;
        try {
            return Double.parseDouble(PlaceholderAPI.setPlaceholders(p, ph).replaceAll("[,\\s]", ""));
        } catch (NumberFormatException e) { return null; }
    }
    public boolean take(Player p, String cur, double price) {
        if (price <= 0) return true;
        Double has = balance(p, cur);
        if (has == null || has < price) return false;
        if (isVault(cur)) return vault().withdrawPlayer(p, price).transactionSuccess();
        String cmd = pl.getConfig().getString("currencies." + cur + ".take");
        return cmd != null && pl.console(p, cmd.replace("%amount%", String.valueOf((long) Math.ceil(price))));
    }
}
