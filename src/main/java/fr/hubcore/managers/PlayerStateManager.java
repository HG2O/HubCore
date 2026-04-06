package fr.hubcore.managers;

import fr.hubcore.HubCore;
import fr.hubcore.models.HubPlayer;
import org.bukkit.GameMode;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gère le cycle de vie des HubPlayer (création/suppression/cache).
 * Thread-safe via ConcurrentHashMap.
 */
public class PlayerStateManager {

    private final HubCore plugin;
    private final Map<UUID, HubPlayer> players = new ConcurrentHashMap<>();

    private GameMode defaultGameMode;
    private double   defaultHealth;
    private int      defaultFood;
    private boolean  clearInventory;
    private boolean  clearEffects;

    public PlayerStateManager(HubCore plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        FileConfiguration cfg = plugin.getConfigManager().getMain();
        defaultGameMode  = parseGameMode(cfg.getString("player-settings.gamemode", "ADVENTURE"));
        defaultHealth    = cfg.getDouble("player-settings.health", 20.0);
        defaultFood      = cfg.getInt("player-settings.food", 20);
        clearInventory   = cfg.getBoolean("player-settings.clear-inventory", false);
        clearEffects     = cfg.getBoolean("player-settings.clear-effects", true);
    }

    // ─── Lifecycle ───────────────────────────────────
    public HubPlayer addPlayer(Player player) {
        HubPlayer hp = new HubPlayer(player);
        players.put(player.getUniqueId(), hp);
        applyDefaults(player, hp);
        return hp;
    }

    public void removePlayer(Player player) {
        players.remove(player.getUniqueId());
    }

    public HubPlayer get(Player player) {
        return players.get(player.getUniqueId());
    }

    public HubPlayer get(UUID uuid) {
        return players.get(uuid);
    }

    public Collection<HubPlayer> getAll() {
        return Collections.unmodifiableCollection(players.values());
    }

    // ─── Appliquer les paramètres par défaut ─────────
    private void applyDefaults(Player player, HubPlayer hp) {
        player.setGameMode(defaultGameMode);

        if (clearInventory) player.getInventory().clear();
        if (clearEffects) {
            for (PotionEffect effect : player.getActivePotionEffects()) {
                player.removePotionEffect(effect.getType());
            }
        }

        // Santé & nourriture
        player.setHealth(Math.min(defaultHealth, player.getAttribute(
                org.bukkit.attribute.Attribute.MAX_HEALTH).getValue()));
        player.setFoodLevel(defaultFood);
        player.setSaturation(20f);

        // Vol
        boolean allowFly = plugin.getConfigManager().getMain()
                .getBoolean("player-settings.allow-flight", false);
        player.setAllowFlight(allowFly);
        player.setFlying(false);
        hp.setFly(false);
    }

    private GameMode parseGameMode(String name) {
        try {
            return GameMode.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("GameMode invalide: " + name + " → utilisation d'ADVENTURE");
            return GameMode.ADVENTURE;
        }
    }
}