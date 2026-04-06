package fr.hubcore.commands;

import fr.hubcore.HubCore;
import fr.hubcore.models.HubPlayer;
import fr.hubcore.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class VanishCommand implements CommandExecutor, TabCompleter {

    private final HubCore plugin;

    public VanishCommand(HubCore plugin) {
        this.plugin = plugin;
        PluginCommand cmd = plugin.getCommand("vanish");
        if (cmd != null) cmd.setTabCompleter(this);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {

        if (!sender.hasPermission("hubcore.vanish")) {
            sender.sendMessage(ColorUtils.parse(
                    plugin.getConfigManager().getMessage("no-permission")));
            return true;
        }

        Player target;
        boolean isSelf;

        if (args.length >= 1) {
            target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage(ColorUtils.parse(
                        plugin.getConfigManager().getMessage("player-not-found",
                                "player", args[0])));
                return true;
            }
            isSelf = target.equals(sender);
        } else {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ColorUtils.parse(
                        plugin.getConfigManager().getMessage("player-only")));
                return true;
            }
            target = player;
            isSelf = true;
        }

        boolean nowVanished = plugin.getVanishManager().toggle(target);
        HubPlayer hp = plugin.getPlayerStateManager().get(target);

        if (isSelf) {
            String key = nowVanished ? "vanish-enabled" : "vanish-disabled";
            sender.sendMessage(ColorUtils.parse(
                    plugin.getConfigManager().getMessage(key)));
        } else {
            String key = nowVanished ? "vanish-enabled-other" : "vanish-disabled-other";
            sender.sendMessage(ColorUtils.parse(
                    plugin.getConfigManager().getMessage(key, "player", target.getName())));
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender,
                                                @NotNull Command command,
                                                @NotNull String alias,
                                                @NotNull String[] args) {
        if (!sender.hasPermission("hubcore.vanish")) return List.of();
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[0].toLowerCase()))
                    .toList();
        }
        return List.of();
    }
}
