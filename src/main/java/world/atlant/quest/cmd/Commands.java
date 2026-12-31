package world.atlant.quest.cmd;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import world.atlant.quest.AtlantQuestPro;
import world.atlant.quest.gui.BattlePassGui;
import world.atlant.quest.gui.QuestGui;
import world.atlant.quest.gui.ShopGui;
import java.util.List;

public final class Commands implements TabExecutor {
    private final AtlantQuestPro pl;
    public Commands(AtlantQuestPro pl) { this.pl = pl; }

    @Override public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (!cmd.getName().equals("aqp")) {
            if (!(s instanceof Player p)) return true;
            if (pl.data(p) == null) { p.sendMessage("Данные загружаются..."); return true; }
            switch (cmd.getName()) {
                case "bp" -> new BattlePassGui(pl, p, -1).open();
                case "quests" -> new QuestGui(pl, p).open();
                default -> new ShopGui(pl, p).open();
            }
            return true;
        }
        if (!s.hasPermission("aqp.admin")) { pl.msg(s, "no-perm"); return true; }
        if (a.length == 1 && a[0].equalsIgnoreCase("reload")) {
            pl.reload();
            s.sendMessage("AtlantQuestPro перезагружен.");
            return true;
        }
        try {
            if (a.length == 4 && a[0].equalsIgnoreCase("progress")) {
                Player t = target(s, a[1]);
                if (t != null) pl.quests().progress(t, a[2], Integer.parseInt(a[3]));
                return true;
            }
            if (a.length == 3 && a[0].equalsIgnoreCase("xp")) {
                Player t = target(s, a[1]);
                if (t != null) pl.bp().addXp(t, Integer.parseInt(a[2]));
                return true;
            }
        } catch (NumberFormatException e) {
            s.sendMessage("Нужно число.");
            return true;
        }
        if (a.length == 4 && a[0].equalsIgnoreCase("cosmetic") && a[1].equalsIgnoreCase("give")) {
            Player t = target(s, a[2]);
            if (t == null) return true;
            if (!pl.cosmetics().all.containsKey(a[3])) { s.sendMessage("Нет такого предмета."); return true; }
            pl.data(t).owned.add(a[3]);
            pl.save(t.getUniqueId(), pl.data(t));
            return true;
        }
        s.sendMessage("/aqp progress <игрок> <цель> <кол-во> | xp <игрок> <кол-во> | cosmetic give <игрок> <id> | reload");
        return true;
    }
    private Player target(CommandSender s, String name) {
        Player t = Bukkit.getPlayerExact(name);
        if (t != null && pl.data(t) != null) return t;
        s.sendMessage("Игрок не в сети или ещё загружается: " + name);
        return null;
    }
    @Override public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] a) {
        if (!cmd.getName().equals("aqp") || !s.hasPermission("aqp.admin")) return List.of();
        if (a.length == 1) return List.of("progress", "xp", "cosmetic", "reload").stream().filter(x -> x.startsWith(a[0])).toList();
        if (a.length == 2 && a[0].equals("cosmetic")) return List.of("give");
        if (a.length == 4 && a[0].equals("cosmetic")) return pl.cosmetics().all.keySet().stream().filter(x -> x.startsWith(a[3])).toList();
        return null;
    }
}
