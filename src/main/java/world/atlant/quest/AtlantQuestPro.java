package world.atlant.quest;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import world.atlant.quest.bp.BattlePass;
import world.atlant.quest.cmd.Commands;
import world.atlant.quest.cosmetic.Cosmetics;
import world.atlant.quest.cosmetic.Economy;
import world.atlant.quest.db.Database;
import world.atlant.quest.gui.Menu;
import world.atlant.quest.gui.QuestGui;
import world.atlant.quest.hook.Papi;
import world.atlant.quest.listener.GameListener;
import world.atlant.quest.model.PlayerData;
import world.atlant.quest.quest.QuestManager;
import world.atlant.quest.render.RenderEngine;
import world.atlant.quest.util.Text;
import java.io.File;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AtlantQuestPro extends JavaPlugin {
    private final Map<UUID, PlayerData> players = new ConcurrentHashMap<>();
    private Database db;
    private QuestManager quests;
    private BattlePass bp;
    private Cosmetics cosmetics;
    private Economy economy;
    private RenderEngine render;
    private NamespacedKey starKey;
    private long ticks;

    @Override public void onEnable() {
        saveDefaultConfig();
        for (String f : new String[]{"quests.yml", "battlepass.yml", "cosmetics.yml"})
            if (!new File(getDataFolder(), f).exists()) saveResource(f, false);
        try { db = new Database(getDataFolder()); }
        catch (Exception e) {
            getSLF4JLogger().error("SQLite недоступна", e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        starKey = new NamespacedKey(this, "star");
        quests = new QuestManager(this);
        bp = new BattlePass(this);
        cosmetics = new Cosmetics(this);
        economy = new Economy(this);
        render = new RenderEngine(this);
        quests.load();
        bp.load();
        cosmetics.load();
        render.clear();
        getServer().getPluginManager().registerEvents(new GameListener(this), this);
        Commands commands = new Commands(this);
        for (String name : new String[]{"bp", "quests", "cosmetics", "aqp"}) {
            getCommand(name).setExecutor(commands);
            getCommand(name).setTabCompleter(commands);
        }
        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) new Papi(this).register();
        getServer().getOnlinePlayers().forEach(this::join);
        getServer().getScheduler().runTaskTimer(this, this::tick, 1, 1);
    }

    @Override public void onDisable() {
        if (render == null) return;
        for (Player p : getServer().getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder(false) instanceof Menu) p.closeInventory();
            quests.hideBar(p);
        }
        render.clear();
        players.forEach(db::save);
        players.clear();
        db.close();
    }

    private void tick() {
        ticks++;
        render.tick();
        if (ticks % 10 == 0) getServer().getOnlinePlayers().forEach(quests::checkReach);
        if (ticks % 20 == 0)
            for (Player p : getServer().getOnlinePlayers()) {
                PlayerData d = data(p);
                if (d == null) continue;
                quests.refresh(d);
                quests.bar(p);
                if (p.getOpenInventory().getTopInventory().getHolder(false) instanceof QuestGui g) g.draw();
            }
        if (ticks % 1200 == 0) players.forEach(db::save);
    }

    public void join(Player p) {
        UUID id = p.getUniqueId();
        db.load(id).whenComplete((d, err) -> {
            if (!isEnabled()) return;
            getServer().getScheduler().runTask(this, () -> {
                if (!p.isOnline()) return;
                if (err != null) {
                    getSLF4JLogger().error("Не загружен игрок " + p.getName(), err);
                    return;
                }
                players.put(id, d);
                quests.refresh(d);
                quests.bar(p);
                giveStar(p);
            });
        });
    }
    public void quit(Player p) {
        render.remove(p);
        quests.hideBar(p);
        cosmetics.forget(p);
        PlayerData d = players.remove(p.getUniqueId());
        if (d != null) db.save(p.getUniqueId(), d);
    }
    public void reload() {
        for (Player p : getServer().getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder(false) instanceof Menu) p.closeInventory();
            quests.hideBar(p);
        }
        render.clear();
        reloadConfig();
        quests.load();
        bp.load();
        cosmetics.load();
    }

    public boolean isStar(ItemStack i) {
        return i != null && i.hasItemMeta() && i.getItemMeta().getPersistentDataContainer().has(starKey);
    }
    public void giveStar(Player p) {
        if (!p.isOnline() || !getConfig().getBoolean("menu-item.give-on-join", true)) return;
        for (ItemStack i : p.getInventory().getContents()) if (isStar(i)) return;
        Material m = Material.matchMaterial(getConfig().getString("menu-item.material", "NETHER_STAR"));
        ItemStack star = Text.item(m, getConfig().getString("menu-item.name", "Меню"), true, "<gray>ПКМ — открыть");
        star.editMeta(x -> x.getPersistentDataContainer().set(starKey, PersistentDataType.BYTE, (byte) 1));
        int slot = Math.max(0, Math.min(35, getConfig().getInt("menu-item.slot", 8)));
        if (p.getInventory().getItem(slot) == null) p.getInventory().setItem(slot, star);
        else p.getInventory().addItem(star);
    }

    public YamlConfiguration yaml(String file) { return YamlConfiguration.loadConfiguration(new File(getDataFolder(), file)); }
    public boolean console(Player p, String command) {
        return Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("%player%", p.getName()));
    }
    public void msg(CommandSender to, String key, TagResolver... r) {
        to.sendMessage(Text.c(getConfig().getString("prefix", "") + getConfig().getString("messages." + key, key), r));
    }
    public void save(UUID id, PlayerData d) { db.save(id, d); }
    public PlayerData data(Player p) { return players.get(p.getUniqueId()); }
    public PlayerData data(UUID id) { return players.get(id); }
    public QuestManager quests() { return quests; }
    public BattlePass bp() { return bp; }
    public Cosmetics cosmetics() { return cosmetics; }
    public Economy economy() { return economy; }
    public RenderEngine render() { return render; }
}
