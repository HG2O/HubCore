package fr.hubcore.config;

import fr.hubcore.HubCore;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

/**
 * Gère tous les fichiers de configuration d'OriHub.
 *
 * Structure dans plugins/OriHub/ :
 *   config.yml        → paramètres généraux
 *   messages.yml      → tous les messages
 *   menus/            → un fichier .yml par menu GUI
 *     selector.yml
 *     ...
 */
public class ConfigManager {

    private final HubCore plugin;

    private FileConfiguration mainConfig;
    private FileConfiguration messagesConfig;

    // Menus : nom → configuration
    private final Map<String, FileConfiguration> menuConfigs = new HashMap<>();

    public ConfigManager(HubCore plugin) {
        this.plugin = plugin;
    }

    public void loadAll() {
        loadMain();
        loadMessages();
        loadMenus();
    }

    // ─── Config principale ────────────────────────────────
    private void loadMain() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        this.mainConfig = plugin.getConfig();
    }

    // ─── messages.yml ─────────────────────────────────────
    private void loadMessages() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) plugin.saveResource("messages.yml", false);
        this.messagesConfig = YamlConfiguration.loadConfiguration(file);

        // Fusionner avec les defaults du jar
        InputStream defStream = plugin.getResource("messages.yml");
        if (defStream != null) {
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(defStream, StandardCharsets.UTF_8));
            messagesConfig.setDefaults(defaults);
        }
    }

    // ─── menus/*.yml ──────────────────────────────────────
    public void loadMenus() {
        menuConfigs.clear();
        File menusDir = new File(plugin.getDataFolder(), "menus");

        // Copier les menus par défaut du jar si le dossier n'existe pas
        if (!menusDir.exists()) {
            menusDir.mkdirs();
            copyDefaultMenu("selector.yml");
        }

        // Charger tous les .yml du dossier menus/
        File[] files = menusDir.listFiles((d, name) -> name.endsWith(".yml"));
        if (files == null) return;

        for (File file : files) {
            String name = file.getName().replace(".yml", "");
            try {
                FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
                menuConfigs.put(name, cfg);
                plugin.getLogger().info("Menu chargé : " + name + ".yml");
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Erreur chargement menu : " + file.getName(), e);
            }
        }
    }

    private void copyDefaultMenu(String fileName) {
        File dest = new File(plugin.getDataFolder(), "menus/" + fileName);
        if (!dest.exists()) {
            try {
                plugin.saveResource("menus/" + fileName, false);
            } catch (Exception e) {
                plugin.getLogger().warning("Impossible de copier le menu par défaut : " + fileName);
            }
        }
    }

    // ─── Accesseurs ───────────────────────────────────────
    public FileConfiguration getMain()     { return mainConfig; }
    public FileConfiguration getMessages() { return messagesConfig; }

    /** Récupère la config d'un menu par son nom (sans .yml). */
    public FileConfiguration getMenu(String name) {
        return menuConfigs.get(name);
    }

    public Map<String, FileConfiguration> getAllMenus() {
        return java.util.Collections.unmodifiableMap(menuConfigs);
    }

    /**
     * Récupère un message depuis messages.yml.
     * Remplace automatiquement {prefix} et les placeholders fournis.
     * @param path    Chemin YAML (ex: "join.chat-message.lines")
     * @param vars    Paires clé/valeur : "player", "Steve", "time", "3"
     */
    public String getMessage(String path, String... vars) {
        String prefix = messagesConfig.getString("system.prefix", "&8[&6OriHub&8] &r");
        String msg    = messagesConfig.getString(path, "&cMessage manquant : " + path);
        msg = msg.replace("{prefix}", prefix);
        for (int i = 0; i + 1 < vars.length; i += 2) {
            msg = msg.replace("{" + vars[i] + "}", vars[i + 1]);
        }
        return msg;
    }

    /** Recharge uniquement messages.yml et les menus (sans redémarrer). */
    public void reloadMessages() {
        loadMessages();
    }

    public void reloadMenus() {
        loadMenus();
    }
}