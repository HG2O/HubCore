package fr.hubcore.listeners;

import fr.hubcore.HubCore;
import fr.hubcore.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.List;

public class PlayerConnectionListener implements Listener {

    private final HubCore plugin;

    public PlayerConnectionListener(HubCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        FileConfiguration cfg  = plugin.getConfigManager().getMain();
        FileConfiguration msgs = plugin.getConfigManager().getMessages();

        // 1. Enregistrement du joueur
        plugin.getPlayerStateManager().addPlayer(player);

        // 2. Supprimer le message vanilla
        event.joinMessage(null);

        // 3. Téléportation au spawn
        if (cfg.getBoolean("spawn.teleport-on-join", true)) teleportToSpawn(player, cfg);

        // 4. Vanish & visibilité
        plugin.getVanishManager().applyVanishToNewPlayer(player);
        plugin.getVisibilityManager().initVisibility(player);

        // 5. Items hotbar
        plugin.getHotbarManager().giveItems(player);

        // 6. Vol staff (/fly réel)
        if (player.hasPermission("hubcore.fly")) {
            player.setAllowFlight(true);
            player.setFlying(true);
            var hp = plugin.getPlayerStateManager().get(player);
            if (hp != null) hp.setFly(true);
        }

        // 7. Double saut — accorder allow-flight pour que Paper fire PlayerToggleFlightEvent
        plugin.getDoubleJumpManager().grantDoubleJumpFlight(player);

        // 8. Effets différés (5 ticks)
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;

            sendJoinChatMessage(player, msgs);
            applyJoinSound(player, msgs);

            if (plugin.getBossBarManager().isEnabled())
                plugin.getBossBarManager().showToPlayer(player);

            plugin.getScoreboardManager().removeScoreboard(player);

        }, 5L);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        FileConfiguration msgs = plugin.getConfigManager().getMessages();

        boolean quitEnabled = msgs.getBoolean("quit.enabled", false);
        if (quitEnabled) {
            String quitMsg = msgs.getString("quit.message", "")
                    .replace("%player_name%", player.getName());
            event.quitMessage(quitMsg.isBlank() ? null : ColorUtils.parse(quitMsg));
        } else {
            event.quitMessage(null);
        }

        plugin.getBossBarManager().hideFromPlayer(player);
        plugin.getScoreboardManager().removeScoreboard(player);
        plugin.getPlayerStateManager().removePlayer(player);
    }

    // ─── Helpers ──────────────────────────────────────────────

    private void teleportToSpawn(Player player, FileConfiguration cfg) {
        String worldName = cfg.getString("spawn.world", "world");
        org.bukkit.World world = Bukkit.getWorld(worldName);
        if (world == null) { plugin.getLogger().warning("Monde introuvable: " + worldName); return; }
        player.teleport(new Location(world,
                cfg.getDouble("spawn.x", 0.5),
                cfg.getDouble("spawn.y", 64.0),
                cfg.getDouble("spawn.z", 0.5),
                (float) cfg.getDouble("spawn.yaw", 0.0),
                (float) cfg.getDouble("spawn.pitch", 0.0)));
    }

    /**
     * Lit join.chat-message depuis messages.yml.
     * Modifiez messages.yml pour personnaliser ce message.
     */
    private void sendJoinChatMessage(Player player, FileConfiguration msgs) {
        if (!msgs.getBoolean("join.chat-message.enabled", true)) return;

        List<String> lines = msgs.getStringList("join.chat-message.lines");
        if (lines.isEmpty()) return;

        for (String line : lines) {
            String parsed = line
                    .replace("%player_name%",   player.getName())
                    .replace("%server_online%", String.valueOf(Bukkit.getOnlinePlayers().size()))
                    .replace("%server_max%",    String.valueOf(Bukkit.getMaxPlayers()));
            player.sendMessage(ColorUtils.parse(parsed));
        }
    }

    private void applyJoinSound(Player player, FileConfiguration msgs) {
        if (!msgs.getBoolean("join.sound.enabled", true)) return;
        try {
            Sound sound  = Sound.valueOf(msgs.getString("join.sound.type", "ENTITY_PLAYER_LEVELUP"));
            float volume = (float) msgs.getDouble("join.sound.volume", 1.0);
            float pitch  = (float) msgs.getDouble("join.sound.pitch", 1.0);
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Son de join invalide: " + msgs.getString("join.sound.type"));
        }
    }
}