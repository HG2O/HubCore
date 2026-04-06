package fr.hubcore.managers;

import fr.hubcore.HubCore;
import fr.hubcore.models.HubItem;
import fr.hubcore.models.HubItem.Action;
import fr.hubcore.models.HubItem.ActionType;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.logging.Level;

/**
 * Charge les items hotbar depuis config.yml.
 * Entièrement configurable : ajout/retrait d'items sans toucher au code.
 *
 * Structure config.yml :
 * hotbar:
 *   items:
 *     mon_item:
 *       slot: 0
 *       material: COMPASS
 *       name: "&6Ma Boussole"
 *       lore:
 *         - "&7Clic droit pour ouvrir"
 *       enchanted: false
 *       right-click:
 *         type: CONSOLE_COMMAND   # COMMAND, CONSOLE_COMMAND, MESSAGE, TITLE, NONE
 *         value: "selector %player_name%"
 *         sound: UI_BUTTON_CLICK
 *         sound-volume: 1.0
 *         sound-pitch: 1.0
 *       left-click:
 *         type: NONE
 */
public class HotbarManager {

    private final HubCore plugin;
    private final List<HubItem> items = new ArrayList<>();
    private boolean enabled;
    private boolean giveOnJoin;

    public HotbarManager(HubCore plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        items.clear();
        var cfg    = plugin.getConfigManager().getMain();
        enabled    = cfg.getBoolean("hotbar.enabled", true);
        giveOnJoin = cfg.getBoolean("hotbar.give-on-join", true);
        if (!enabled) return;

        ConfigurationSection sec = cfg.getConfigurationSection("hotbar.items");
        if (sec == null) { plugin.getLogger().warning("Aucun item hotbar trouvé dans la config."); return; }

        for (String id : sec.getKeys(false)) {
            try {
                ConfigurationSection is = sec.getConfigurationSection(id);
                if (is == null) continue;

                int      slot     = is.getInt("slot", 0);
                Material material = Material.matchMaterial(is.getString("material", "STONE"));
                if (material == null) { plugin.getLogger().warning("Material invalide: " + id); continue; }

                String       name     = is.getString("name", id);
                List<String> lore     = is.getStringList("lore");
                boolean      enchant  = is.getBoolean("enchanted", false);
                Action       right    = parseAction(is.getConfigurationSection("right-click"));
                Action       left     = parseAction(is.getConfigurationSection("left-click"));

                items.add(new HubItem(id, slot, material, name, lore, enchant, right, left));
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Erreur item '" + id + "'", e);
            }
        }
        plugin.getLogger().info("Hotbar: " + items.size() + " item(s) chargé(s).");
    }

    private Action parseAction(ConfigurationSection sec) {
        if (sec == null) return new Action(ActionType.NONE, "", "", 1f, 1f);
        ActionType type;
        try {
            type = ActionType.valueOf(sec.getString("type", "NONE").toUpperCase());
        } catch (IllegalArgumentException e) {
            type = ActionType.NONE;
        }
        // Support "value" et "command" pour rétrocompatibilité
        String value = sec.getString("value",
                sec.getString("command",
                        sec.getString("message", "")));
        String sound       = sec.getString("sound", "");
        float  soundVolume = (float) sec.getDouble("sound-volume", 1.0);
        float  soundPitch  = (float) sec.getDouble("sound-pitch", 1.0);
        return new Action(type, value, sound, soundVolume, soundPitch);
    }

    public void giveItems(Player player) {
        if (!enabled || !giveOnJoin) return;
        for (HubItem hi : items) {
            player.getInventory().setItem(hi.getSlot(), hi.getItemStack());
        }
    }

    public HubItem findItem(org.bukkit.inventory.ItemStack stack) {
        if (stack == null) return null;
        for (HubItem hi : items) {
            if (hi.matches(stack)) return hi;
        }
        return null;
    }

    public List<HubItem> getItems()  { return Collections.unmodifiableList(items); }
    public boolean        isEnabled() { return enabled; }
}