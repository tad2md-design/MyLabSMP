
package com.mylabsmp;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;

public class SellManager {

    private final MyLabSMP plugin;
    private final NamespacedKey specialItemKey;

    public SellManager(MyLabSMP plugin) {
        this.plugin = plugin;
        this.specialItemKey = new NamespacedKey(plugin, "cookie_special");
    }

    public void sellContents(Player player, Inventory inventory) {
        double total = 0;
        int sold = 0;

        int limit = inventory instanceof PlayerInventory
                ? 36 : Math.min(45, inventory.getSize());
        for (int i = 0; i < limit; i++) {
            ItemStack item = inventory.getItem(i);

            if (item == null || item.getType().isAir()) {
                continue;
            }

            if (item.hasItemMeta() && item.getItemMeta().getPersistentDataContainer()
                    .has(specialItemKey, PersistentDataType.STRING)) {
                continue;
            }

            double price = SellPrices.getPrice(item.getType());

            if (price <= 0) {
                continue;
            }

            total += price * item.getAmount();
            sold += item.getAmount();

            inventory.setItem(i, null);
        }

        if (total <= 0) {
            player.sendMessage(ChatColor.RED + "You have nothing to sell!");
            return;
        }

        plugin.getEconomy().addMoney(player.getUniqueId(), total);

        player.sendMessage(
                ChatColor.GREEN + "Sold " + sold
                + " items for " + String.format("%.2f", total) + " $!"
        );
    }
}
