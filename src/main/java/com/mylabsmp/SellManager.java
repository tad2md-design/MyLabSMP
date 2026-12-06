
package com.mylabsmp;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class SellManager {

    private final MyLabSMP plugin;

    public SellManager(MyLabSMP plugin) {
        this.plugin = plugin;
    }

    public void sellContents(Player player, Inventory inventory) {
        double total = 0;
        int sold = 0;

        for (int i = 0; i < 45; i++) {
            ItemStack item = inventory.getItem(i);

            if (item == null || item.getType().isAir()) {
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
