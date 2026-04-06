package fr.hubcore.menu;

import fr.hubcore.HubCore;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.*;
import java.util.logging.Level;

/**
 * Gère le chargement et l'accès aux menus personnalisés.
 * Les menus sont définis dans des fichiers YAML dans le dossier plugins/HubCore/menus/.
 */
public class MenuManager {

    private final HubCore plugin;
    private final Map<String, CustomMenu> menus = new HashMap<>();
    private File menusFolder;

    public MenuManager(HubCore plugin) {
        this.plugin = plugin;
    }

    public void loadAll() {
        menus.clear();

        // Créer le dossier menus/ si inexistant
        menusFolder = new File(plugin.getDataFolder(), "menus");
        if (!menusFolder.exists()) {
            menusFolder.mkdirs();
            // Copier le menu exemple par défaut
            plugin.saveResource("menus/example.yml", false);
        }

        File[] files = menusFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return;

        for (File file : files) {
            String id = file.getName().replace(".yml", "").toLowerCase();
            try {
                YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
                CustomMenu menu = new CustomMenu(plugin, id, cfg, file);
                menus.put(id, menu);
                plugin.getLogger().info("Menu chargé : " + id + " (" + menu.getSize() + " slots)");
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Erreur lors du chargement du menu : " + id, e);
            }
        }

        plugin.getLogger().info("MenuManager : " + menus.size() + " menu(s) chargé(s).");
    }

    public void reload() {
        // Arrêter les tâches de refresh actives
        menus.values().forEach(CustomMenu::stopRefresh);
        loadAll();
    }

    public void stopAll() {
        menus.values().forEach(CustomMenu::stopRefresh);
    }

    public Optional<CustomMenu> getMenu(String id) {
        return Optional.ofNullable(menus.get(id.toLowerCase()));
    }

    public Map<String, CustomMenu> getMenus() {
        return Collections.unmodifiableMap(menus);
    }

    public File getMenusFolder() {
        return menusFolder;
    }
}