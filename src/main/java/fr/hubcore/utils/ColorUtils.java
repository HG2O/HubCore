package fr.hubcore.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

/**
 * Convertit les codes couleur &x en balises MiniMessage natives.
 * On ne mélange JAMAIS §codes et MiniMessage dans la même string.
 */
public final class ColorUtils {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private ColorUtils() {}

    /** Convertit une string avec &codes et/ou tags MiniMessage en Component. */
    public static Component parse(String text) {
        if (text == null || text.isEmpty()) return Component.empty();
        return MM.deserialize(toMiniMessage(text));
    }

    /** Retourne le texte brut sans aucune couleur (pour comparaisons). */
    public static String plain(String text) {
        if (text == null) return "";
        return PlainTextComponentSerializer.plainText().serialize(parse(text));
    }

    /** Convertit en §codes pour les APIs legacy (scoreboards anciens, etc.). */
    public static String colorize(String text) {
        if (text == null) return "";
        return toMiniMessage(text)
                .replace("<black>", "§0").replace("<dark_blue>", "§1")
                .replace("<dark_green>", "§2").replace("<dark_aqua>", "§3")
                .replace("<dark_red>", "§4").replace("<dark_purple>", "§5")
                .replace("<gold>", "§6").replace("<gray>", "§7")
                .replace("<dark_gray>", "§8").replace("<blue>", "§9")
                .replace("<green>", "§a").replace("<aqua>", "§b")
                .replace("<red>", "§c").replace("<light_purple>", "§d")
                .replace("<yellow>", "§e").replace("<white>", "§f")
                .replace("<bold>", "§l").replace("<strikethrough>", "§m")
                .replace("<underlined>", "§n").replace("<italic>", "§o")
                .replace("<reset>", "§r").replace("<obfuscated>", "§k");
    }

    /** Convertit les &codes en balises MiniMessage. Laisse les vraies balises intactes. */
    public static String toMiniMessage(String text) {
        if (text == null) return "";
        // Case-insensitive pour &A = &a, etc.
        return text
                .replace("&0", "<black>").replace("&1", "<dark_blue>")
                .replace("&2", "<dark_green>").replace("&3", "<dark_aqua>")
                .replace("&4", "<dark_red>").replace("&5", "<dark_purple>")
                .replace("&6", "<gold>").replace("&7", "<gray>")
                .replace("&8", "<dark_gray>").replace("&9", "<blue>")
                .replace("&a", "<green>").replace("&A", "<green>")
                .replace("&b", "<aqua>").replace("&B", "<aqua>")
                .replace("&c", "<red>").replace("&C", "<red>")
                .replace("&d", "<light_purple>").replace("&D", "<light_purple>")
                .replace("&e", "<yellow>").replace("&E", "<yellow>")
                .replace("&f", "<white>").replace("&F", "<white>")
                .replace("&l", "<bold>").replace("&L", "<bold>")
                .replace("&m", "<strikethrough>").replace("&M", "<strikethrough>")
                .replace("&n", "<underlined>").replace("&N", "<underlined>")
                .replace("&o", "<italic>").replace("&O", "<italic>")
                .replace("&r", "<reset>").replace("&R", "<reset>")
                .replace("&k", "<obfuscated>").replace("&K", "<obfuscated>");
    }
}