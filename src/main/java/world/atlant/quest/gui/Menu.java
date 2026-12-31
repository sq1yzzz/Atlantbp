package world.atlant.quest.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import world.atlant.quest.AtlantQuestPro;
import world.atlant.quest.util.Text;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public abstract class Menu implements InventoryHolder {
    protected final AtlantQuestPro pl;
    protected final Player p;
    private final Inventory inv;
    private final Map<Integer, Consumer<ClickType>> actions = new HashMap<>();

    protected Menu(AtlantQuestPro pl, Player p, int size, String title) {
        this.pl = pl;
        this.p = p;
        inv = Bukkit.createInventory(this, size, Text.c(title));
    }
    @Override public Inventory getInventory() { return inv; }

    protected void set(int slot, ItemStack i) { inv.setItem(slot, i); }
    protected void set(int slot, ItemStack i, Consumer<ClickType> a) {
        set(slot, i);
        actions.put(slot, a);
    }
    protected void back(int slot) {
        set(slot, Text.item(Material.ARROW, "<gray>« Назад", false), c -> new Hub(pl, p).open());
    }
    /** Книжка «что здесь делать» */
    protected void help(int slot, String... lines) {
        set(slot, Text.item(Material.KNOWLEDGE_BOOK, "<yellow><bold>Как это работает?", false, lines));
    }
    protected void close(int slot) {
        set(slot, Text.item(Material.BARRIER, "<red>Закрыть", false), c -> p.closeInventory());
    }
    protected abstract void build();

    public void draw() {
        inv.clear();
        actions.clear();
        if (pl.data(p) == null) return;
        ItemStack glass = Text.item(Material.BLACK_STAINED_GLASS_PANE, " ", false);
        ItemStack edge = Text.item(Material.PURPLE_STAINED_GLASS_PANE, " ", false);
        for (int i = 0; i < inv.getSize(); i++)
            set(i, i < 9 || i >= inv.getSize() - 9 ? edge : glass);
        build();
    }
    public void open() {
        if (pl.data(p) == null) return;
        draw();
        p.openInventory(inv);
    }
    public void click(int slot, ClickType type) {
        var a = actions.get(slot);
        if (a == null) return;
        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.2f);
        a.accept(type);
    }

    public static final class Hub extends Menu {
        public Hub(AtlantQuestPro pl, Player p) { super(pl, p, 45, "<gradient:#00E5FF:#7B2FF7><bold>ᴀᴛʟᴀɴᴛ ᴡᴏʀʟᴅ"); }

        @Override protected void build() {
            var d = pl.data(p);
            var quest = pl.quests().active(d);
            ItemStack head = Text.item(Material.PLAYER_HEAD, "<aqua><bold>" + p.getName(), false,
                    "<gray>Уровень пропуска: <white>" + pl.bp().level(d),
                    "<gray>Опыт: <white>" + d.xp + " XP",
                    "", "<gray>Текущая цель:",
                    quest == null ? "<green>все задания выполнены" : "<white>" + quest.quest().name()
                            + " <aqua>" + quest.progress() + "/" + quest.quest().goal());
            head.editMeta(SkullMeta.class, m -> m.setOwningPlayer(p));
            set(4, head);

            set(19, Text.item(Material.WRITABLE_BOOK, "<gradient:#00E5FF:#0077FF><bold>ᴋʙᴇᴄᴛы", false,
                    "<gray>Задания, за которые дают XP", "", "<yellow>▶ Клик — открыть"), c -> new QuestGui(pl, p).open());
            set(21, Text.item(Material.NETHER_STAR, pl.bp().title(), true,
                    "<gray>Награды за уровни", "", "<yellow>▶ Клик — открыть"), c -> new BattlePassGui(pl, p, -1).open());
            set(23, Text.item(Material.ENDER_CHEST, "<gradient:#FF6EC7:#7B2FF7><bold>ᴋᴏᴄʍᴇᴛиᴋᴀ", false,
                    "<gray>Шляпы, крылья, питомцы", "", "<yellow>▶ Клик — открыть"), c -> new ShopGui(pl, p).open());
            set(25, Text.item(Material.COMPASS, "<gradient:#FFD700:#FF6EC7><bold>ɴᴀʙиᴦᴀтоᴩ", !d.arrowHidden,
                    "<gray>Стрелка, ведущая к цели",
                    d.arrowHidden ? "<red>● Выключен" : "<green>● Включён", "", "<yellow>▶ Клик — переключить"), c -> {
                d.arrowHidden = !d.arrowHidden;
                draw();
            });
            help(36, "<gray>1. Выполняйте <white>квесты", "<gray>2. Получайте <aqua>XP <gray>и уровни",
                    "<gray>3. Забирайте награды в <white>ʙᴀᴛᴛʟᴇ ᴘᴀss", "<gray>4. Украшайте себя в <white>ᴋᴏᴄʍᴇᴛиᴋᴇ");
            close(40);
        }
    }
}
