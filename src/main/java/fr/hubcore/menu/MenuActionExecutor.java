package fr.hubcore.menu;

import fr.hubcore.HubCore;
import fr.hubcore.utils.ColorUtils;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.time.Duration;
import java.util.List;

/**
 * Exécute les actions de menu pour un joueur donné.
 */
public class MenuActionExecutor {

    private final HubCore plugin;
    private final boolean papiEnabled;

    public MenuActionExecutor(HubCore plugin) {
        this.plugin      = plugin;
        this.papiEnabled = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
    }

    public void execute(Player player, List<MenuAction> actions) {
        for (MenuAction action : actions) {
            execute(player, action);
        }
    }

    public void execute(Player player, MenuAction action) {
        if (action == null || action.type() == MenuAction.Type.NONE) return;

        String value = applyPlaceholders(player, action.value());

        switch (action.type()) {

            case COMMAND -> {
                String cmd = value
                        .replace("%player%",      player.getName())
                        .replace("%player_name%", player.getName());
                Bukkit.getScheduler().runTask(plugin,
                        () -> Bukkit.dispatchCommand(player, cmd));
            }

            case CONSOLE -> {
                String cmd = value
                        .replace("%player%",      player.getName())
                        .replace("%player_name%", player.getName());
                Bukkit.getScheduler().runTask(plugin,
                        () -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd));
            }

            case MESSAGE ->
                    player.sendMessage(ColorUtils.parse(value));

            case BROADCAST ->
                    Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(ColorUtils.parse(value)));

            case TITLE -> {
                // Format: "Titre;Sous-titre;FadeIn;Stay;FadeOut"
                String[] parts   = value.split(";", 5);
                String title     = parts.length > 0 ? parts[0] : "";
                String subtitle  = parts.length > 1 ? parts[1] : "";
                int fadeIn  = parseIntSafe(parts.length > 2 ? parts[2] : "10", 10);
                int stay    = parseIntSafe(parts.length > 3 ? parts[3] : "40", 40);
                int fadeOut = parseIntSafe(parts.length > 4 ? parts[4] : "10", 10);

                player.showTitle(Title.title(
                        ColorUtils.parse(title),
                        ColorUtils.parse(subtitle),
                        Title.Times.times(
                                Duration.ofMillis(fadeIn  * 50L),
                                Duration.ofMillis(stay    * 50L),
                                Duration.ofMillis(fadeOut * 50L)
                        )
                ));
            }

            case ACTIONBAR ->
                    player.sendActionBar(ColorUtils.parse(value));

            case SOUND -> {
                try {
                    String[] parts = value.split(";", 3);
                    Sound sound = Sound.valueOf(parts[0].trim().toUpperCase());
                    float vol   = parts.length > 1 ? Float.parseFloat(parts[1].trim()) : 1f;
                    float pitch = parts.length > 2 ? Float.parseFloat(parts[2].trim()) : 1f;
                    player.playSound(player.getLocation(), sound, vol, pitch);
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("[Menu] Son invalide : " + value);
                }
            }

            case MENU -> {
                plugin.getMenuManager().getMenu(value).ifPresentOrElse(
                        menu -> Bukkit.getScheduler().runTask(plugin, () -> menu.open(player)),
                        () -> player.sendMessage(ColorUtils.parse("&cMenu introuvable : &e" + value))
                );
            }

            case CLOSE ->
                    Bukkit.getScheduler().runTask(plugin,
                            () -> player.closeInventory(org.bukkit.event.inventory.InventoryCloseEvent.Reason.PLUGIN));

            case BUNGEE -> {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!Bukkit.getMessenger().isOutgoingChannelRegistered(plugin, "BungeeCord")) {
                        Bukkit.getMessenger().registerOutgoingPluginChannel(plugin, "BungeeCord");
                    }
                    try {
                        ByteArrayOutputStream bout = new ByteArrayOutputStream();
                        DataOutputStream dout = new DataOutputStream(bout);
                        dout.writeUTF("Connect");
                        dout.writeUTF(value);
                        player.sendPluginMessage(plugin, "BungeeCord", bout.toByteArray());
                    } catch (Exception e) {
                        plugin.getLogger().warning("[Menu] Erreur BungeeCord : " + e.getMessage());
                    }
                });
            }

            default -> {}
        }
    }

    // ─── Placeholders ─────────────────────────────────────────

    private String applyPlaceholders(Player player, String text) {
        text = text
                .replace("%player%",      player.getName())
                .replace("%player_name%", player.getName())
                .replace("%online%",      String.valueOf(Bukkit.getOnlinePlayers().size()))
                .replace("%online_max%",  String.valueOf(Bukkit.getMaxPlayers()));

        if (papiEnabled) {
            // Appel via réflexion pour éviter une erreur de compilation si PAPI absent du classpath
            try {
                Class<?> papi = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
                java.lang.reflect.Method m = papi.getMethod("setPlaceholders",
                        org.bukkit.OfflinePlayer.class, String.class);
                text = (String) m.invoke(null, player, text);
            } catch (Exception ignored) {}
        }
        return text;
    }

    private int parseIntSafe(String s, int def) {
        try   { return Integer.parseInt(s.trim()); }
        catch (NumberFormatException e) { return def; }
    }
}