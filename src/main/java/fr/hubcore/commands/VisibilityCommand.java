package fr.hubcore.commands;

import fr.hubcore.HubCore;
import fr.hubcore.utils.ColorUtils;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class VisibilityCommand implements CommandExecutor {

    private final HubCore plugin;

    public VisibilityCommand(HubCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage(ColorUtils.parse(
                    plugin.getConfigManager().getMessage("player-only")));
            return true;
        }

        if (!player.hasPermission("hubcore.visibility")) {
            player.sendMessage(ColorUtils.parse(
                    plugin.getConfigManager().getMessage("no-permission")));
            return true;
        }

        boolean nowVisible = plugin.getVisibilityManager().toggle(player);
        String key = nowVisible ? "visibility-shown" : "visibility-hidden";
        player.sendMessage(ColorUtils.parse(
                plugin.getConfigManager().getMessage(key)));
        return true;
    }
}
