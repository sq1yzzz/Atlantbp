package world.atlant.quest.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import world.atlant.quest.AtlantQuestPro;
import world.atlant.quest.model.Cosmetic;
import world.atlant.quest.util.Text;

public final class ShopGui extends Menu {
    private static final String[] NAMES = {"Шляпы", "Крылья", "Питомцы", "Стрелки", "Следы"};
    private static final Material[] ICONS = {Material.GOLDEN_HELMET, Material.ELYTRA, Material.BONE, Material.COMPASS, Material.FIREWORK_STAR};
    private Cosmetic.Type type = Cosmetic.Type.HAT;
    private int page;
    private String confirm;

    public ShopGui(AtlantQuestPro pl, Player p) { super(pl, p, 54, pl.cosmetics().title()); }

    @Override protected void build() {
        var d = pl.data(p);
        var cos = pl.cosmetics();
        for (Cosmetic.Type t : Cosmetic.Type.values())
            set(t.ordinal() + 2, Text.item(ICONS[t.ordinal()], "<gradient:#00E5FF:#7B2FF7>" + NAMES[t.ordinal()], t == type), c -> {
                type = t;
                page = 0;
                confirm = null;
                draw();
            });
        help(0, "<gray>Сверху выберите категорию",
                "<yellow>ЛКМ <gray>— купить, надеть или снять",
                "<yellow>ПКМ <gray>— примерить на 10 секунд",
                "<gray>Вид от 3-го лица: клавиша <white>F5");
        var list = cos.all.values().stream().filter(x -> x.type() == type).toList();
        for (int i = 0; i < 36 && page * 36 + i < list.size(); i++) {
            Cosmetic x = list.get(page * 36 + i);
            boolean owned = cos.owns(d, x), on = x.id().equals(d.equipped.get(x.type()));
            String status = on ? "<red>[Снять]" : owned ? "<green>[Надеть]"
                    : x.id().equals(confirm) ? "<gold><bold>[Нажмите ещё раз для покупки]" : "<yellow>[Нажмите, чтобы купить]";
            set(9 + i, Text.item(x.material(), x.name(), on,
                    owned ? "<gray>Уже ваш" : "<gray>Цена: <white>" + (long) x.price() + " " + pl.economy().name(x.currency()),
                    status, "<dark_gray>ПКМ: примерить на 10 сек"), c -> {
                if (c.isRightClick()) {
                    cos.preview(p, x);
                    p.closeInventory();
                    p.sendActionBar(Text.c("<yellow>Примерка 10 секунд — нажмите <white>F5"));
                    return;
                }
                if (!cos.owns(d, x) && !x.id().equals(confirm)) confirm = x.id();
                else {
                    cos.click(p, x);
                    confirm = null;
                }
                draw();
            });
        }
        if (page > 0) set(45, Text.item(Material.SPECTRAL_ARROW, "<yellow>« Назад по списку", false), c -> { page--; draw(); });
        if ((page + 1) * 36 < list.size())
            set(53, Text.item(Material.SPECTRAL_ARROW, "<yellow>Дальше »", false), c -> { page++; draw(); });
        back(48);
        close(49);
        var currencies = pl.getConfig().getConfigurationSection("currencies");
        if (currencies != null)
            set(50, Text.item(Material.SUNFLOWER, "<gold>Баланс", false, currencies.getKeys(false).stream().map(k -> {
                Double b = pl.economy().balance(p, k);
                return pl.economy().name(k) + "<gray>: <white>" + (b == null ? "—" : String.valueOf(b.longValue()));
            }).toArray(String[]::new)));
    }
}
