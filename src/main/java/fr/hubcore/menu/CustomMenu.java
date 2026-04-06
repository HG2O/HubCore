package fr.hubcore.menu;

import fr.hubcore.HubCore;
import fr.hubcore.utils.ColorUtils;
import fr.hubcore.utils.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.util.*;

/**
 * Menu GUI personnalisable chargé depuis un fichier YAML.
 * Inspiré du système de DeluxeHub.
 */
public class CustomMenu {

    private final HubCore plugin;
    private final String id;
    private final YamlConfiguration config;
    private final File file;

    private String title;
    private int size;
    private boolean refreshEnabled;
    private int refreshRate;

    // Map slot → MenuItem
    private final Map<Integer, MenuItem> items = new LinkedHashMap<>();
    // Filler (slot -1 = remplir tous les slots vides)
    private MenuItem filler;

    // Tâches de refresh actives par joueur
    private final Map<UUID, BukkitTask> refreshTasks = new HashMap<>();

    public CustomMenu(HubCore plugin, String id, YamlConfiguration config, File file) {
        this.plugin = plugin;
        this.id     = id;
        this.config = config;
        this.file   = file;
        load();
    }

    // ─── Chargement ──────────────────────────────────────────

    private void load() {
        title = config.getString("title", id);
        size  = Math.max(9, Math.min(54, (config.getInt("slots", 27) / 9) * 9));

        refreshEnabled = config.getBoolean("refresh.enabled", false);
        refreshRate    = config.getInt("refresh.rate", 40);

        items.clear();
        filler = null;

        ConfigurationSection itemsSec = config.getConfigurationSection("items");
        if (itemsSec == null) return;

        for (String key : itemsSec.getKeys(false)) {
            ConfigurationSection sec = itemsSec.getConfigurationSection(key);
            if (sec == null) continue;

            MenuItem item = parseItem(key, sec);
            if (item == null) continue;

            if (item.getSlot() == -1) {
                filler = item;
            } else {
                // Support "slots: [0, 1, 2]" ou slot unique
                List<?> slotsList = sec.getList("slots");
                if (slotsList != null) {
                    for (Object s : slotsList) {
                        if (s instanceof Integer slot) items.put(slot, item);
                    }
                } else {
                    items.put(item.getSlot(), item);
                }
            }
        }
    }

    private MenuItem parseItem(String key, ConfigurationSection sec) {
        String matStr = sec.getString("material", "STONE");
        Material material;
        try {
            material = Material.valueOf(matStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("[Menu:" + id + "] Material invalide '" + matStr + "' pour l'item '" + key + "'");
            material = Material.STONE;
        }

        int slot   = sec.getInt("slot", -1);
        int amount = Math.max(1, Math.min(64, sec.getInt("amount", 1)));
        String name = sec.getString("display_name", sec.getString("name", key));
        List<String> lore = sec.getStringList("lore");
        boolean glow = sec.getBoolean("glow", false);

        String username = sec.getString("username", null);
        String base64   = sec.getString("base64", null);

        List<String> actionStrs = sec.getStringList("actions");
        List<MenuAction> actions = new ArrayList<>();
        for (String s : actionStrs) actions.add(MenuAction.parse(s));

        List<MenuAction> rightActions = parseActionList(sec, "right-click-actions");
        List<MenuAction> leftActions  = parseActionList(sec, "left-click-actions");
        if (rightActions.isEmpty()) rightActions = actions;
        if (leftActions.isEmpty())  leftActions  = actions;

        String permission = sec.getString("permission", null);
        int cmd = sec.getInt("custom-model-data", -1);

        return new MenuItem(key, slot, amount, material, name, lore, glow,
                username, base64, rightActions, leftActions, permission, cmd);
    }

    private List<MenuAction> parseActionList(ConfigurationSection sec, String path) {
        List<String> raw = sec.getStringList(path);
        List<MenuAction> result = new ArrayList<>();
        for (String s : raw) result.add(MenuAction.parse(s));
        return result;
    }

    // ─── Ouverture ────────────────────────────────────────────

    public void open(Player player) {
        Inventory inv = buildInventory(player);
        player.openInventory(inv);

        if (refreshEnabled && refreshRate > 0) {
            stopRefreshFor(player);
            BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
                if (player.isOnline() && player.getOpenInventory().getTopInventory().equals(inv)) {
                    Inventory refreshed = buildInventory(player);
                    for (int i = 0; i < refreshed.getSize(); i++) {
                        player.getOpenInventory().getTopInventory().setItem(i, refreshed.getItem(i));
                    }
                } else {
                    stopRefreshFor(player);
                }
            }, refreshRate, refreshRate);
            refreshTasks.put(player.getUniqueId(), task);
        }
    }

    private Inventory buildInventory(Player player) {
        Inventory inv = Bukkit.createInventory(null, size,
                ColorUtils.parse(applyPlaceholders(player, title)));

        // Filler
        if (filler != null) {
            ItemStack fillerItem = buildItemStack(filler, player);
            for (int i = 0; i < size; i++) {
                if (!items.containsKey(i)) {
                    inv.setItem(i, fillerItem);
                }
            }
        }

        // Items
        for (Map.Entry<Integer, MenuItem> entry : items.entrySet()) {
            int slot = entry.getKey();
            if (slot < 0 || slot >= size) continue;
            MenuItem mi = entry.getValue();

            if (mi.getPermission() != null && !player.hasPermission(mi.getPermission())) continue;

            inv.setItem(slot, buildItemStack(mi, player));
        }

        return inv;
    }

    private ItemStack buildItemStack(MenuItem mi, Player player) {
        // Utilise uniquement new ItemBuilder(material) — compatible avec toutes les versions
        ItemBuilder builder = new ItemBuilder(mi.getMaterial())
                .name(applyPlaceholders(player, mi.getDisplayName()))
                .hideAll()
                .unbreakable();

        List<String> lore = mi.getLore().stream()
                .map(l -> applyPlaceholders(player, l))
                .toList();
        if (!lore.isEmpty()) builder.lore(lore);

        if (mi.isGlow()) builder.glow();
        if (mi.getCustomModelData() > 0) builder.customModelData(mi.getCustomModelData());

        ItemStack item = builder.build();

        // Appliquer le amount après le build (évite le constructeur ItemBuilder(material, amount))
        item.setAmount(Math.max(1, Math.min(64, mi.getAmount())));

        // Head textures
        if (mi.getMaterial() == Material.PLAYER_HEAD) {
            item = applyHead(item, mi, player);
        }

        return item;
    }

    private ItemStack applyHead(ItemStack item, MenuItem mi, Player player) {
        if (mi.getUsername() != null) {
            org.bukkit.inventory.meta.SkullMeta meta =
                    (org.bukkit.inventory.meta.SkullMeta) item.getItemMeta();
            String name = applyPlaceholders(player, mi.getUsername());
            try {
                org.bukkit.profile.PlayerProfile profile =
                        Bukkit.createPlayerProfile(null, name);
                meta.setOwnerProfile(profile);
                item.setItemMeta(meta);
            } catch (Exception ignored) {}
        }

        if (mi.getBase64() != null) {
            try {
                org.bukkit.inventory.meta.SkullMeta meta =
                        (org.bukkit.inventory.meta.SkullMeta) item.getItemMeta();
                java.util.UUID uuid = java.util.UUID.nameUUIDFromBytes(
                        mi.getBase64().getBytes());
                org.bukkit.profile.PlayerProfile profile =
                        Bukkit.createPlayerProfile(uuid);
                org.bukkit.profile.PlayerTextures textures = profile.getTextures();
                byte[] decoded = java.util.Base64.getDecoder().decode(mi.getBase64());
                String json = new String(decoded);
                int urlStart = json.indexOf("\"url\":\"") + 7;
                int urlEnd   = json.indexOf("\"", urlStart);
                if (urlStart > 6 && urlEnd > urlStart) {
                    String textureUrl = json.substring(urlStart, urlEnd);
                    textures.setSkin(java.net.URI.create(textureUrl).toURL());
                    profile.setTextures(textures);
                    meta.setOwnerProfile(profile);
                    item.setItemMeta(meta);
                }
            } catch (Exception ignored) {}
        }
        return item;
    }

    // ─── Placeholders ─────────────────────────────────────────

    private String applyPlaceholders(Player player, String text) {
        text = text
                .replace("%player%",      player.getName())
                .replace("%player_name%", player.getName())
                .replace("%online%",      String.valueOf(Bukkit.getOnlinePlayers().size()))
                .replace("%online_max%",  String.valueOf(Bukkit.getMaxPlayers()))
                .replace("%location%",    String.format("%.1f, %.1f, %.1f",
                        player.getLocation().getX(),
                        player.getLocation().getY(),
                        player.getLocation().getZ()));

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            try {
                Class<?> papi = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
                java.lang.reflect.Method m = papi.getMethod("setPlaceholders",
                        org.bukkit.OfflinePlayer.class, String.class);
                text = (String) m.invoke(null, player, text);
            } catch (Exception ignored) {}
        }
        return text;
    }

    // ─── Lookup item par slot ─────────────────────────────────

    public Optional<MenuItem> getItemAt(int slot) {
        return Optional.ofNullable(items.get(slot));
    }

    // ─── Refresh / cleanup ────────────────────────────────────

    public void stopRefreshFor(Player player) {
        BukkitTask task = refreshTasks.remove(player.getUniqueId());
        if (task != null) task.cancel();
    }

    public void stopRefresh() {
        refreshTasks.values().forEach(BukkitTask::cancel);
        refreshTasks.clear();
    }

    // ─── Getters ──────────────────────────────────────────────

    public String getId()    { return id; }
    public String getTitle() { return title; }
    public int    getSize()  { return size; }
    public File   getFile()  { return file; }
}