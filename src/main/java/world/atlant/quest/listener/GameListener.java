package world.atlant.quest.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.*;
import world.atlant.quest.AtlantQuestPro;
import world.atlant.quest.gui.Menu;

public final class GameListener implements Listener {
    private final AtlantQuestPro pl;
    public GameListener(AtlantQuestPro pl) { this.pl = pl; }

    @EventHandler public void join(PlayerJoinEvent e) { pl.join(e.getPlayer()); }
    @EventHandler public void quit(PlayerQuitEvent e) { pl.quit(e.getPlayer()); }
    @EventHandler public void world(PlayerChangedWorldEvent e) { pl.render().remove(e.getPlayer()); }
    @EventHandler(ignoreCancelled = true) public void teleport(PlayerTeleportEvent e) { pl.render().remove(e.getPlayer()); }
    @EventHandler public void respawn(PlayerRespawnEvent e) {
        pl.getServer().getScheduler().runTask(pl, () -> pl.giveStar(e.getPlayer()));
    }
    @EventHandler public void death(PlayerDeathEvent e) {
        pl.render().remove(e.getEntity());
        e.getDrops().removeIf(pl::isStar);
    }
    @EventHandler public void interact(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!pl.isStar(e.getItem())) return;
        e.setCancelled(true);
        if (pl.data(e.getPlayer()) == null) return;
        pl.quests().menuOpened(e.getPlayer());
        new Menu.Hub(pl, e.getPlayer()).open();
    }
    @EventHandler public void entity(PlayerInteractEntityEvent e) {
        if (pl.isStar(e.getPlayer().getInventory().getItem(e.getHand()))) e.setCancelled(true);
    }
    @EventHandler public void stand(PlayerArmorStandManipulateEvent e) {
        if (pl.isStar(e.getPlayerItem())) e.setCancelled(true);
    }
    @EventHandler public void drop(PlayerDropItemEvent e) {
        if (pl.isStar(e.getItemDrop().getItemStack())) e.setCancelled(true);
    }
    @EventHandler public void swap(PlayerSwapHandItemsEvent e) {
        if (pl.isStar(e.getMainHandItem()) || pl.isStar(e.getOffHandItem())) e.setCancelled(true);
    }
    @EventHandler public void click(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getView().getTopInventory().getHolder(false) instanceof Menu m) {
            e.setCancelled(true);
            int slot = e.getRawSlot();
            var type = e.getClick();
            if (slot >= 0 && slot < m.getInventory().getSize())
                pl.getServer().getScheduler().runTask(pl, () -> {
                    if (p.getOpenInventory().getTopInventory().getHolder(false) == m) m.click(slot, type);
                });
            return;
        }
        int hot = e.getHotbarButton();
        if (pl.isStar(e.getCurrentItem()) || pl.isStar(e.getCursor()) || hot >= 0 && pl.isStar(p.getInventory().getItem(hot))
                || e.getClick() == org.bukkit.event.inventory.ClickType.SWAP_OFFHAND && pl.isStar(p.getInventory().getItemInOffHand()))
            e.setCancelled(true);
    }
    @EventHandler public void drag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder(false) instanceof Menu || pl.isStar(e.getOldCursor())) e.setCancelled(true);
    }
}
