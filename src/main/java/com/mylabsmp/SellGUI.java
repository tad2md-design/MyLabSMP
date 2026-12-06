
package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.event.EventHandler;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SellGUI implements Listener {

    private static final String TITLE = ChatColor.DARK_GRAY + "Sell Items";

    private final MyLabSMP plugin;
    private final Map<UUID, Inventory> activeInventories = new HashMap<>();

    public SellGUI(MyLabSMP plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        Inventory gui = Bukkit.createInventory(null, 54, TITLE);

        ItemStack glass = createItem(
                Material.BLACK_STAINED_GLASS_PANE, " ");

        for (int i = 45; i < 54; i++) {
            gui.setItem(i, glass);
        }

        gui.setItem(48, createItem(
                Material.EMERALD_BLOCK,
                ChatColor.GREEN + "" + ChatColor.BOLD + "SELL",
                ChatColor.GRAY + "Sell all inserted items"
        ));

        gui.setItem(50, createItem(
                Material.BARRIER,
                ChatColor.RED + "" + ChatColor.BOLD + "CLOSE",
                ChatColor.GRAY + "Close this menu"
        ));

        activeInventories.put(player.getUniqueId(), gui);
        player.openInventory(gui);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        Inventory gui = activeInventories.get(player.getUniqueId());

        if (gui == null || event.getView().getTopInventory() != gui) {
            return;
        }

        int slot = event.getRawSlot();

        if (slot >= 45 && slot < 54) {
            event.setCancelled(true);

            if (slot == 48) {
                plugin.getSellManager().sellContents(player, gui);
                player.closeInventory();
            }

            if (slot == 50) {
                player.closeInventory();
            }

            return;
        }

        if (event.isShiftClick()) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        Inventory gui = activeInventories.get(player.getUniqueId());

        if (gui == null || event.getView().getTopInventory() != gui) {
            return;
        }

        for (int slot : event.getRawSlots()) {
            if (slot >= 45) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }

        Inventory gui = activeInventories.remove(player.getUniqueId());

        if (gui == null || event.getInventory() != gui) {
            return;
        }

        for (int i = 0; i < 45; i++) {
            ItemStack item = gui.getItem(i);

            if (item == null || item.getType().isAir()) {
                continue;
            }

            Map<Integer, ItemStack> leftovers =
                    player.getInventory().addItem(item);

            for (ItemStack leftover : leftovers.values()) {
                player.getWorld().dropItemNaturally(
                        player.getLocation(), leftover);
            }
        }
    }

    private ItemStack createItem(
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
