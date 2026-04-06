package fr.hubcore.managers;

import fr.hubcore.HubCore;
import fr.hubcore.utils.ColorUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;

/**
 * Envoie des messages automatiques périodiques en broadcast.
 * Supporte plusieurs groupes de messages avec des intervalles indépendants,
 * le mode aléatoire ou séquentiel, et les messages multi-lignes.
 */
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

        // Charger les groupes de messages
        var groupsSec = cfg.getConfigurationSection("auto-messages.groups");
        if (groupsSec == null) {
            // Fallback : ancienne structure (liste plate)
            startLegacy(cfg);
            return;
        }

        for (String groupId : groupsSec.getKeys(false)) {
            var grp = groupsSec.getConfigurationSection(groupId);
            if (grp == null) continue;

            boolean random   = grp.getBoolean("random", false);
            int interval     = grp.getInt("interval", 300); // secondes
            long ticks       = interval * 20L;

            // Chaque groupe a sa propre liste de messages (listes de lignes)
            List<List<String>> messages = parseMessages(grp);
            if (messages.isEmpty()) continue;

            int[] index = {0};

            BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
                if (Bukkit.getOnlinePlayers().isEmpty()) return;

                List<String> msgLines;
                if (random) {
                    int r = (int) (Math.random() * messages.size());
                    msgLines = messages.get(r);
                } else {
                    msgLines = messages.get(index[0] % messages.size());
                    index[0]++;
                }

                broadcast(msgLines);
            }, ticks, ticks);

            tasks.add(task);
            plugin.getLogger().info("AutoMessages groupe '" + groupId + "' démarré (intervalle: " + interval + "s).");
        }
    }

    /**
     * Fallback pour une config simple (liste plate de messages).
     */
    private void startLegacy(FileConfiguration cfg) {
        List<String> rawMessages = cfg.getStringList("auto-messages.messages");
        if (rawMessages.isEmpty()) return;

        int interval  = cfg.getInt("auto-messages.interval", 300);
        boolean random = cfg.getBoolean("auto-messages.random", false);
        long ticks    = interval * 20L;
        int[] index   = {0};

        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (Bukkit.getOnlinePlayers().isEmpty()) return;

            String msg;
            if (random) {
                msg = rawMessages.get((int)(Math.random() * rawMessages.size()));
            } else {
                msg = rawMessages.get(index[0] % rawMessages.size());
                index[0]++;
            }

            Component component = ColorUtils.parse(msg);
            Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(component));

        }, ticks, ticks);

        tasks.add(task);
        plugin.getLogger().info("AutoMessages démarrés (intervalle: " + interval + "s, " + rawMessages.size() + " message(s)).");
    }

    /**
     * Parse les messages d'un groupe.
     * Chaque entrée peut être une String simple ou une liste de lignes.
     */
    private List<List<String>> parseMessages(org.bukkit.configuration.ConfigurationSection grp) {
        List<List<String>> result = new ArrayList<>();

        // Format: messages: [ [...], [...] ]  ou messages: ["line1", "line2"]
        List<?> raw = grp.getList("messages");
        if (raw == null) return result;

        for (Object entry : raw) {
            if (entry instanceof List<?> lines) {
                List<String> msg = new ArrayList<>();
                for (Object line : lines) {
                    if (line instanceof String s) msg.add(s);
                }
                if (!msg.isEmpty()) result.add(msg);
            } else if (entry instanceof String s) {
                result.add(List.of(s));
            }
        }
        return result;
    }

    private void broadcast(List<String> lines) {
        for (String line : lines) {
            Component comp = ColorUtils.parse(line);
            Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(comp));
        }
    }

    public void stop() {
        tasks.forEach(BukkitTask::cancel);
        tasks.clear();
    }

    public void reload() {
        stop();
        start();
    }
}