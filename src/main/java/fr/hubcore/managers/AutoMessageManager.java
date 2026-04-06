package fr.hubcore.managers;

import fr.hubcore.HubCore;
import fr.hubcore.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

public class AutoMessageManager {

    private final HubCore plugin;
    private final List<BukkitTask> tasks = new ArrayList<>();

    public AutoMessageManager(HubCore plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        FileConfiguration cfg = plugin.getConfigManager().getMain();
        if (!cfg.getBoolean("auto-messages.enabled", false)) return;

        ConfigurationSection groups = cfg.getConfigurationSection("auto-messages.groups");
        if (groups == null) return;

        for (String groupId : groups.getKeys(false)) {
            try {
                ConfigurationSection group = groups.getConfigurationSection(groupId);
                if (group == null || !group.getBoolean("enabled", true)) continue;

                int          intervalSec = group.getInt("interval", 60);
                boolean      random      = group.getBoolean("random", false);
                List<String> messages    = group.getStringList("messages");
                if (messages.isEmpty()) continue;

                final int[] index = {0};

                BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
                    if (Bukkit.getOnlinePlayers().isEmpty()) return;

                    String raw = random
                            ? messages.get((int) (Math.random() * messages.size()))
                            : messages.get(index[0]++ % messages.size());

                    String global = raw
                            .replace("%server_online%", String.valueOf(Bukkit.getOnlinePlayers().size()))
                            .replace("%server_max%",    String.valueOf(Bukkit.getMaxPlayers()));

                    String[] lines = global.split("\\|");
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        for (String line : lines) {
                            player.sendMessage(ColorUtils.parse(
                                    line.replace("%player_name%", player.getName())));
                        }
                    }
                }, intervalSec * 20L, intervalSec * 20L);

                tasks.add(task);
                plugin.getLogger().info("[AutoMessage] '" + groupId + "' → " + intervalSec
                        + "s, " + messages.size() + " msg, " + (random ? "aléatoire" : "séquentiel"));

            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "[AutoMessage] Erreur groupe '" + groupId + "'", e);
            }
        }
    }

    public void stop() {
        tasks.forEach(BukkitTask::cancel);
        tasks.clear();
    }

    public void reload() { stop(); start(); }
}