package fr.hubcore.commands;

import fr.hubcore.HubCore;
import fr.hubcore.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class HubCoreCommand implements CommandExecutor, TabCompleter {

    private final HubCore plugin;

    public HubCoreCommand(HubCore plugin) {
        this.plugin = plugin;
        PluginCommand cmd = plugin.getCommand("hubcore");
        if (cmd != null) cmd.setTabCompleter(this);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {

        if (!sender.hasPermission("hubcore.admin")) {
            sender.sendMessage(ColorUtils.parse(
                    plugin.getConfigManager().getMessage("no-permission")));
            return true;
        }

        if (args.length == 0) { sendHelp(sender); return true; }

        switch (args[0].toLowerCase()) {

            case "reload" -> {
                try {
                    plugin.reload();
                    sender.sendMessage(ColorUtils.parse(
                            plugin.getConfigManager().getMessage("reload-success")));
                } catch (Exception e) {
                    sender.sendMessage(ColorUtils.parse(
                            plugin.getConfigManager().getMessage("reload-error")));
                }
            }

            case "setspawn" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ColorUtils.parse(
                            plugin.getConfigManager().getMessage("player-only")));
                    return true;
                }
                var loc = player.getLocation();
                var cfg = plugin.getConfig();
                cfg.set("spawn.world", loc.getWorld().getName());
                cfg.set("spawn.x",     loc.getX());
                cfg.set("spawn.y",     loc.getY());
                cfg.set("spawn.z",     loc.getZ());
                cfg.set("spawn.yaw",   (double) loc.getYaw());
                cfg.set("spawn.pitch", (double) loc.getPitch());
                plugin.saveConfig();
                sender.sendMessage(ColorUtils.parse(
                        plugin.getConfigManager().getMessage("spawn-set")));
            }

            case "info" -> sendInfo(sender);

            case "giveitems" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ColorUtils.parse(
                            plugin.getConfigManager().getMessage("player-only")));
                    return true;
                }
                plugin.getHotbarManager().giveItems(player);
                sender.sendMessage(ColorUtils.parse("&aItems donnés !"));
            }

            // ─── Commandes menus ───────────────────────────
            case "menu" -> {
                if (args.length < 2) {
                    sender.sendMessage(ColorUtils.parse("&cUsage: /hubcore menu <open|list|reload> [menuId] [joueur]"));
                    return true;
                }
                handleMenuCommand(sender, args);
            }

            default -> sendHelp(sender);
        }
        return true;
    }

    private void handleMenuCommand(CommandSender sender, String[] args) {
        switch (args[1].toLowerCase()) {

            case "list" -> {
                var menus = plugin.getMenuManager().getMenus();
                if (menus.isEmpty()) {
                    sender.sendMessage(ColorUtils.parse("&7Aucun menu chargé. Créez des fichiers dans &eplugins/HubCore/menus/"));
                    return;
                }
                sender.sendMessage(ColorUtils.parse("&6Menus chargés (&e" + menus.size() + "&6) :"));
                menus.forEach((id, menu) ->
                        sender.sendMessage(ColorUtils.parse("  &e" + id + " &7→ &f" + menu.getTitle() +
                                " &7(" + menu.getSize() + " slots)")));
            }

            case "open" -> {
                if (args.length < 3) {
                    sender.sendMessage(ColorUtils.parse("&cUsage: /hubcore menu open <menuId> [joueur]"));
                    return;
                }
                String menuId = args[2];
                Player target;
                if (args.length >= 4) {
                    target = Bukkit.getPlayer(args[3]);
                    if (target == null) {
                        sender.sendMessage(ColorUtils.parse(
                                plugin.getConfigManager().getMessage("player-not-found",
                                        "player", args[3])));
                        return;
                    }
                } else if (sender instanceof Player p) {
                    target = p;
                } else {
                    sender.sendMessage(ColorUtils.parse("&cSpécifiez un joueur cible."));
                    return;
                }

                final Player finalTarget = target;
                plugin.getMenuManager().getMenu(menuId).ifPresentOrElse(
                        menu -> {
                            Bukkit.getScheduler().runTask(plugin, () -> menu.open(finalTarget));
                            sender.sendMessage(ColorUtils.parse(
                                    "&aMenu &e" + menuId + " &aouvert pour &e" + finalTarget.getName()));
                        },
                        () -> sender.sendMessage(ColorUtils.parse("&cMenu introuvable : &e" + menuId))
                );
            }

            case "reload" -> {
                plugin.getMenuManager().reload();
                sender.sendMessage(ColorUtils.parse("&aMenus rechargés ! (&e" +
                        plugin.getMenuManager().getMenus().size() + " &amenus)"));
            }

            default -> sender.sendMessage(ColorUtils.parse(
                    "&cSous-commande inconnue. Utilisez: open, list, reload"));
        }
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ColorUtils.parse("&8&m──────────────────────"));
        sender.sendMessage(ColorUtils.parse("  &6&lHubCore &7- Aide admin"));
        sender.sendMessage(ColorUtils.parse("  &e/hubcore reload &7- Tout recharger"));
        sender.sendMessage(ColorUtils.parse("  &e/hubcore setspawn &7- Définir le spawn"));
        sender.sendMessage(ColorUtils.parse("  &e/hubcore info &7- Infos du plugin"));
        sender.sendMessage(ColorUtils.parse("  &e/hubcore giveitems &7- Redonner les items hotbar"));
        sender.sendMessage(ColorUtils.parse("  &e/hubcore menu list &7- Lister les menus"));
        sender.sendMessage(ColorUtils.parse("  &e/hubcore menu open <id> [joueur] &7- Ouvrir un menu"));
        sender.sendMessage(ColorUtils.parse("  &e/hubcore menu reload &7- Recharger les menus"));
        sender.sendMessage(ColorUtils.parse("&8&m──────────────────────"));
    }

    private void sendInfo(CommandSender sender) {
        boolean papiActive = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
        int menuCount = plugin.getMenuManager().getMenus().size();
        sender.sendMessage(ColorUtils.parse(plugin.getConfigManager().getMessage("info-header")));
        sender.sendMessage(ColorUtils.parse(plugin.getConfigManager().getMessage("info-line1",
                "version", plugin.getDescription().getVersion())));
        sender.sendMessage(ColorUtils.parse(plugin.getConfigManager().getMessage("info-line2")));
        sender.sendMessage(ColorUtils.parse(plugin.getConfigManager().getMessage("info-line3",
                "online", String.valueOf(Bukkit.getOnlinePlayers().size()),
                "max",    String.valueOf(Bukkit.getMaxPlayers()))));
        sender.sendMessage(ColorUtils.parse(plugin.getConfigManager().getMessage("info-line4",
                "papi_status", papiActive ? "&aActif" : "&cInactif")));
        sender.sendMessage(ColorUtils.parse("  &7Menus: &f" + menuCount));
        sender.sendMessage(ColorUtils.parse(plugin.getConfigManager().getMessage("info-footer")));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender,
                                                @NotNull Command command,
                                                @NotNull String alias,
                                                @NotNull String[] args) {
        if (!sender.hasPermission("hubcore.admin")) return List.of();

        if (args.length == 1) {
            return List.of("reload", "setspawn", "info", "giveitems", "menu")
                    .stream().filter(s -> s.startsWith(args[0].toLowerCase())).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("menu")) {
            return List.of("open", "list", "reload")
                    .stream().filter(s -> s.startsWith(args[1].toLowerCase())).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("menu") && args[1].equalsIgnoreCase("open")) {
            return plugin.getMenuManager().getMenus().keySet()
                    .stream().filter(s -> s.startsWith(args[2].toLowerCase())).toList();
        }
        return List.of();
    }
}