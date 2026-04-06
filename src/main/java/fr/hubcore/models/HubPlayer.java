package fr.hubcore.models;

import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Données en cache d'un joueur connecté.
 * Évite les appels répétés à l'API Bukkit.
 */
public final class HubPlayer {

    private final UUID   uuid;
    private final String name;

    // États
    private boolean doubleJumpUsed    = false;
    private long    doubleJumpCooldown = 0L;   // timestamp ms
    private boolean flying            = false;
    private boolean vanished          = false;
    private boolean playersVisible    = true;
    private boolean scoreboardEnabled = true;

    // Scoreboards / tablist frame index
    private int scoreboardTitleFrame  = 0;
    private int tablistHeaderFrame    = 0;
    private int tablistFooterFrame    = 0;

    public HubPlayer(Player player) {
        this.uuid = player.getUniqueId();
        this.name = player.getName();
    }

    // ─── Double Jump ──────────────────────────────────
    public boolean isDoubleJumpUsed()            { return doubleJumpUsed; }
    public void    setDoubleJumpUsed(boolean v)  { this.doubleJumpUsed = v; }

    public boolean isDoubleJumpOnCooldown() {
        return System.currentTimeMillis() < doubleJumpCooldown;
    }
    public long getRemainingCooldownSeconds() {
        return Math.max(0, (doubleJumpCooldown - System.currentTimeMillis()) / 1000);
    }
    public void setDoubleJumpCooldown(int seconds) {
        this.doubleJumpCooldown = System.currentTimeMillis() + (seconds * 1000L);
    }
    public void clearDoubleJumpCooldown() {
        this.doubleJumpCooldown = 0;
        this.doubleJumpUsed = false;
    }

    // ─── Getters/Setters ─────────────────────────────
    public UUID   getUuid()                        { return uuid; }
    public String getName()                        { return name; }

    public boolean isFly()                         { return flying; }
    public void    setFly(boolean fly)             { this.flying = fly; }

    public boolean isVanished()                    { return vanished; }
    public void    setVanished(boolean v)          { this.vanished = v; }

    public boolean isPlayersVisible()              { return playersVisible; }
    public void    setPlayersVisible(boolean v)    { this.playersVisible = v; }

    public boolean isScoreboardEnabled()           { return scoreboardEnabled; }
    public void    setScoreboardEnabled(boolean v) { this.scoreboardEnabled = v; }

    public int  getScoreboardTitleFrame()          { return scoreboardTitleFrame; }
    public void nextScoreboardTitleFrame(int max)  { scoreboardTitleFrame = (scoreboardTitleFrame + 1) % max; }

    public int  getTablistHeaderFrame()            { return tablistHeaderFrame; }
    public void nextTablistHeaderFrame(int max)    { tablistHeaderFrame = (tablistHeaderFrame + 1) % max; }

    public int  getTablistFooterFrame()            { return tablistFooterFrame; }
    public void nextTablistFooterFrame(int max)    { tablistFooterFrame = (tablistFooterFrame + 1) % max; }
}
