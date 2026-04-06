package fr.hubcore.menu;

import fr.hubcore.HubCore;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;

import java.util.List;
import java.util.Optional;

/**
 * Gère les clics dans les menus personnalisés.
 */
public class MenuListener implements Listener {

    private final HubCore plugin;
    private final MenuActionExecutor executor;

    public MenuListener(HubCore plugin) {
        this.plugin   = plugin;
        this.executor = new MenuActionExecutor(plugin);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() == null) return;
        // Seulement les clics dans l'inventaire supérieur (le menu)
        if (!event.getClickedInventory().equals(event.getView().getTopInventory())) return;

        // Trouver le menu qui correspond au titre de l'inventaire ouvert
        String openTitle = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
                .plainText().serialize(event.getView().title());

        Optional<CustomMenu> menuOpt = plugin.getMenuManager().getMenus().values().stream()
                .filter(m -> {
                    String plain = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
                            .plainText().serialize(fr.hubcore.utils.ColorUtils.parse(m.getTitle()));
                    return plain.equals(openTitle);
                })
                .findFirst();

        if (menuOpt.isEmpty()) return;

        // On est dans un menu HubCore → toujours annuler le clic
        event.setCancelled(true);

        CustomMenu menu = menuOpt.get();
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= menu.getSize()) return;

        menu.getItemAt(slot).ifPresent(item -> {
            List<MenuAction> actions = switch (event.getClick()) {
                case RIGHT, SHIFT_RIGHT -> item.getRightClickActions();
                default                 -> item.getLeftClickActions();
            };
            executor.execute(player, actions);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        // Arrêter le refresh de ce joueur pour tous les menus
        plugin.getMenuManager().getMenus().values()
                .forEach(m -> m.stopRefreshFor(player));
    }
}