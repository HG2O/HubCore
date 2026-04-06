package fr.hubcore.commands;

import fr.hubcore.HubCore;
import fr.hubcore.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class HubCommand implements CommandExecutor {

    private final HubCore plugin;

    public HubCommand(HubCore plugin) {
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

        FileConfiguration cfg = plugin.getConfigManager().getMain();
        String worldName = cfg.getString("spawn.world", "world");
        org.bukkit.World world = Bukkit.getWorld(worldName);

        if (world == null) {
            player.sendMessage(ColorUtils.parse(
                    plugin.getConfigManager().getMessage("hub-no-spawn")));
            return true;
        }

        double x   = cfg.getDouble("spawn.x", 0.5);
        double y   = cfg.getDouble("spawn.y", 64.0);
        double z   = cfg.getDouble("spawn.z", 0.5);
        float  yaw = (float) cfg.getDouble("spawn.yaw", 0.0);
        float  pit = (float) cfg.getDouble("spawn.pitch", 0.0);

        player.teleport(new Location(world, x, y, z, yaw, pit));

        // Redonner les items
        plugin.getHotbarManager().giveItems(player);

        player.sendMessage(ColorUtils.parse(
                plugin.getConfigManager().getMessage("hub-teleported")));
        return true;
    }
}
