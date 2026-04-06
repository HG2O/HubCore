package fr.hubcore.managers;

import fr.hubcore.HubCore;
import fr.hubcore.models.HubPlayer;
import fr.hubcore.utils.ColorUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;

/**
 * Gère le header/footer de la tablist avec animations et PlaceholderAPI.
 */
public class TablistManager {

    private final HubCore plugin;
    private BukkitTask task;

    private boolean      enabled;
    private int          updateInterval;
    private boolean      animated;
    private int          animInterval;
    private List<String> headerLines;
    private List<String> footerLines;

    private boolean papiAvailable;

    public TablistManager(HubCore plugin) {
        this.plugin = plugin;
        this.papiAvailable = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
        reload();
    }

    public void reload() {
        FileConfiguration cfg = plugin.getConfigManager().getMain();
        enabled        = cfg.getBoolean("tablist.enabled", true);
        updateInterval = cfg.getInt("tablist.update-interval", 40);
        animated       = cfg.getBoolean("tablist.animated", false);
        animInterval   = cfg.getInt("tablist.animation-interval", 30);
        headerLines    = cfg.getStringList("tablist.header");
        footerLines    = cfg.getStringList("tablist.footer");
    }

    public void start() {
        if (!enabled) return;
        stop();

        task = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                updateTablist(player);
            }
        }, updateInterval, updateInterval);
    }

    public void stop() {
        if (task != null) { task.cancel(); task = null; }
    }

    private void updateTablist(Player player) {
        HubPlayer hp = plugin.getPlayerStateManager().get(player);
        if (hp == null) return;

        // Construire le header
        Component header = buildComponent(player, headerLines);
        Component footer = buildComponent(player, footerLines);

        player.sendPlayerListHeaderAndFooter(header, footer);
    }

    private Component buildComponent(Player player, List<String> lines) {
        if (lines.isEmpty()) return Component.empty();

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            String line = applyPlaceholders(player, lines.get(i));
            sb.append(line);
            if (i < lines.size() - 1) sb.append("\n");
        }
        return ColorUtils.parse(sb.toString());
    }

    private String applyPlaceholders(Player player, String text) {
        if (papiAvailable) {
            return me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, text);
        }
        return text
                .replace("%player_name%",        player.getName())
                .replace("%server_online%",       String.valueOf(Bukkit.getOnlinePlayers().size()))
                .replace("%server_max_players%",  String.valueOf(Bukkit.getMaxPlayers()))
                .replace("%player_ping%",         String.valueOf(player.getPing()));
    }
}
