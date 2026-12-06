
package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

public class SellGUI {

    public static final String TITLE = "§8Sell Items";

    public static void open(Player player) {
        Inventory gui = Bukkit.createInventory(null, 54, TITLE);

        // Dark glass bottom bar
        ItemStack glass = createItem(
                Material.BLACK_STAINED_GLASS_PANE, " ");

        for (int slot = 45; slot < 54; slot++) {
            gui.setItem(slot, glass);
        }

        // SELL button
        gui.setItem(48, createItem(
                Material.EMERALD_BLOCK,
                "§a§lSELL",
                "§7Sell all inserted items"
        ));

        // CLOSE button
        gui.setItem(50, createItem(
                Material.BARRIER,
                "§c§lCLOSE",
                "§7Close this menu"
        ));

        player.openInventory(gui);
    }

    private static ItemStack createItem(
            Material material, String name, String... lore) {

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(Arrays.asList(lore));
            item.setItemMeta(meta);
        }

        return item;
    }
}
