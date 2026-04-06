package fr.hubcore.listeners;

import fr.hubcore.HubCore;
import fr.hubcore.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

/**
 * Téléporte le joueur au spawn lorsqu'il tombe dans le vide.
 * Optimisé : vérifie uniquement si Y a changé ET est en dessous du seuil.
 */
public class VoidListener implements Listener {

    private final HubCore plugin;

    public VoidListener(HubCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        FileConfiguration cfg = plugin.getConfigManager().getMain();
        if (!cfg.getBoolean("spawn.teleport-on-void", true)) return;

        // Optimisation : ne traiter que si Y a changé
        if (event.getFrom().getY() == event.getTo().getY()) return;

        Player player = event.getPlayer();
        double voidY  = cfg.getDouble("spawn.void-y", -64);

        if (event.getTo().getY() > voidY) return;
        if (!plugin.getWorldProtectionManager().isProtected(player.getWorld())) return;

        // Téléporter au spawn
        String worldName = cfg.getString("spawn.world", "world");
        org.bukkit.World world = Bukkit.getWorld(worldName);
        if (world == null) return;

        double x   = cfg.getDouble("spawn.x", 0.5);
        double y   = cfg.getDouble("spawn.y", 64.0);
        double z   = cfg.getDouble("spawn.z", 0.5);
        float  yaw = (float) cfg.getDouble("spawn.yaw", 0.0);
        float  pit = (float) cfg.getDouble("spawn.pitch", 0.0);

        player.teleport(new Location(world, x, y, z, yaw, pit));

        String msg = plugin.getConfigManager().getMessage("void-teleport");
        if (!msg.isBlank()) {
            player.sendMessage(ColorUtils.parse(msg));
        }
    }
}
