package fr.hubcore.managers;

import fr.hubcore.HubCore;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class WorldProtectionManager {

    private final HubCore plugin;
    private BukkitTask timeTask;

    private boolean enabled;
    private final Map<String, Boolean> flags = new HashMap<>();
    private Set<String> protectedWorlds = new HashSet<>();
    private final String bypassPerm = "hubcore.bypass.worldprotection";
    private long fixedTime;
    private boolean alwaysDay;
    private String weather;

    public WorldProtectionManager(HubCore plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        if (timeTask != null) { timeTask.cancel(); timeTask = null; }
        flags.clear();

        FileConfiguration cfg = plugin.getConfigManager().getMain();
        String p = "world-protection.";
        enabled = cfg.getBoolean(p + "enabled", true);

        // Charger tous les flags dynamiquement
        for (String flag : List.of("no-damage","no-hunger","no-block-break","no-block-place",
                "no-item-drop","no-item-pickup","no-pvp","no-fire","no-explosion",
                "no-mob-spawn","no-mob-target","no-weather-change","no-leaf-decay","no-crop-grow")) {
            flags.put(flag, cfg.getBoolean(p + flag, true));
        }

        alwaysDay       = cfg.getBoolean(p + "always-day", true);
        fixedTime       = cfg.getLong(p + "fixed-time", 6000);
        weather         = cfg.getString(p + "weather", "CLEAR");
        protectedWorlds = new HashSet<>(cfg.getStringList(p + "protected-worlds"));

        if (!enabled) return;

        for (World world : plugin.getServer().getWorlds()) {
            if (isProtected(world)) applyWorldRules(world);
        }

        if (alwaysDay) {
            timeTask = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
                for (World world : plugin.getServer().getWorlds()) {
                    if (isProtected(world)) world.setTime(fixedTime);
                }
            }, 0L, 200L);
        }
    }

    private void applyWorldRules(World world) {
        world.setGameRule(org.bukkit.GameRule.DO_FIRE_TICK,       !flags.getOrDefault("no-fire", true));
        world.setGameRule(org.bukkit.GameRule.DO_MOB_SPAWNING,    !flags.getOrDefault("no-mob-spawn", true));
        world.setGameRule(org.bukkit.GameRule.KEEP_INVENTORY,     true);
        world.setGameRule(org.bukkit.GameRule.DO_WEATHER_CYCLE,   !flags.getOrDefault("no-weather-change", true));
        world.setGameRule(org.bukkit.GameRule.DO_DAYLIGHT_CYCLE,  !alwaysDay);
        world.setGameRule(org.bukkit.GameRule.ANNOUNCE_ADVANCEMENTS, false);
        world.setGameRule(org.bukkit.GameRule.MOB_GRIEFING,       false);
        if (alwaysDay) world.setTime(fixedTime);
        if (flags.getOrDefault("no-weather-change", true)) {
            world.setStorm("RAIN".equalsIgnoreCase(weather) || "STORM".equalsIgnoreCase(weather));
            world.setThundering("STORM".equalsIgnoreCase(weather));
        }
    }

    public boolean isProtected(World world) {
        if (!enabled) return false;
        return protectedWorlds.isEmpty() || protectedWorlds.contains(world.getName());
    }

    /** Récupère un flag de protection. Utilisé par WorldProtectionListener. */
    public boolean getFlag(String flag) {
        return flags.getOrDefault(flag, false);
    }

    public String  getBypassPerm() { return bypassPerm; }
    public boolean isEnabled()     { return enabled; }

    // Getters legacy pour compatibilité
    public boolean isNoDamage()     { return getFlag("no-damage"); }
    public boolean isNoHunger()     { return getFlag("no-hunger"); }
    public boolean isNoBlockBreak() { return getFlag("no-block-break"); }
    public boolean isNoBlockPlace() { return getFlag("no-block-place"); }
    public boolean isNoItemDrop()   { return getFlag("no-item-drop"); }
    public boolean isNoItemPickup() { return getFlag("no-item-pickup"); }
    public boolean isNoPvp()        { return getFlag("no-pvp"); }
    public boolean isNoFire()       { return getFlag("no-fire"); }
    public boolean isNoExplosion()  { return getFlag("no-explosion"); }
    public boolean isNoMobTarget()  { return getFlag("no-mob-target"); }
    public boolean isNoLeafDecay()  { return getFlag("no-leaf-decay"); }
    public boolean isNoCropGrow()   { return getFlag("no-crop-grow"); }
}