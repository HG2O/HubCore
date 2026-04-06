package fr.hubcore.listeners;

import fr.hubcore.HubCore;
import fr.hubcore.models.HubPlayer;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;

/**
 * Double saut via PlayerToggleFlightEvent.
 *
 * Sur Paper 1.21, il faut que allow-flight soit true côté serveur pour que
 * l'event soit déclenché. On gère ça dans onJoin et onLand.
 */
public class DoubleJumpListener implements Listener {

    private final HubCore plugin;

    public DoubleJumpListener(HubCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFlightToggle(PlayerToggleFlightEvent event) {
        Player player = event.getPlayer();

        if (player.getGameMode() == GameMode.CREATIVE
                || player.getGameMode() == GameMode.SPECTATOR) return;

        HubPlayer hp = plugin.getPlayerStateManager().get(player);
        if (hp == null) return;

        // Si le joueur a le vrai /fly actif, ne pas intercepter
        if (hp.isFly()) return;

        if (!plugin.getDoubleJumpManager().isEnabled()) return;

        String perm = plugin.getConfigManager().getMain()
                .getString("double-jump.permission", "hubcore.doublejump");
        if (!player.hasPermission(perm)) return;

        // Annuler le vol → déclencher le double saut
        event.setCancelled(true);
        plugin.getDoubleJumpManager().performDoubleJump(player);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        // Optimisation : ne traiter que si Y a changé
        if (event.getFrom().getBlockY() == event.getTo().getBlockY()) return;

        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE
                || player.getGameMode() == GameMode.SPECTATOR) return;

        HubPlayer hp = plugin.getPlayerStateManager().get(player);
        if (hp == null) return;

        // Réinitialiser au sol
        if (player.isOnGround() && !player.isFlying()) {
            plugin.getDoubleJumpManager().onLand(player);
        }
    }
}