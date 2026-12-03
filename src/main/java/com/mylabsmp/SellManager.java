
package com.mylabsmp;

import org.bukkit.Material;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class SellManager {

    private final MyLabSMP plugin;

    public SellManager(MyLabSMP plugin) {
        this.plugin = plugin;
    }

    public void sellAll(Player player) {
        double total = 0;
        int sold = 0;

        for (int i = 0; i < player.getInventory().getStorageContents().length; i++) {
            ItemStack item = player.getInventory().getItem(i);

            if (item == null || item.getType().isAir()) {
                continue;
            }

            double price = getPrice(item.getType());

            if (price <= 0) {
                continue;
            }

            total += price * item.getAmount();
            sold += item.getAmount();

            player.getInventory().setItem(i, null);
        }

        if (total <= 0) {
            player.sendMessage(ChatColor.RED + "You have nothing to sell!");
            return;
        }

        plugin.getEconomy().addMoney(player.getUniqueId(), total);

        player.sendMessage(ChatColor.GREEN + "Sold " + sold
                + " items for " + String.format("%.2f", total) + " $!");
    }

    private double getPrice(Material material) {
        switch (material) {
            case DIAMOND:
                return 1000;
            case EMERALD:
                return 500;
            case IRON_INGOT:
                return 100;
            case GOLD_INGOT:
                return 150;
            case COAL:
                return 500;
            case COPPER_INGOT:
                return 100;
            case RAW_IRON:
                return 80;
            case RAW_GOLD:
                return 120;
            case RAW_COPPER:
                return 30;
            default:
                return 0;
        }
    }
}
