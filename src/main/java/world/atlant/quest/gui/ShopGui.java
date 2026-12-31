package world.atlant.quest.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import world.atlant.quest.AtlantQuestPro;
import world.atlant.quest.model.Cosmetic;
import world.atlant.quest.util.Text;

public final class ShopGui extends Menu {
    private static final String[] NAMES = {"Шляпы", "Крылья", "Питомцы", "Стрелки", "Следы"};
    private static final String[] TITLES = {
            "<white>\ue800\uea08\ue807\uea09\ue807\ue808\uea0a\ue807\uea0b\ue807",
            "<white>\ue800\uea0c\ue807\uea0d\ue807\ue808\uea0e\ue807\uea0f\ue807",
            "<white>\ue800\uea10\ue807\uea11\ue807\ue808\uea12\ue807\uea13\ue807",
            "<white>\ue800\uea14\ue807\uea15\ue807\ue808\uea16\ue807\uea17\ue807",
            "<white>\ue800\uea18\ue807\uea19\ue807\ue808\uea1a\ue807\uea1b\ue807"
    };
    private static final Material[] ICONS = {Material.GOLDEN_HELMET, Material.ELYTRA, Material.BONE, Material.COMPASS, Material.FIREWORK_STAR};
    private Cosmetic.Type type = Cosmetic.Type.HAT;
    private int page;
    private String confirm;

    public ShopGui(AtlantQuestPro pl, Player p) { this(pl, p, Cosmetic.Type.HAT); }
    public ShopGui(AtlantQuestPro pl, Player p, Cosmetic.Type type) {
        super(pl, p, 54, TITLES[type.ordinal()]);
        this.type = type;
    }

    @Override protected void build() {
        var d = pl.data(p);
        var cos = pl.cosmetics();
        for (Cosmetic.Type t : Cosmetic.Type.values())
            set(t.ordinal() + 2, Text.item(ICONS[t.ordinal()], "<gradient:#00E5FF:#7B2FF7>" + NAMES[t.ordinal()], t == type), c -> {
                if (t != type) { new ShopGui(pl, p, t).open(); return; }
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
