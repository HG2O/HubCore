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

public class FlyCommand implements CommandExecutor, TabCompleter {

    private final HubCore plugin;

    public FlyCommand(HubCore plugin) {
        this.plugin = plugin;
        PluginCommand cmd = plugin.getCommand("fly");
        if (cmd != null) cmd.setTabCompleter(this);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {

        if (!sender.hasPermission("hubcore.fly")) {
            sender.sendMessage(ColorUtils.parse(
                    plugin.getConfigManager().getMessage("no-permission")));
            return true;
        }

        // /fly [joueur]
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

        HubPlayer hp = plugin.getPlayerStateManager().get(target);
        if (hp == null) return true;

        boolean newFly = !hp.isFly();
        hp.setFly(newFly);
        target.setAllowFlight(newFly);
        target.setFlying(newFly);

        if (isSelf) {
            String key = newFly ? "fly-enabled" : "fly-disabled";
            sender.sendMessage(ColorUtils.parse(
                    plugin.getConfigManager().getMessage(key)));
        } else {
            String key = newFly ? "fly-enabled-other" : "fly-disabled-other";
            sender.sendMessage(ColorUtils.parse(
                    plugin.getConfigManager().getMessage(key, "player", target.getName())));
            String targetKey = newFly ? "fly-enabled" : "fly-disabled";
            target.sendMessage(ColorUtils.parse(
                    plugin.getConfigManager().getMessage(targetKey)));
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender,
                                                @NotNull Command command,
                                                @NotNull String alias,
                                                @NotNull String[] args) {
        if (!sender.hasPermission("hubcore.fly")) return List.of();
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[0].toLowerCase()))
                    .toList();
        }
        return List.of();
    }
}
