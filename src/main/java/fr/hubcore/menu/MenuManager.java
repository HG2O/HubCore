package fr.hubcore.menu;

import fr.hubcore.HubCore;
import fr.hubcore.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.logging.Level;

/**
 * Charge et gère les menus GUI depuis plugins/OriHub/menus/*.yml
 * Chaque fichier = un menu. Nom du fichier = identifiant du menu.
 */
public class MenuManager implements Listener {

    private final HubCore plugin;
    private final Map<String, MenuDef> menus = new HashMap<>();
    private final Map<UUID, String>    open  = new HashMap<>();

    public MenuManager(HubCore plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        menus.clear();
        plugin.getConfigManager().getAllMenus().forEach((name, cfg) -> {
            try {
                menus.put(name, parseMenu(name, cfg));
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Erreur parsing menu : " + name, e);
            }
        });
    }

    private MenuDef parseMenu(String id, FileConfiguration cfg) {
        String  title  = cfg.getString("title", id);
        int     rows   = Math.max(1, Math.min(6, cfg.getInt("rows", 3)));
        ItemStack filler = buildItem(cfg.getConfigurationSection("fill"));

        Map<Integer, MenuSlot> slots = new LinkedHashMap<>();
        ConfigurationSection itemsSec = cfg.getConfigurationSection("items");
        if (itemsSec != null) {
            for (String key : itemsSec.getKeys(false)) {
                try {
                    int slot = Integer.parseInt(key);
                    ConfigurationSection is = itemsSec.getConfigurationSection(key);
                    if (is == null) continue;
                    ItemStack item = buildItem(is);
                    if (item == null) continue;
                    List<String> actions = is.getStringList("actions");
                    slots.put(slot, new MenuSlot(item, actions));
                } catch (NumberFormatException ignored) {
                    plugin.getLogger().warning("Slot invalide dans le menu '" + id + "': " + key);
                }
            }
        }
        return new MenuDef(title, rows, filler, slots);
    }

    /** Ouvre un menu pour un joueur. Retourne false si introuvable. */
    public boolean openMenu(Player player, String menuId) {
        MenuDef def = menus.get(menuId);
        if (def == null) {
            plugin.getLogger().warning("Menu introuvable : '" + menuId
                    + "'. Disponibles : " + menus.keySet());
            player.sendMessage(ColorUtils.parse(
                    plugin.getConfigManager().getMessage("system.prefix")
                            + "&cMenu introuvable : " + menuId));
            return false;
        }

        Inventory inv = Bukkit.createInventory(null, def.rows() * 9,
                ColorUtils.parse(def.title()));

        if (def.filler() != null) {
            for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, def.filler().clone());
        }
        def.slots().forEach((slot, ms) -> {
            if (slot >= 0 && slot < inv.getSize())
                inv.setItem(slot, ms.item().clone());
        });

        open.put(player.getUniqueId(), menuId);
        player.openInventory(inv);
        return true;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String menuId = open.get(player.getUniqueId());
        if (menuId == null) return;

        event.setCancelled(true);
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        MenuDef def  = menus.get(menuId);
        if (def == null) return;
        MenuSlot slot = def.slots().get(event.getSlot());
        if (slot == null) return;

        for (String action : slot.actions()) runAction(player, action);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player p) open.remove(p.getUniqueId());
    }

    private void runAction(Player player, String raw) {
        if (raw == null || raw.isBlank()) return;
        String upper = raw.toUpperCase();

        if (upper.equals("CLOSE")) {
            player.closeInventory();
        } else if (upper.startsWith("CONSOLE:")) {
            String cmd = raw.substring(8).trim().replace("%player_name%", player.getName());
            plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(), cmd);
        } else if (upper.startsWith("PLAYER:")) {
            String cmd = raw.substring(7).trim().replace("%player_name%", player.getName());
            plugin.getServer().dispatchCommand(player, cmd);
        } else if (upper.startsWith("MESSAGE:")) {
            String msg = raw.substring(8).trim().replace("%player_name%", player.getName());
            player.sendMessage(ColorUtils.parse(msg));
        } else if (upper.startsWith("OPEN:")) {
            openMenu(player, raw.substring(5).trim());
        } else {
            // Fallback : commande console
            plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(),
                    raw.replace("%player_name%", player.getName()));
        }
    }

    private ItemStack buildItem(ConfigurationSection sec) {
        if (sec == null) return null;
        Material mat = Material.matchMaterial(sec.getString("material", "STONE"));
        if (mat == null || mat == Material.AIR) return null;

        ItemStack item = new ItemStack(mat);
        ItemMeta  meta = item.getItemMeta();
        if (meta == null) return item;

        String name = sec.getString("name", "");
        if (!name.isBlank()) {
            meta.displayName(ColorUtils.parse("<!italic>" + ColorUtils.toMiniMessage(name)));
        }

        List<String> lore = sec.getStringList("lore");
        if (!lore.isEmpty()) {
            meta.lore(lore.stream()
                    .map(l -> ColorUtils.parse("<!italic>" + ColorUtils.toMiniMessage(l)))
                    .toList());
        }

        meta.addItemFlags(ItemFlag.values());
        meta.setUnbreakable(true);
        item.setItemMeta(meta);
        return item;
    }

    // ─── Records internes ─────────────────────────────────
    record MenuDef(String title, int rows, ItemStack filler, Map<Integer, MenuSlot> slots) {}
    record MenuSlot(ItemStack item, List<String> actions) {}
}