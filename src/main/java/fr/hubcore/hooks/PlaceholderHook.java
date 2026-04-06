package fr.hubcore.hooks;

import fr.hubcore.HubCore;
import fr.hubcore.models.HubPlayer;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Expose des placeholders HubCore pour PlaceholderAPI.
 *
 * Placeholders disponibles :
 *  %hubcore_doublejump%       → "true" / "false"
 *  %hubcore_cooldown%         → secondes restantes (0 si disponible)
 *  %hubcore_vanished%         → "true" / "false"
 *  %hubcore_fly%              → "true" / "false"
 *  %hubcore_players_visible%  → "true" / "false"
 *  %hubcore_online%           → nb de joueurs en ligne
 */
public class PlaceholderHook extends PlaceholderExpansion {

    private final HubCore plugin;

    public PlaceholderHook(HubCore plugin) {
        this.plugin = plugin;
    }

    @Override public @NotNull String getIdentifier() { return "hubcore"; }
    @Override public @NotNull String getAuthor()     { return "HubCore"; }
    @Override public @NotNull String getVersion()    { return plugin.getDescription().getVersion(); }
    @Override public boolean persist()               { return true; }
    @Override public boolean canRegister()           { return true; }

    @Override
    public @Nullable String onPlaceholderRequest(Player player, @NotNull String params) {
        if (player == null) return "";

        HubPlayer hp = plugin.getPlayerStateManager().get(player);
        if (hp == null) return "";

        return switch (params.toLowerCase()) {
            case "doublejump"      -> String.valueOf(!hp.isDoubleJumpUsed());
            case "cooldown"        -> String.valueOf(hp.getRemainingCooldownSeconds());
            case "vanished"        -> String.valueOf(hp.isVanished());
            case "fly"             -> String.valueOf(hp.isFly());
            case "players_visible" -> String.valueOf(hp.isPlayersVisible());
            case "online"          -> String.valueOf(plugin.getServer().getOnlinePlayers().size());
            default                -> null;
        };
    }
}
