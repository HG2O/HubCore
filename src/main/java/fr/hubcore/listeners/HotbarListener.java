package fr.hubcore.listeners;

import fr.hubcore.HubCore;
import fr.hubcore.models.HubItem;
import fr.hubcore.utils.ColorUtils;
import net.kyori.adventure.title.Title;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.time.Duration;

/**
 * Gère les interactions avec les items de la hotbar.
 *
 * FIX : suppression du conflit d'import entre org.bukkit.event.block.Action
 * et fr.hubcore.models.HubItem.Action (la boussole ne répondait pas aux clics).
 * On utilise désormais HubItem.Action via son chemin complet qualifié.
 */
public class HotbarListener implements Listener {

    private final HubCore plugin;

    public HotbarListener(HubCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() == EquipmentSlot.OFF_HAND) return;

        Player  player  = event.getPlayer();
        HubItem hubItem = plugin.getHotbarManager().findItem(player.getInventory().getItemInMainHand());
        if (hubItem == null) return;

        event.setCancelled(true);

        // org.bukkit.event.block.Action — pas de conflit d'import
        Action bukktAction = event.getAction();
        HubItem.Action itemAction = null;

        if (bukktAction == Action.RIGHT_CLICK_AIR || bukktAction == Action.RIGHT_CLICK_BLOCK) {
            itemAction = hubItem.getRightClick();
        } else if (bukktAction == Action.LEFT_CLICK_AIR || bukktAction == Action.LEFT_CLICK_BLOCK) {
            itemAction = hubItem.getLeftClick();
        }

        if (itemAction != null) {
            executeAction(player, itemAction);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        HubItem hubItem = plugin.getHotbarManager().findItem(event.getItemDrop().getItemStack());
        if (hubItem != null) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (event.getCurrentItem() == null) return;
        HubItem hubItem = plugin.getHotbarManager().findItem(event.getCurrentItem());
        if (hubItem != null) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSwapHand(PlayerSwapHandItemsEvent event) {
        HubItem hubItem = plugin.getHotbarManager().findItem(event.getMainHandItem());
        if (hubItem == null) hubItem = plugin.getHotbarManager().findItem(event.getOffHandItem());
        if (hubItem != null) event.setCancelled(true);
    }

    // ─── Exécution de l'action ───────────────────────────────

    private void executeAction(Player player, HubItem.Action action) {
        if (action == null || action.type() == HubItem.ActionType.NONE) return;

        if (action.sound() != null && !action.sound().isBlank()) {
            try {
                Sound sound = Sound.valueOf(action.sound().toUpperCase());
                player.playSound(player.getLocation(), sound, action.soundVolume(), action.soundPitch());
            } catch (IllegalArgumentException ignored) {}
        }

        switch (action.type()) {

            case COMMAND -> {
                String cmd = action.value().replace("%player_name%", player.getName());
                plugin.getServer().dispatchCommand(player, cmd);
            }

            case MESSAGE -> {
                String msg = action.value().replace("%player_name%", player.getName());
                player.sendMessage(ColorUtils.parse(msg));
            }

            case OPEN_MENU -> {
                String menuId = action.value().trim();
                plugin.getMenuManager().getMenu(menuId).ifPresentOrElse(
                        menu -> plugin.getServer().getScheduler()
                                .runTask(plugin, () -> menu.open(player)),
                        () -> plugin.getLogger().warning("Menu introuvable : " + menuId)
                );
            }

            case TITLE -> {
                String[] parts = action.value().split("\\|", 2);
                String title    = parts.length > 0 ? parts[0] : "";
                String subtitle = parts.length > 1 ? parts[1] : "";
                player.showTitle(Title.title(
                        ColorUtils.parse(title),
                        ColorUtils.parse(subtitle),
                        Title.Times.times(
                                Duration.ofMillis(200),
                                Duration.ofMillis(2000),
                                Duration.ofMillis(200)
                        )
                ));
            }

            default -> {}
        }
    }
}