package fr.hubcore.models;

import fr.hubcore.utils.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public final class HubItem {

    public enum ActionType { COMMAND, CONSOLE_COMMAND, MESSAGE, TITLE, OPEN_MENU, NONE }

    public record Action(ActionType type, String value, String sound, float soundVolume, float soundPitch) {}

    private final String       id;
    private final int          slot;
    private final Material     material;
    private final String       name;
    private final List<String> lore;
    private final boolean      enchanted;
    private final Action       rightClick;
    private final Action       leftClick;
    private final ItemStack    itemStack;
    private final int          uid;

    public HubItem(String id, int slot, Material material, String name,
                   List<String> lore, boolean enchanted,
                   Action rightClick, Action leftClick) {
        this.id         = id;
        this.slot       = slot;
        this.material   = material;
        this.name       = name;
        this.lore       = lore;
        this.enchanted  = enchanted;
        this.rightClick = rightClick;
        this.leftClick  = leftClick;
        this.uid        = Math.abs(id.hashCode()) % 999000 + 1000;

        ItemBuilder builder = new ItemBuilder(material)
                .name(name)
                .lore(lore)
                .hideAll()
                .unbreakable();
        if (enchanted) builder.glow();

        ItemStack built = builder.build();
        var meta = built.getItemMeta();
        meta.setCustomModelData(uid);
        built.setItemMeta(meta);
        this.itemStack = built;
    }

    public String    getId()         { return id; }
    public int       getSlot()       { return slot; }
    public Material  getMaterial()   { return material; }
    public Action    getRightClick() { return rightClick; }
    public Action    getLeftClick()  { return leftClick; }
    public ItemStack getItemStack()  { return itemStack.clone(); }

    public boolean matches(ItemStack stack) {
        if (stack == null || stack.getType() != material) return false;
        if (!stack.hasItemMeta()) return false;
        var m = stack.getItemMeta();
        return m.hasCustomModelData() && m.getCustomModelData() == uid;
    }
}