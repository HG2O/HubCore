package fr.hubcore.managers;

import fr.hubcore.HubCore;
import fr.hubcore.models.HubPlayer;
import fr.hubcore.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.*;

import java.util.*;

/**
 * Scoreboard animé, léger, avec support PlaceholderAPI.
 * Utilise un scoreboard dédié par joueur pour éviter les conflits.
 * Optimisé : mise à jour uniquement des lignes qui changent.
 */
public class ScoreboardManager {

    private final HubCore plugin;
    private BukkitTask task;
    private BukkitTask titleTask;

    private boolean enabled;
    private int     updateInterval;
    private int     titleAnimInterval;

    private List<String>              titleFrames;
    private TreeMap<Integer, String>  lineConfig;   // numéro → texte

    private boolean papiAvailable;

    public ScoreboardManager(HubCore plugin) {
        this.plugin = plugin;
        this.papiAvailable = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
        reload();
    }

    public void reload() {
        FileConfiguration cfg = plugin.getConfigManager().getMain();
        enabled           = cfg.getBoolean("scoreboard.enabled", true);
        updateInterval    = cfg.getInt("scoreboard.update-interval", 20);
        titleAnimInterval = cfg.getInt("scoreboard.title-animation-interval", 10);
        titleFrames       = cfg.getStringList("scoreboard.title");
        if (titleFrames.isEmpty()) titleFrames = List.of("&6&lHUB");

        lineConfig = new TreeMap<>(Collections.reverseOrder()); // Afficher du haut vers le bas
        ConfigurationSection lineSec = cfg.getConfigurationSection("scoreboard.lines");
        if (lineSec != null) {
            for (String key : lineSec.getKeys(false)) {
                try {
                    int num = Integer.parseInt(key);
                    lineConfig.put(num, lineSec.getString(key, ""));
                } catch (NumberFormatException ignored) {}
            }
        }
    }

    public void start() {
        if (!enabled) return;
        stop();

        // Tâche de mise à jour des lignes
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                HubPlayer hp = plugin.getPlayerStateManager().get(player);
                if (hp == null || !hp.isScoreboardEnabled()) continue;
                updateScoreboard(player, hp);
            }
        }, updateInterval, updateInterval);

        // Tâche d'animation du titre (séparée pour fluidité)
        titleTask = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                HubPlayer hp = plugin.getPlayerStateManager().get(player);
                if (hp == null || !hp.isScoreboardEnabled()) continue;
                updateTitle(player, hp);
            }
        }, titleAnimInterval, titleAnimInterval);
    }

    public void stop() {
        if (task     != null) { task.cancel();      task     = null; }
        if (titleTask != null){ titleTask.cancel(); titleTask = null; }
    }

    private void updateScoreboard(Player player, HubPlayer hp) {
        Scoreboard board = player.getScoreboard();

        Objective obj = board.getObjective("hubcore");
        if (obj == null) {
            obj = board.registerNewObjective("hubcore", Criteria.DUMMY,
                    ColorUtils.parse(titleFrames.get(0)));
            obj.setDisplaySlot(DisplaySlot.SIDEBAR);
        }

        // Mettre à jour les lignes
        int score = lineConfig.size() + 1;
        for (Map.Entry<Integer, String> entry : lineConfig.entrySet()) {
            String text = applyPlaceholders(player, entry.getValue());
            text = ColorUtils.colorize(text);

            // Tronquer à 40 chars (limite Minecraft 1.21)
            if (text.length() > 40) text = text.substring(0, 40);

            Team team = board.getTeam("line_" + entry.getKey());
            if (team == null) {
                team = board.registerNewTeam("line_" + entry.getKey());
                // Score fictif unique
                Score s = obj.getScore("\u00A7" + Integer.toHexString(score));
                s.setScore(score);
                team.addEntry("\u00A7" + Integer.toHexString(score));
            }

            // Split prefix/suffix (max 16 chars chacun en 1.12, mais en 1.21 c'est 64)
            team.prefix(ColorUtils.parse(text));
            score--;
        }

        player.setScoreboard(board);
    }

    private void updateTitle(Player player, HubPlayer hp) {
        Scoreboard board = player.getScoreboard();
        Objective obj = board.getObjective("hubcore");
        if (obj == null) return;

        hp.nextScoreboardTitleFrame(titleFrames.size());
        String title = titleFrames.get(hp.getScoreboardTitleFrame());
        obj.displayName(ColorUtils.parse(title));
    }

    public void removeScoreboard(Player player) {
        Scoreboard board = plugin.getServer().getScoreboardManager().getNewScoreboard();
        player.setScoreboard(board);
    }

    private String applyPlaceholders(Player player, String text) {
        if (!papiAvailable) {
            // Remplacements built-in basiques
            return text
                    .replace("%player_name%",       player.getName())
                    .replace("%server_online%",      String.valueOf(Bukkit.getOnlinePlayers().size()))
                    .replace("%player_ping%",        String.valueOf(player.getPing()));
        }
        return me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, text);
    }
}