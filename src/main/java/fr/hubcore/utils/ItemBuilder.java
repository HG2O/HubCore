package fr.hubcore.utils;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.stream.Collectors;

public final class ItemBuilder {

    private final ItemStack item;
    private final ItemMeta  meta;

    public ItemBuilder(Material material) {
        this.item = new ItemStack(material);
        this.meta = item.getItemMeta();
    }

    /** Nom sans italique par défaut (comportement vanilla supprimé). */
    public ItemBuilder name(String name) {
        // <!italic> désactive l'italique automatique de Minecraft
        meta.displayName(ColorUtils.parse("<!italic>" + ColorUtils.toMiniMessage(name)));
        return this;
    }

    public ItemBuilder lore(List<String> lines) {
        List<Component> lore = lines.stream()
                .map(l -> ColorUtils.parse("<!italic>" + ColorUtils.toMiniMessage(l)))
                .collect(Collectors.toList());
        meta.lore(lore);
        return this;
    }

    public ItemBuilder glow() {
        meta.addEnchant(Enchantment.UNBREAKING, 1, true);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        return this;
    }

    public ItemBuilder hideAll() {
        meta.addItemFlags(ItemFlag.values());
        return this;
    }

    public ItemBuilder unbreakable() {
        meta.setUnbreakable(true);
        return this;
    }

    public ItemStack build() {
        item.setItemMeta(meta);
        return item;
    }

    public void customModelData(int customModelData) {
    }
}