package fr.hubcore.managers;

import fr.hubcore.HubCore;
import fr.hubcore.models.HubPlayer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Gestion du vanish (invisibilité aux autres joueurs).
 */
public class VanishManager {

    private final HubCore plugin;

    public VanishManager(HubCore plugin) {
        this.plugin = plugin;
    }

    public boolean toggle(Player player) {
        HubPlayer hp = plugin.getPlayerStateManager().get(player);
        if (hp == null) return false;

        if (hp.isVanished()) {
            unvanish(player, hp);
            return false;
        } else {
            vanish(player, hp);
            return true;
        }
    }

    public void vanish(Player player, HubPlayer hp) {
        hp.setVanished(true);
        // Cacher à tous les joueurs non-admin
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (!online.hasPermission("hubcore.vanish")) {
                online.hidePlayer(plugin, player);
            }
        }

        // Faux message de déco si activé
        boolean fakeQuit = plugin.getConfigManager().getMain()
                .getBoolean("vanish.fake-quit-message", true);
        if (fakeQuit) {
            String quitMsg = plugin.getConfigManager().getMessage("quit",
                    "player", player.getName());
            Bukkit.broadcast(fr.hubcore.utils.ColorUtils.parse(quitMsg));
        }

        // Cacher de la tablist
        boolean hideTab = plugin.getConfigManager().getMain()
                .getBoolean("vanish.hide-from-tab", true);
        if (hideTab) {
            player.setPlayerListName(null);
            // Paper 1.21 : utiliser l'API Adventure
        }
    }

    public void unvanish(Player player, HubPlayer hp) {
        hp.setVanished(false);
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.showPlayer(plugin, player);
        }
    }

    /** À appeler quand un nouveau joueur se connecte pour lui cacher les joueurs vanishés. */
    public void applyVanishToNewPlayer(Player newPlayer) {
        for (Player online : Bukkit.getOnlinePlayers()) {
            HubPlayer hp = plugin.getPlayerStateManager().get(online);
            if (hp != null && hp.isVanished() && !newPlayer.hasPermission("hubcore.vanish")) {
                newPlayer.hidePlayer(plugin, online);
            }
        }
    }
}
