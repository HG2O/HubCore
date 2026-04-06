package fr.hubcore.managers;

import fr.hubcore.HubCore;
import fr.hubcore.utils.ColorUtils;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gère la BossBar globale (Adventure API, 1.21+).
 * Chaque joueur a sa propre bossbar pour permettre des messages personnalisés.
 */
public class BossBarManager {

    private final HubCore plugin;
    private BukkitTask task;

    private boolean      enabled;
    private boolean      animated;
    private int          animInterval;
    private int          duration;       // 0 = permanent
    private List<String> animLines;
    private int          currentFrame   = 0;

    private BossBar.Color  color;
    private BossBar.Overlay overlay;
    private float          progress;

    // Bossbar unique par joueur (Adventure)
    private final Map<UUID, BossBar> bossBars = new ConcurrentHashMap<>();

    public BossBarManager(HubCore plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        FileConfiguration cfg = plugin.getConfigManager().getMain();
        enabled     = cfg.getBoolean("bossbar.enabled", false);
        animated    = cfg.getBoolean("bossbar.animated", false);
        animInterval= cfg.getInt("bossbar.animation-interval", 20);
        duration    = cfg.getInt("bossbar.duration", 0);
        animLines   = cfg.getStringList("bossbar.animation-lines");
        progress    = (float) cfg.getDouble("bossbar.progress", 1.0);

        try { color = BossBar.Color.valueOf(cfg.getString("bossbar.color", "YELLOW")); }
        catch (IllegalArgumentException e) { color = BossBar.Color.YELLOW; }
        try { overlay = BossBar.Overlay.valueOf(cfg.getString("bossbar.style", "PROGRESS")); }
        catch (IllegalArgumentException e) { overlay = BossBar.Overlay.PROGRESS; }
    }

    public void start() {
        if (!enabled || !animated) return;
        stop();
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            if (animLines.isEmpty()) return;
            currentFrame = (currentFrame + 1) % animLines.size();
            for (BossBar bb : bossBars.values()) {
                bb.name(ColorUtils.parse(animLines.get(currentFrame)));
            }
        }, animInterval, animInterval);
    }

    public void stop() {
        if (task != null) { task.cancel(); task = null; }
    }

    public void showToPlayer(Player player) {
        if (!enabled) return;

        FileConfiguration cfg = plugin.getConfigManager().getMain();
        String title = cfg.getString("bossbar.title", "&6Hub");
        BossBar bb = BossBar.bossBar(
                ColorUtils.parse(title),
                progress, color, overlay
        );
        bossBars.put(player.getUniqueId(), bb);
        player.showBossBar(bb);

        // Supprimer après X secondes si duration > 0
        if (duration > 0) {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                hideFromPlayer(player);
            }, duration * 20L);
        }
    }

    public void hideFromPlayer(Player player) {
        BossBar bb = bossBars.remove(player.getUniqueId());
        if (bb != null) player.hideBossBar(bb);
    }

    public boolean isEnabled() { return enabled; }
}
