package fr.hubcore.menu;

/**
 * Représente une action déclenchée par un item de menu.
 * Format inspiré de DeluxeHub :
 *   [COMMAND] cmd       → exécuter une commande en tant que joueur
 *   [CONSOLE] cmd       → exécuter une commande en tant que console
 *   [MESSAGE] text      → envoyer un message
 *   [BROADCAST] text    → diffuser un message
 *   [TITLE] t;sub;fi;s;fo → afficher un titre
 *   [ACTIONBAR] text    → message dans la barre d'action
 *   [SOUND] SOUND_NAME  → jouer un son
 *   [MENU] menuId       → ouvrir un autre menu
 *   [CLOSE]             → fermer l'inventaire
 *   [BUNGEE] server     → envoyer sur un serveur BungeeCord
 */
public record MenuAction(Type type, String value) {

    public enum Type {
        COMMAND,
        CONSOLE,
        MESSAGE,
        BROADCAST,
        TITLE,
        ACTIONBAR,
        SOUND,
        MENU,
        CLOSE,
        BUNGEE,
        NONE
    }

    /**
     * Parse une ligne d'action au format "[TYPE] valeur".
     */
    public static MenuAction parse(String raw) {
        if (raw == null || raw.isBlank()) return new MenuAction(Type.NONE, "");

        String trimmed = raw.trim();
        for (Type t : Type.values()) {
            String prefix = "[" + t.name() + "]";
            if (trimmed.toUpperCase().startsWith(prefix)) {
                String value = trimmed.length() > prefix.length()
                        ? trimmed.substring(prefix.length()).trim()
                        : "";
                return new MenuAction(t, value);
            }
        }
        return new MenuAction(Type.NONE, raw);
    }
}