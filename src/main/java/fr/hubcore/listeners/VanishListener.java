package fr.hubcore.listeners;

import fr.hubcore.HubCore;
import fr.hubcore.models.HubPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * S'assure que les joueurs vanishés restent invisibles
 * pour les nouveaux joueurs qui se connectent.
 */
public class VanishListener implements Listener {

    private final HubCore plugin;

    public VanishListener(HubCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player newPlayer = event.getPlayer();
        // Cacher le nouveau joueur des joueurs qui ont désactivé la visibilité
        // (géré dans VisibilityManager.initVisibility)
        // Ici on re-cache les vanished du point de vue du nouveau joueur
        // → déjà fait dans PlayerConnectionListener, mais on double-vérifie
        plugin.getVanishManager().applyVanishToNewPlayer(newPlayer);

        // Cacher le nouveau joueur vanishé aux autres (si reconnecté vanishé — cas rare)
        HubPlayer hp = plugin.getPlayerStateManager().get(newPlayer);
        if (hp != null && hp.isVanished()) {
            for (Player online : plugin.getServer().getOnlinePlayers()) {
                if (!online.equals(newPlayer) && !online.hasPermission("hubcore.vanish")) {
                    online.hidePlayer(plugin, newPlayer);
                }
            }
        }
    }
}
