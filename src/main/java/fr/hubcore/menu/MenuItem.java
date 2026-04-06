package fr.hubcore.menu;

import org.bukkit.Material;

import java.util.List;

/**
 * Représente un item dans un menu personnalisé.
 */
public class MenuItem {

    private final String       id;
    private final int          slot;
    private final int          amount;
    private final Material     material;
    private final String       displayName;
    private final List<String> lore;
    private final boolean      glow;
    private final String       username;     // Pour les têtes de joueur
    private final String       base64;       // Pour les têtes en base64
    private final List<MenuAction> rightClickActions;
    private final List<MenuAction> leftClickActions;
    private final String       permission;   // null = pas de permission requise
    private final int          customModelData;

    public MenuItem(String id, int slot, int amount, Material material,
                    String displayName, List<String> lore, boolean glow,
                    String username, String base64,
                    List<MenuAction> rightClickActions,
                    List<MenuAction> leftClickActions,
                    String permission, int customModelData) {
        this.id               = id;
        this.slot             = slot;
        this.amount           = amount;
        this.material         = material;
        this.displayName      = displayName;
        this.lore             = lore;
        this.glow             = glow;
        this.username         = username;
        this.base64           = base64;
        this.rightClickActions = rightClickActions;
        this.leftClickActions  = leftClickActions;
        this.permission       = permission;
        this.customModelData  = customModelData;
    }

    public String       getId()                { return id; }
    public int          getSlot()              { return slot; }
    public int          getAmount()            { return amount; }
    public Material     getMaterial()          { return material; }
    public String       getDisplayName()       { return displayName; }
    public List<String> getLore()              { return lore; }
    public boolean      isGlow()               { return glow; }
    public String       getUsername()          { return username; }
    public String       getBase64()            { return base64; }
    public List<MenuAction> getRightClickActions() { return rightClickActions; }
    public List<MenuAction> getLeftClickActions()  { return leftClickActions; }
    public String       getPermission()        { return permission; }
    public int          getCustomModelData()   { return customModelData; }
}