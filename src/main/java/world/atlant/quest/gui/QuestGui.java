package world.atlant.quest.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import world.atlant.quest.AtlantQuestPro;
import world.atlant.quest.model.PlayerData;
import world.atlant.quest.model.Quest;
import world.atlant.quest.util.Text;
import java.util.Map;

public final class QuestGui extends Menu {
public QuestGui(AtlantQuestPro pl, Player p) { super(pl, p, 54, "<white>\ue800\uea04\ue807\uea05\ue807\ue808\uea06\ue807\uea07\ue807"); }


    @Override protected void build() {
        var d = pl.data(p);
        pl.quests().refresh(d);
        help(4, "<gray>Сверху — <white>сюжет<gray>: проходится по порядку",
                "<gray>Ниже — <aqua>ежедневные <gray>и <light_purple>еженедельные",
                "<gray>Прогресс засчитывается сам во время игры");
        story(d);

        set(19, Text.item(Material.CLOCK, "<aqua><bold>Ежедневные", false,
                "<gray>Обновятся через:", "<white>" + Text.time(d.dailyReset - System.currentTimeMillis())));
        row(d.daily, pl.quests().daily, new int[]{21, 23, 25, 22, 24}, Material.BOOK, "<aqua>Ежедневное задание");
        set(28, Text.item(Material.CLOCK, "<light_purple><bold>Еженедельные", false,
                "<gray>Обновятся через:", "<white>" + Text.time(d.weeklyReset - System.currentTimeMillis())));
        row(d.weekly, pl.quests().weekly, new int[]{31, 33, 30, 32}, Material.ENCHANTED_BOOK, "<light_purple>Еженедельное задание");

        back(45);
        int left = Math.max(0, pl.getConfig().getInt("daily.rerolls", 1) - d.rerolls);
        set(49, Text.item(Material.SUNFLOWER, "<yellow><bold>Заменить ежедневные", false,
                "<gray>Меняет невыполненные задания", "<gray>Осталось замен: <white>" + left, "",
                p.hasPermission("aqp.daily.reroll") ? "<yellow>▶ Клик — заменить" : "<red>Доступно с правом aqp.daily.reroll"), c -> {
            pl.quests().reroll(p);
            draw();
        });
        close(53);
    }

    // цепочка сюжета: пройдено → текущий шаг → закрытые
    private void story(PlayerData d) {
        var chain = pl.quests().story;
        int from = Math.max(0, Math.min(d.story - 3, chain.size() - 7));
        for (int i = 0; i < 7 && from + i < chain.size(); i++) {
            int n = from + i;
            Quest q = chain.get(n);
            if (n == d.story) quest(10 + i, q, d.storyProgress, Material.FILLED_MAP, "<gold>Шаг " + (n + 1) + " • сейчас");
            else if (n < d.story) set(10 + i, Text.item(Material.LIME_DYE, q.name(), false, "<green>✔ Шаг " + (n + 1) + " пройден"));
            else set(10 + i, Text.item(Material.GRAY_DYE, "<gray>Шаг " + (n + 1), false, "<dark_gray>Откроется после предыдущего"));
        }
    }

    private void row(Map<String, Integer> have, Map<String, Quest> pool, int[] slots, Material icon, String header) {
        int i = 0;
        for (var e : have.entrySet()) {
            Quest q = pool.get(e.getKey());
            if (q != null && i < slots.length) quest(slots[i++], q, e.getValue(), icon, header);
        }
    }
    private void quest(int slot, Quest q, int progress, Material icon, String header) {
        boolean done = progress >= q.goal();
        set(slot, Text.item(done ? Material.LIME_DYE : icon, q.name(), done, header,
                Text.bar((double) progress / q.goal(), 20) + " <white>" + progress + "/" + q.goal(),
                "<gray>Награда: <aqua>" + q.xp() + " XP", done ? "<green>✔ Выполнено" : "<yellow>В процессе"));
    }
}
