package fr.hubcore.managers;

import fr.hubcore.HubCore;
import fr.hubcore.models.HubPlayer;
import fr.hubcore.utils.ColorUtils;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gère le double saut.
 *
 * Fonctionnement Paper 1.21 :
 *   - Le joueur doit avoir setAllowFlight(true) pour que appuyer 2x espace
 *     déclenche PlayerToggleFlightEvent.
 *   - On ne l'autorise PAS à voler réellement : on annule l'event et on
 *     applique une vélocité à la place.
 *   - Après le saut, on remet setAllowFlight(true) dès qu'il touche le sol
 *     pour permettre un nouveau double saut.
 */
public class DoubleJumpManager {

    private final HubCore plugin;
    private final ConcurrentHashMap<UUID, Boolean> inAir = new ConcurrentHashMap<>();

    private boolean  enabled;
    private String   permission;
    private double   verticalBoost;
    private double   horizontalBoost;
    private int      cooldown;

    private boolean  particlesEnabled;
    private Particle particleType;
    private int      particleCount;
    private double   particleOffsetX, particleOffsetY, particleOffsetZ;
    private double   particleSpeed;

    private boolean soundEnabled;
    private Sound   soundType;
    private float   soundVolume;
    private float   soundPitch;

    public DoubleJumpManager(HubCore plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        FileConfiguration cfg = plugin.getConfigManager().getMain();
        String path = "double-jump.";

        enabled         = cfg.getBoolean(path + "enabled", true);
        permission      = cfg.getString(path + "permission", "hubcore.doublejump");
        verticalBoost   = cfg.getDouble(path + "vertical-boost", 0.8);
        horizontalBoost = cfg.getDouble(path + "horizontal-boost", 0.4);
        cooldown        = cfg.getInt(path + "cooldown", 3);

        particlesEnabled = cfg.getBoolean(path + "particles.enabled", true);
        particleOffsetX  = cfg.getDouble(path + "particles.offset-x", 0.5);
        particleOffsetY  = cfg.getDouble(path + "particles.offset-y", 0.1);
        particleOffsetZ  = cfg.getDouble(path + "particles.offset-z", 0.5);
        particleCount    = cfg.getInt(path + "particles.count", 30);
        particleSpeed    = cfg.getDouble(path + "particles.speed", 0.1);
        try {
            particleType = Particle.valueOf(cfg.getString(path + "particles.type", "CLOUD"));
        } catch (IllegalArgumentException e) {
            particleType = Particle.CLOUD;
        }

        soundEnabled = cfg.getBoolean(path + "sound.enabled", true);
        soundVolume  = (float) cfg.getDouble(path + "sound.volume", 1.0);
        soundPitch   = (float) cfg.getDouble(path + "sound.pitch", 1.5);
        try {
            soundType = Sound.valueOf(cfg.getString(path + "sound.type", "ENTITY_BLAZE_SHOOT"));
        } catch (IllegalArgumentException e) {
            soundType = Sound.ENTITY_BLAZE_SHOOT;
        }
    }

    /**
     * Accorde la permission de "voler" (sans voler réellement) pour que
     * Paper puisse déclencher PlayerToggleFlightEvent quand le joueur
     * appuie deux fois sur espace.
     *
     * À appeler à la connexion et après chaque atterrissage.
     */
    public void grantDoubleJumpFlight(Player player) {
        if (!enabled) return;
        if (!player.hasPermission(permission)) return;
        HubPlayer hp = plugin.getPlayerStateManager().get(player);
        if (hp == null || hp.isFly()) return;  // ne pas écraser le vrai /fly
        player.setAllowFlight(true);
        player.setFlying(false);
    }

    public boolean performDoubleJump(Player player) {
        if (!enabled) return false;
        if (!player.hasPermission(permission)) return false;

        HubPlayer hp = plugin.getPlayerStateManager().get(player);
        if (hp == null) return false;

        // Cooldown
        if (hp.isDoubleJumpOnCooldown()) {
            String msg = plugin.getConfigManager().getMessages()
                    .getString("double-jump.cooldown", "&cDouble saut en recharge : &e{time}s")
                    .replace("{time}", String.valueOf(hp.getRemainingCooldownSeconds()));
            player.sendActionBar(ColorUtils.parse(msg));
            return false;
        }

        if (hp.isDoubleJumpUsed()) return false;

        hp.setDoubleJumpUsed(true);

        // Vélocité
        Vector velocity = player.getLocation().getDirection()
                .multiply(horizontalBoost)
                .setY(verticalBoost);
        player.setVelocity(velocity);

        // Particules (fumée = CLOUD)
        if (particlesEnabled) {
            player.getWorld().spawnParticle(
                    particleType,
                    player.getLocation(),
                    particleCount,
                    particleOffsetX, particleOffsetY, particleOffsetZ,
                    particleSpeed
            );
        }

        // Son
        if (soundEnabled) {
            player.playSound(player.getLocation(), soundType, soundVolume, soundPitch);
        }

        // Pendant le cooldown : retirer le vol pour qu'un 3e appui ne fasse rien
        player.setAllowFlight(false);

        // Cooldown → redonner le vol après
        if (cooldown > 0) {
            hp.setDoubleJumpCooldown(cooldown);
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                hp.clearDoubleJumpCooldown();
                if (player.isOnline()) grantDoubleJumpFlight(player);
            }, cooldown * 20L);
        }

        return true;
    }

    /** Appelé quand le joueur touche le sol. */
    public void onLand(Player player) {
        HubPlayer hp = plugin.getPlayerStateManager().get(player);
        if (hp == null) return;
        if (!hp.isDoubleJumpOnCooldown()) {
            hp.setDoubleJumpUsed(false);
            grantDoubleJumpFlight(player);
        }
    }

    public void clearAll() { inAir.clear(); }
    public boolean isEnabled() { return enabled; }
    public String getPermission() { return permission; }
}