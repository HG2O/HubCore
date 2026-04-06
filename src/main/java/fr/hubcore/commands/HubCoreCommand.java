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
        // Enregistrer le TabCompleter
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

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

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

            default -> sendHelp(sender);
        }
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ColorUtils.parse("&8&m──────────────────────"));
        sender.sendMessage(ColorUtils.parse("  &6&lHubCore &7- Aide"));
        sender.sendMessage(ColorUtils.parse("  &e/hubcore reload &7- Recharger la config"));
        sender.sendMessage(ColorUtils.parse("  &e/hubcore setspawn &7- Définir le spawn"));
        sender.sendMessage(ColorUtils.parse("  &e/hubcore info &7- Infos du plugin"));
        sender.sendMessage(ColorUtils.parse("  &e/hubcore giveitems &7- Redonner les items"));
        sender.sendMessage(ColorUtils.parse("&8&m──────────────────────"));
    }

    private void sendInfo(CommandSender sender) {
        boolean papiActive = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
        sender.sendMessage(ColorUtils.parse(
                plugin.getConfigManager().getMessage("info-header")));
        sender.sendMessage(ColorUtils.parse(
                plugin.getConfigManager().getMessage("info-line1",
                        "version", plugin.getDescription().getVersion())));
        sender.sendMessage(ColorUtils.parse(
                plugin.getConfigManager().getMessage("info-line2")));
        sender.sendMessage(ColorUtils.parse(
                plugin.getConfigManager().getMessage("info-line3",
                        "online",  String.valueOf(Bukkit.getOnlinePlayers().size()),
                        "max",     String.valueOf(Bukkit.getMaxPlayers()))));
        sender.sendMessage(ColorUtils.parse(
                plugin.getConfigManager().getMessage("info-line4",
                        "papi_status", papiActive ? "&aActif" : "&cInactif")));
        sender.sendMessage(ColorUtils.parse(
                plugin.getConfigManager().getMessage("info-footer")));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender,
                                                @NotNull Command command,
                                                @NotNull String alias,
                                                @NotNull String[] args) {
        if (!sender.hasPermission("hubcore.admin")) return List.of();
        if (args.length == 1) {
            return List.of("reload", "setspawn", "info", "giveitems")
                    .stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .toList();
        }
        return List.of();
    }
}
