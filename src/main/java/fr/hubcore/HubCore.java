package fr.hubcore;

import fr.hubcore.commands.*;
import fr.hubcore.config.ConfigManager;
import fr.hubcore.hooks.PlaceholderHook;
import fr.hubcore.listeners.*;
import fr.hubcore.managers.*;
import fr.hubcore.menu.MenuListener;
import fr.hubcore.menu.MenuManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;

public final class HubCore extends JavaPlugin {

    private static HubCore instance;

    // Managers
    private ConfigManager          configManager;
    private PlayerStateManager     playerStateManager;
    private DoubleJumpManager      doubleJumpManager;
    private HotbarManager          hotbarManager;
    private ScoreboardManager      scoreboardManager;
    private TablistManager         tablistManager;
    private BossBarManager         bossBarManager;
    private VanishManager          vanishManager;
    private VisibilityManager      visibilityManager;
    private WorldProtectionManager worldProtectionManager;
    private AutoMessageManager     autoMessageManager;
    private MenuManager            menuManager;

    @Override
    public void onEnable() {
        instance = this;
        long start = System.currentTimeMillis();

        // ─── Config ───────────────────────────────────────
        this.configManager = new ConfigManager(this);
        configManager.loadAll();

        // ─── Managers ────────────────────────────────────
        this.playerStateManager     = new PlayerStateManager(this);
        this.doubleJumpManager      = new DoubleJumpManager(this);
        this.hotbarManager          = new HotbarManager(this);
        this.scoreboardManager      = new ScoreboardManager(this);
        this.tablistManager         = new TablistManager(this);
        this.bossBarManager         = new BossBarManager(this);
        this.vanishManager          = new VanishManager(this);
        this.visibilityManager      = new VisibilityManager(this);
        this.worldProtectionManager = new WorldProtectionManager(this);
        this.autoMessageManager     = new AutoMessageManager(this);
        this.menuManager            = new MenuManager(this);

        // Chargement des menus
        menuManager.loadAll();

        // Tâches répétitives
        scoreboardManager.start();
        tablistManager.start();
        bossBarManager.start();
        autoMessageManager.start();

        // ─── Listeners ───────────────────────────────────
        registerListeners();

        // ─── Commandes ───────────────────────────────────
        registerCommands();

        // ─── PlaceholderAPI ──────────────────────────────
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new PlaceholderHook(this).register();
            getLogger().info("PlaceholderAPI hook activé.");
        }

        long elapsed = System.currentTimeMillis() - start;
        getLogger().info("HubCore activé en " + elapsed + "ms !");
    }

    @Override
    public void onDisable() {
        if (scoreboardManager   != null) scoreboardManager.stop();
        if (tablistManager      != null) tablistManager.stop();
        if (bossBarManager      != null) bossBarManager.stop();
        if (autoMessageManager  != null) autoMessageManager.stop();
        if (doubleJumpManager   != null) doubleJumpManager.clearAll();
        if (menuManager         != null) menuManager.stopAll();

        getLogger().info("HubCore désactivé.");
    }

    // ─── Reload complet ──────────────────────────────────

    public void reload() {
        try {
            scoreboardManager.stop();
            tablistManager.stop();
            bossBarManager.stop();
            autoMessageManager.stop();
            menuManager.stopAll();

            configManager.loadAll();

            playerStateManager.reload();
            doubleJumpManager.reload();
            hotbarManager.reload();
            worldProtectionManager.reload();

            scoreboardManager.reload();
            tablistManager.reload();
            bossBarManager.reload();
            menuManager.reload();

            scoreboardManager.start();
            tablistManager.start();
            bossBarManager.start();
            autoMessageManager.start();

        } catch (Exception e) {
            getLogger().log(Level.SEVERE, "Erreur lors du rechargement de HubCore !", e);
            throw e;
        }
    }

    private void registerListeners() {
        var pm = getServer().getPluginManager();
        pm.registerEvents(new PlayerConnectionListener(this), this);
        pm.registerEvents(new DoubleJumpListener(this), this);
        pm.registerEvents(new HotbarListener(this), this);
        pm.registerEvents(new WorldProtectionListener(this), this);
        pm.registerEvents(new VoidListener(this), this);
        pm.registerEvents(new VanishListener(this), this);
        pm.registerEvents(new MenuListener(this), this);
    }

    private void registerCommands() {
        getCommand("hub").setExecutor(new HubCommand(this));
        getCommand("hubcore").setExecutor(new HubCoreCommand(this));
        getCommand("fly").setExecutor(new FlyCommand(this));
        getCommand("vanish").setExecutor(new VanishCommand(this));
        getCommand("visibility").setExecutor(new VisibilityCommand(this));
    }

    // ─── Getters ─────────────────────────────────────────
    public static HubCore getInstance()                          { return instance; }
    public ConfigManager          getConfigManager()             { return configManager; }
    public PlayerStateManager     getPlayerStateManager()        { return playerStateManager; }
    public DoubleJumpManager      getDoubleJumpManager()         { return doubleJumpManager; }
    public HotbarManager          getHotbarManager()             { return hotbarManager; }
    public ScoreboardManager      getScoreboardManager()         { return scoreboardManager; }
    public TablistManager         getTablistManager()            { return tablistManager; }
    public BossBarManager         getBossBarManager()            { return bossBarManager; }
    public VanishManager          getVanishManager()             { return vanishManager; }
    public VisibilityManager      getVisibilityManager()         { return visibilityManager; }
    public WorldProtectionManager getWorldProtectionManager()    { return worldProtectionManager; }
    public AutoMessageManager     getAutoMessageManager()        { return autoMessageManager; }
    public MenuManager            getMenuManager()               { return menuManager; }
}