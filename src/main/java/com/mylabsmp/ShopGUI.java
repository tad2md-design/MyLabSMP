package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.ShulkerBox;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Map;

public class ShopGUI implements Listener {

    private static final int TOTEM_PRICE = 1_000;
    private static final int ENDER_PEARL_PRICE = 500;
    private static final int SHULKER_BOX_PRICE = 10_000;
    private static final int STEAK_PRICE = 100;
    private static final int FULL_GEAR_BOX_PRICE = 1_000_000;

    private final MyLabSMP plugin;

    private static class ShopHolder implements InventoryHolder {
        private Inventory inventory;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    public ShopGUI(MyLabSMP plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        ShopHolder holder = new ShopHolder();
        Inventory inventory = Bukkit.createInventory(
                holder,
                27,
                ChatColor.GOLD + "MyLab SMP Shop"
        );
        holder.inventory = inventory;

        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta fillerMeta = filler.getItemMeta();
        if (fillerMeta != null) {
            fillerMeta.setDisplayName(" ");
            filler.setItemMeta(fillerMeta);
        }

        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, filler);
        }

        inventory.setItem(4, createInfoItem(player));
        inventory.setItem(10, createShopItem(
                Material.TOTEM_OF_UNDYING,
                ChatColor.GOLD + "Totem of Undying",
                TOTEM_PRICE,
                List.of(ChatColor.GRAY + "A life-saving totem.")
        ));
        inventory.setItem(12, createShopItem(
                Material.ENDER_PEARL,
                ChatColor.LIGHT_PURPLE + "Ender Pearl",
                ENDER_PEARL_PRICE,
                List.of(ChatColor.GRAY + "Teleport to another location.")
        ));
        inventory.setItem(14, createShopItem(
                Material.SHULKER_BOX,
                ChatColor.LIGHT_PURPLE + "Shulker Box",
                SHULKER_BOX_PRICE,
                List.of(ChatColor.GRAY + "A portable storage box.")
        ));
        inventory.setItem(16, createShopItem(
                Material.COOKED_BEEF,
                ChatColor.RED + "Steak",
                STEAK_PRICE,
                List.of(ChatColor.GRAY + "A tasty food item.")
        ));
        inventory.setItem(22, createFullGearDisplayItem());

        player.openInventory(inventory);
    }

    private ItemStack createInfoItem(Player player) {
        ItemStack item = new ItemStack(Material.GOLD_INGOT);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(ChatColor.GOLD + "Your balance");
            meta.setLore(List.of(
                    ChatColor.GREEN + String.format(
                            "%,.2f", plugin.getEconomy().getBalance(player.getUniqueId())
                    ) + " $",
                    ChatColor.GRAY + "Click an item to purchase it."
            ));
            item.setItemMeta(meta);
        }

        return item;
    }

    private ItemStack createShopItem(
            Material material,
            String name,
            int price,
            List<String> description) {

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(name);
            java.util.ArrayList<String> lore = new java.util.ArrayList<>(description);
            lore.add("");
            lore.add(ChatColor.YELLOW + "Price: " + ChatColor.GREEN + String.format("%,d", price) + " $");
            lore.add(ChatColor.GRAY + "Click to purchase");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }

        return item;
    }

    private ItemStack createFullGearDisplayItem() {
        ItemStack item = createFullGearBox();
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(ChatColor.DARK_PURPLE + "Full Netherite Gear Box");
            meta.setLore(List.of(
                    ChatColor.GRAY + "A shulker box containing:",
                    ChatColor.DARK_GRAY + "• Full Netherite armor",
                    ChatColor.DARK_GRAY + "• Netherite tools and sword",
                    ChatColor.DARK_GRAY + "• Ender Pearls and Totems",
                    "",
                    ChatColor.YELLOW + "Price: " + ChatColor.GREEN
                            + String.format("%,d", FULL_GEAR_BOX_PRICE) + " $",
                    ChatColor.GRAY + "Click to purchase"
            ));
            item.setItemMeta(meta);
        }

        return item;
    }

    private ItemStack createFullGearBox() {
        ItemStack box = new ItemStack(Material.SHULKER_BOX);
        ItemMeta itemMeta = box.getItemMeta();

        if (!(itemMeta instanceof BlockStateMeta blockMeta)) {
            return box;
        }

        BlockState state = blockMeta.getBlockState();
        if (state instanceof ShulkerBox shulkerBox) {
            shulkerBox.getInventory().setContents(new ItemStack[] {
                    new ItemStack(Material.NETHERITE_HELMET),
                    new ItemStack(Material.NETHERITE_CHESTPLATE),
                    new ItemStack(Material.NETHERITE_LEGGINGS),
                    new ItemStack(Material.NETHERITE_BOOTS),
                    new ItemStack(Material.NETHERITE_SWORD),
                    new ItemStack(Material.NETHERITE_PICKAXE),
                    new ItemStack(Material.NETHERITE_AXE),
                    new ItemStack(Material.NETHERITE_SHOVEL),
                    new ItemStack(Material.NETHERITE_HOE),
                    new ItemStack(Material.ENDER_PEARL, 16),
                    new ItemStack(Material.TOTEM_OF_UNDYING),
                    new ItemStack(Material.TOTEM_OF_UNDYING)
            });
            blockMeta.setBlockState(shulkerBox);
        }

        blockMeta.setDisplayName(ChatColor.DARK_PURPLE + "Full Netherite Gear Box");
        blockMeta.setLore(List.of(
                ChatColor.GRAY + "Full Netherite armor and tools",
                ChatColor.GRAY + "Includes Ender Pearls and Totems"
        ));
        box.setItemMeta(blockMeta);
        return box;
    }

    @EventHandler
    public void onShopClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof ShopHolder)) {
            return;
        }

        event.setCancelled(true);

        if (event.getClickedInventory() != top
                || !(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        int slot = event.getRawSlot();

        switch (slot) {
            case 10 -> purchase(player, new ItemStack(Material.TOTEM_OF_UNDYING),
                    TOTEM_PRICE, "Totem of Undying");
            case 12 -> purchase(player, new ItemStack(Material.ENDER_PEARL),
                    ENDER_PEARL_PRICE, "Ender Pearl");
            case 14 -> purchase(player, new ItemStack(Material.SHULKER_BOX),
                    SHULKER_BOX_PRICE, "Shulker Box");
            case 16 -> purchase(player, new ItemStack(Material.COOKED_BEEF),
                    STEAK_PRICE, "Steak");
            case 22 -> purchase(player, createFullGearBox(),
                    FULL_GEAR_BOX_PRICE, "Full Netherite Gear Box");
            default -> {
            }
        }
    }

    @EventHandler
    public void onShopDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof ShopHolder) {
            event.setCancelled(true);
        }
    }

    private void purchase(Player player, ItemStack reward, int price, String itemName) {
        Inventory simulatedInventory = Bukkit.createInventory(null, 36);
        ItemStack[] currentContents = player.getInventory().getStorageContents();
        ItemStack[] clonedContents = new ItemStack[currentContents.length];

        for (int i = 0; i < currentContents.length; i++) {
            clonedContents[i] = currentContents[i] == null
                    ? null : currentContents[i].clone();
        }

        simulatedInventory.setContents(clonedContents);
        Map<Integer, ItemStack> leftovers = simulatedInventory.addItem(reward.clone());

        if (!leftovers.isEmpty()) {
            player.sendMessage(ChatColor.RED + "Your inventory is full!");
            return;
        }

        if (!plugin.getEconomy().removeMoney(player.getUniqueId(), price)) {
            player.sendMessage(ChatColor.RED + "You don't have enough money!");
            return;
        }

        player.getInventory().addItem(reward);
        player.sendMessage(ChatColor.GREEN + "You bought "
                + ChatColor.YELLOW + itemName
                + ChatColor.GREEN + " for "
                + ChatColor.YELLOW + String.format("%,d", price)
                + " $!");
    }
}
