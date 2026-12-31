package world.atlant.quest.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import world.atlant.quest.AtlantQuestPro;
import world.atlant.quest.util.Text;

public final class BattlePassGui extends Menu {
    private int page;

    public BattlePassGui(AtlantQuestPro pl, Player p, int page) {
        super(pl, p, 54, pl.bp().title());
        var d = pl.data(p);
        this.page = page >= 0 || d == null ? Math.max(0, page) : Math.max(0, Math.min(pl.bp().level(d), pl.bp().levels() - 1)) / 7;
    }

    @Override protected void build() {
        var bp = pl.bp();
        var d = pl.data(p);
        int level = bp.level(d), into = level >= bp.levels() ? bp.perLevel() : d.xp % bp.perLevel();
        boolean vip = bp.vip(p, d);
        set(9, invisible("<white>Бесплатно"));
        set(27, invisible("<gradient:#FFD700:#FF6EC7>ᴠɪᴘ ᴘᴀss"));
        for (int i = 0; i < 7; i++) {
            int l = page * 7 + i + 1;
            if (l > bp.levels()) break;
            cell(10 + i, l, false);
            cell(28 + i, l, true);
            Material pane = l <= level ? Material.LIME_STAINED_GLASS_PANE : l == level + 1 ? Material.YELLOW_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE;
            set(19 + i, Text.item(pane, "<white>Уровень " + l, false));
        }
        double ratio = (double) into / bp.perLevel();
        for (int i = 0; i < 9; i++)
            set(36 + i, Text.item(i < Math.floor(ratio * 9) ? Material.LIGHT_BLUE_STAINED_GLASS_PANE : Material.WHITE_STAINED_GLASS_PANE,
                    Text.bar(ratio, 20), false, "<aqua>" + into + "<gray>/" + bp.perLevel() + " XP"));
        set(4, Text.item(Material.EXPERIENCE_BOTTLE, "<gradient:#00E5FF:#7B2FF7>Уровень " + level + "/" + bp.levels(), false,
                Text.bar(ratio, 20), "<gray>Всего XP: <aqua>" + d.xp));
        if (page > 0) set(45, Text.item(Material.SPECTRAL_ARROW, "<yellow>« Страница " + page, false), c -> { page--; draw(); });
        if ((page + 1) * 7 < bp.levels())
            set(53, Text.item(Material.SPECTRAL_ARROW, "<yellow>Страница " + (page + 2) + " »", false), c -> { page++; draw(); });
        back(46);
        help(8, "<gray>Квесты дают <aqua>XP <gray>→ растёт уровень",
                "<gray>Верхний ряд наград — бесплатный",
                "<gray>Нижний ряд — для <gold>ᴠɪᴘ ᴘᴀss",
                "<green>Светящуюся награду <gray>можно забрать");
        close(52);
        set(48, Text.item(Material.HOPPER, "<green><bold>Забрать всё", true), c -> { bp.claimAll(p); draw(); });
        String cur = pl.getConfig().getString("vip-purchase.currency", "ATLANTS");
        if (vip) set(50, Text.item(Material.DIAMOND, "<aqua>ᴠɪᴘ ᴘᴀss активен", true));
        else set(50, Text.item(Material.EMERALD, "<gradient:#FFD700:#FF6EC7>Купить ᴠɪᴘ ᴘᴀss", false,
                "<gray>Цена: <white>" + (long) pl.getConfig().getDouble("vip-purchase.price", 500) + " " + pl.economy().name(cur),
                "<yellow>Shift + клик для покупки"), c -> {
            if (!c.isShiftClick()) return;
            bp.buyVip(p);
            draw();
        });
    }

    private void cell(int slot, int level, boolean vip) {
        var bp = pl.bp();
        var d = pl.data(p);
        var r = bp.reward(level, vip);
        if (r == null) return;
        boolean taken = d.claimed.contains((vip ? "v" : "f") + level), ready = bp.claimable(p, d, level, vip);
        String status = taken ? "<gray>✔ Получено" : ready ? "<green>▶ Нажмите, чтобы забрать"
                : vip && !bp.vip(p, d) ? "<red>🔒 Нужен ᴠɪᴘ ᴘᴀss" : "<red>Уровень ещё не открыт";
        ItemStack i = Text.item(taken ? Material.MINECART : bp.icon(r), r.getString("name", "?"), ready, "<dark_gray>Уровень " + level, status);
        set(slot, i, c -> { bp.claim(p, level, vip); draw(); });
    }
        private static ItemStack invisible(String name) {
        ItemStack i = Text.item(Material.PAPER, name, false);
        i.editMeta(m -> m.setItemModel(new org.bukkit.NamespacedKey("antlant", "panel")));
        return i;
    }

}
