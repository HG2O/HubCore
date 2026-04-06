package fr.hubcore.listeners;

import fr.hubcore.HubCore;
import fr.hubcore.utils.ColorUtils;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class WorldProtectionListener implements Listener {

    private final HubCore plugin;

    // ✅ BUG 3 FIX : Cooldown ender-pearl par joueur (timestamp ms)
    private final Map<UUID, Long> enderPearlCooldowns = new ConcurrentHashMap<>();

    public WorldProtectionListener(HubCore plugin) { this.plugin = plugin; }

    private boolean isProtected(org.bukkit.World w) { return plugin.getWorldProtectionManager().isProtected(w); }
    private boolean canBypass(Player p)              { return p.hasPermission(plugin.getWorldProtectionManager().getBypassPerm()); }
    private boolean flag(String f)                   { return plugin.getWorldProtectionManager().getFlag(f); }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent e) {
        if (!flag("no-block-break") || !isProtected(e.getBlock().getWorld()) || canBypass(e.getPlayer())) return;
        e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent e) {
        if (!flag("no-block-place") || !isProtected(e.getBlock().getWorld()) || canBypass(e.getPlayer())) return;
        e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (!flag("no-damage") || !isProtected(p.getWorld())) return;
        e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPvp(EntityDamageByEntityEvent e) {
        if (!flag("no-pvp") || !(e.getDamager() instanceof Player p)) return;
        if (!isProtected(p.getWorld())) return;
        e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHunger(FoodLevelChangeEvent e) {
        if (!(e.getEntity() instanceof Player p) || !flag("no-hunger") || !isProtected(p.getWorld())) return;
        e.setCancelled(true);
        p.setFoodLevel(20);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent e) {
        if (!flag("no-item-drop") || !isProtected(e.getPlayer().getWorld()) || canBypass(e.getPlayer())) return;
        e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent e) {
        if (!(e.getEntity() instanceof Player p) || !flag("no-item-pickup") || !isProtected(p.getWorld())) return;
        e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExplosion(EntityExplodeEvent e) {
        if (!flag("no-explosion") || !isProtected(e.getEntity().getWorld())) return;
        e.blockList().clear();
        e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMobTarget(EntityTargetLivingEntityEvent e) {
        if (!flag("no-mob-target") || !(e.getTarget() instanceof Player) || !isProtected(e.getEntity().getWorld())) return;
        e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLeafDecay(LeavesDecayEvent e) {
        if (!flag("no-leaf-decay") || !isProtected(e.getBlock().getWorld())) return;
        e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCropGrow(BlockGrowEvent e) {
        if (!flag("no-crop-grow") || !isProtected(e.getBlock().getWorld())) return;
        e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFire(BlockBurnEvent e) {
        if (!flag("no-fire") || !isProtected(e.getBlock().getWorld())) return;
        e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onWeather(WeatherChangeEvent e) {
        if (!isProtected(e.getWorld())) return;
        e.setCancelled(true);
    }

    /**
     * ✅ BUG 3 FIX : Gestion de l'ender pearl avec cooldown configurable.
     *
     * Si ender-pearl-cooldown = 0 dans config.yml → la pearl est complètement bloquée.
     * Si ender-pearl-cooldown > 0 → la pearl est autorisée avec un cooldown en secondes.
     * Les joueurs avec bypass peuvent toujours lancer sans cooldown.
     */
    @EventHandler(priority = EventPriority.LOW)
    public void onEnderPearlInteract(PlayerInteractEvent e) {
        if (e.getHand() == EquipmentSlot.OFF_HAND) return;
        if (e.getItem() == null || e.getItem().getType() != Material.ENDER_PEARL) return;

        Player p = e.getPlayer();
        if (!isProtected(p.getWorld()) || canBypass(p)) return;

        int cooldownSec = plugin.getConfigManager().getMain()
                .getInt("world-protection.ender-pearl-cooldown", 0);

        // Cooldown = 0 → bloquer complètement les ender pearls
        if (cooldownSec <= 0) {
            e.setCancelled(true);
            return;
        }

        // Vérifier si le joueur est en cooldown
        long now  = System.currentTimeMillis();
        Long last = enderPearlCooldowns.get(p.getUniqueId());

        if (last != null && now - last < cooldownSec * 1000L) {
            // En cooldown : annuler et afficher le temps restant
            e.setCancelled(true);
            long remaining = (long) Math.ceil((cooldownSec * 1000L - (now - last)) / 1000.0);
            String msg = plugin.getConfigManager().getMessages()
                    .getString("ender-pearl.cooldown", "&cEnder Pearl en recharge : &e{time}s")
                    .replace("{time}", String.valueOf(remaining));
            p.sendActionBar(ColorUtils.parse(msg));
            return;
        }

        // Pas en cooldown → autoriser et enregistrer le timestamp
        enderPearlCooldowns.put(p.getUniqueId(), now);
    }

    /**
     * Double sécurité : si la pearl passe quand même, on rembourse.
     * (Uniquement quand cooldown = 0, sinon le lancer est déjà autorisé.)
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEnderPearlLaunch(ProjectileLaunchEvent e) {
        if (e.getEntity().getType() != EntityType.ENDER_PEARL) return;
        if (!(e.getEntity().getShooter() instanceof Player p)) return;
        if (!isProtected(p.getWorld()) || canBypass(p)) return;

        int cooldownSec = plugin.getConfigManager().getMain()
                .getInt("world-protection.ender-pearl-cooldown", 0);

        // Si cooldown = 0, bloquer le lancer et rembourser
        if (cooldownSec <= 0) {
            e.setCancelled(true);
            plugin.getServer().getScheduler().runTask(plugin, () ->
                    p.getInventory().addItem(new ItemStack(Material.ENDER_PEARL))
            );
        }
        // Si cooldown > 0, le lancer a déjà été autorisé par onEnderPearlInteract
    }

    /** Nettoyer le cooldown quand un joueur se déconnecte. */
    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        enderPearlCooldowns.remove(e.getPlayer().getUniqueId());
    }
}