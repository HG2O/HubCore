package fr.hubcore.managers;

import fr.hubcore.HubCore;
import fr.hubcore.models.HubPlayer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Gère l'affichage/masquage des joueurs entre eux.
 * Indépendant du vanish — concerne le choix du joueur lui-même.
 */
public class VisibilityManager {

    private final HubCore plugin;
    private boolean defaultVisible;

    public VisibilityManager(HubCore plugin) {
        this.plugin = plugin;
        this.defaultVisible = plugin.getConfigManager().getMain()
                .getBoolean("visibility.default", true);
    }

    public boolean toggle(Player player) {
        HubPlayer hp = plugin.getPlayerStateManager().get(player);
        if (hp == null) return defaultVisible;

        boolean newState = !hp.isPlayersVisible();
        hp.setPlayersVisible(newState);
        applyVisibility(player, hp);
        return newState;
    }

    public void applyVisibility(Player player, HubPlayer hp) {
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(player)) continue;
            HubPlayer otherHp = plugin.getPlayerStateManager().get(other);
            if (otherHp != null && otherHp.isVanished()) continue; // Toujours cacher les vanished

            if (hp.isPlayersVisible()) {
                player.showPlayer(plugin, other);
            } else {
                player.hidePlayer(plugin, other);
            }
        }
    }

    /** Initialise la visibilité d'un nouveau joueur selon les préférences existantes. */
    public void initVisibility(Player newPlayer) {
        HubPlayer newHp = plugin.getPlayerStateManager().get(newPlayer);
        if (newHp == null) return;

        newHp.setPlayersVisible(defaultVisible);

        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(newPlayer)) continue;
            HubPlayer otherHp = plugin.getPlayerStateManager().get(other);

            // Appliquer les prefs du nouveau joueur
            if (!defaultVisible) {
                newPlayer.hidePlayer(plugin, other);
            }
            // Appliquer les prefs des joueurs existants envers le nouveau
            if (otherHp != null && !otherHp.isPlayersVisible()) {
                other.hidePlayer(plugin, newPlayer);
            }
        }
    }
}
