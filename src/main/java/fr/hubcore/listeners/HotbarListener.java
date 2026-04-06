package fr.hubcore.listeners;

import fr.hubcore.HubCore;
import fr.hubcore.models.HubItem;
import fr.hubcore.models.HubItem.ActionType;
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

public class HotbarListener implements Listener {

    private final HubCore plugin;

    public HotbarListener(HubCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() == EquipmentSlot.OFF_HAND) return;

        Player player = event.getPlayer();
        HubItem hubItem = plugin.getHotbarManager().findItem(player.getInventory().getItemInMainHand());
        if (hubItem == null) return;

        event.setCancelled(true);

        Action action = event.getAction();
        HubItem.Action itemAction = null;

        if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
            itemAction = hubItem.getRightClick();
        } else if (action == Action.LEFT_CLICK_AIR || action == Action.LEFT_CLICK_BLOCK) {
            itemAction = hubItem.getLeftClick();
        }

        if (itemAction != null) executeAction(player, itemAction);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (plugin.getHotbarManager().findItem(event.getItemDrop().getItemStack()) != null)
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (event.getCurrentItem() == null) return;
        if (plugin.getHotbarManager().findItem(event.getCurrentItem()) != null)
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSwapHand(PlayerSwapHandItemsEvent event) {
        if (plugin.getHotbarManager().findItem(event.getMainHandItem()) != null
                || plugin.getHotbarManager().findItem(event.getOffHandItem()) != null)
            event.setCancelled(true);
    }

    private void executeAction(Player player, HubItem.Action action) {
        if (action == null || action.type() == ActionType.NONE) return;

        // Son
        if (action.sound() != null && !action.sound().isBlank()) {
            try {
                Sound sound = Sound.valueOf(action.sound().toUpperCase());
                player.playSound(player.getLocation(), sound, action.soundVolume(), action.soundPitch());
            } catch (IllegalArgumentException ignored) {}
        }

        switch (action.type()) {
            case COMMAND -> plugin.getServer().dispatchCommand(player,
                    action.value().replace("%player_name%", player.getName()));

            case CONSOLE_COMMAND -> plugin.getServer().dispatchCommand(
                    plugin.getServer().getConsoleSender(),
                    action.value().replace("%player_name%", player.getName()));

            case MESSAGE -> player.sendMessage(ColorUtils.parse(
                    action.value().replace("%player_name%", player.getName())));

            case TITLE -> {
                String[] parts = action.value().split("\\|", 2);
                player.showTitle(Title.title(
                        ColorUtils.parse(parts[0]),
                        ColorUtils.parse(parts.length > 1 ? parts[1] : ""),
                        Title.Times.times(
                                Duration.ofMillis(200),
                                Duration.ofMillis(2000),
                                Duration.ofMillis(200)
                        )
                ));
            }

            // ✅ OPEN_MENU : ouvre un menu depuis plugins/OriHub/menus/<id>.yml
            case OPEN_MENU -> {
                String menuId = action.value().trim();
                if (menuId.isBlank()) {
                    plugin.getLogger().warning("[HotbarListener] OPEN_MENU sans valeur !");
                    return;
                }
                plugin.getMenuManager().openMenu(player, menuId);
            }
        }
    }
}