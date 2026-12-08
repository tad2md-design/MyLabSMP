package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.ShulkerBox;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ShopGUI implements Listener {

    private static final int TOTEM_PRICE = 1_000;
    private static final int ENDER_PEARL_STACK_PRICE = 1_500;
    private static final int SHULKER_BOX_PRICE = 10_000;
    private static final int FULL_GEAR_BOX_PRICE = 2_000_000;
    private static final int STEAK_STACK_PRICE = 1_000;
    private static final int GOLDEN_APPLE_STACK_PRICE = 10_000;
    private static final int ROCKET_STACK_PRICE = 1_000;
    private static final int EXP_BOTTLE_STACK_PRICE = 5_000;
    private static final int MAX_ELYTRA_PRICE = 400_000_000;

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
                1,
                List.of(ChatColor.GRAY + "A life-saving totem.")
        ));
        inventory.setItem(11, createShopItem(
                Material.ENDER_PEARL,
                ChatColor.LIGHT_PURPLE + "16x Ender Pearls",
                ENDER_PEARL_STACK_PRICE,
                16,
                List.of(ChatColor.GRAY + "Buy a stack of 16 Ender Pearls.")
        ));
        inventory.setItem(12, createShopItem(
                Material.SHULKER_BOX,
                ChatColor.LIGHT_PURPLE + "Shulker Box",
                SHULKER_BOX_PRICE,
                1,
                List.of(ChatColor.GRAY + "A portable storage box.")
        ));
        inventory.setItem(13, createFullGearDisplayItem());
        inventory.setItem(14, createShopItem(
                Material.COOKED_BEEF,
                ChatColor.GOLD + "64x Steak",
                STEAK_STACK_PRICE,
                64,
                List.of(ChatColor.GRAY + "A full stack of cooked beef.")
        ));
        inventory.setItem(15, createShopItem(
                Material.GOLDEN_APPLE,
                ChatColor.GOLD + "64x Golden Apples",
                GOLDEN_APPLE_STACK_PRICE,
                64,
                List.of(ChatColor.GRAY + "A full stack of normal golden apples.")
        ));
        inventory.setItem(16, createRocketDisplayItem());
        inventory.setItem(17, createShopItem(
                Material.EXPERIENCE_BOTTLE,
                ChatColor.AQUA + "64x Experience Bottles",
                EXP_BOTTLE_STACK_PRICE,
                64,
                List.of(ChatColor.GRAY + "A full stack of experience bottles.")
        ));
        inventory.setItem(22, createMaxElytraDisplayItem());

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
            int amount,
            List<String> description) {

        ItemStack item = new ItemStack(material, amount);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(name);
            List<String> lore = new ArrayList<>(description);
            lore.add("");
            lore.add(ChatColor.YELLOW + "Price: " + ChatColor.GREEN + String.format("%,d", price) + " $");
            lore.add(ChatColor.GRAY + "Click to purchase");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }

        return item;
    }

    private ItemStack createRocketDisplayItem() {
        ItemStack item = new ItemStack(Material.FIREWORK_ROCKET, 64);
        if (item.getItemMeta() instanceof FireworkMeta meta) {
            meta.setPower(3);
            meta.setDisplayName(ChatColor.YELLOW + "64x Flight Duration 3 Rockets");
            meta.setLore(List.of(
                    ChatColor.GRAY + "A full stack of maximum flight duration rockets.",
                    "",
                    ChatColor.YELLOW + "Price: " + ChatColor.GREEN
                            + String.format("%,d", ROCKET_STACK_PRICE) + " $",
                    ChatColor.GRAY + "Click to purchase"
            ));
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
                    ChatColor.DARK_GRAY + "• Fully enchanted Netherite armor and tools",
                    ChatColor.DARK_GRAY + "• 2 stacks of 16 Ender Pearls",
                    ChatColor.DARK_GRAY + "• 16 Totems of Undying",
                    ChatColor.GRAY + "• No Elytra inside",
                    "",
                    ChatColor.YELLOW + "Price: " + ChatColor.GREEN
                            + String.format("%,d", FULL_GEAR_BOX_PRICE) + " $",
                    ChatColor.GRAY + "Click to purchase"
            ));
            item.setItemMeta(meta);
        }

        return item;
    }

    private void enchant(ItemStack item, Enchantment enchantment, int level) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.addEnchant(enchantment, level, true);
            item.setItemMeta(meta);
        }
    }

    private ItemStack createMaxElytra() {
        ItemStack elytra = new ItemStack(Material.ELYTRA);
        enchant(elytra, Enchantment.UNBREAKING, 3);
        enchant(elytra, Enchantment.MENDING, 1);
        ItemMeta meta = elytra.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.LIGHT_PURPLE + "Max Enchanted Elytra");
            meta.setLore(List.of(
                    ChatColor.GRAY + "Unbreaking III",
                    ChatColor.GRAY + "Mending"
            ));
            elytra.setItemMeta(meta);
        }
        return elytra;
    }

    private ItemStack createMaxElytraDisplayItem() {
        ItemStack item = createMaxElytra();
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setLore(List.of(
                    ChatColor.GRAY + "Maximum legitimate Elytra enchantments:",
                    ChatColor.GRAY + "• Unbreaking III",
                    ChatColor.GRAY + "• Mending",
                    "",
                    ChatColor.YELLOW + "Price: " + ChatColor.GREEN
                            + String.format("%,d", MAX_ELYTRA_PRICE) + " $",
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
            ItemStack helmet = new ItemStack(Material.NETHERITE_HELMET);
            enchant(helmet, Enchantment.PROTECTION, 4);
            enchant(helmet, Enchantment.UNBREAKING, 3);
            enchant(helmet, Enchantment.MENDING, 1);
            enchant(helmet, Enchantment.RESPIRATION, 3);
            enchant(helmet, Enchantment.AQUA_AFFINITY, 1);
            enchant(helmet, Enchantment.THORNS, 3);

            ItemStack chestplate = new ItemStack(Material.NETHERITE_CHESTPLATE);
            enchant(chestplate, Enchantment.PROTECTION, 4);
            enchant(chestplate, Enchantment.UNBREAKING, 3);
            enchant(chestplate, Enchantment.MENDING, 1);
            enchant(chestplate, Enchantment.THORNS, 3);

            ItemStack leggings = new ItemStack(Material.NETHERITE_LEGGINGS);
            enchant(leggings, Enchantment.PROTECTION, 4);
            enchant(leggings, Enchantment.UNBREAKING, 3);
            enchant(leggings, Enchantment.MENDING, 1);
            enchant(leggings, Enchantment.THORNS, 3);
            enchant(leggings, Enchantment.SWIFT_SNEAK, 3);

            ItemStack boots = new ItemStack(Material.NETHERITE_BOOTS);
            enchant(boots, Enchantment.PROTECTION, 4);
            enchant(boots, Enchantment.UNBREAKING, 3);
            enchant(boots, Enchantment.MENDING, 1);
            enchant(boots, Enchantment.FEATHER_FALLING, 4);
            enchant(boots, Enchantment.DEPTH_STRIDER, 3);
            enchant(boots, Enchantment.SOUL_SPEED, 3);
            enchant(boots, Enchantment.THORNS, 3);

            ItemStack sword = new ItemStack(Material.NETHERITE_SWORD);
            enchant(sword, Enchantment.SHARPNESS, 5);
            enchant(sword, Enchantment.LOOTING, 3);
            enchant(sword, Enchantment.SWEEPING_EDGE, 3);
            enchant(sword, Enchantment.FIRE_ASPECT, 2);
            enchant(sword, Enchantment.UNBREAKING, 3);
            enchant(sword, Enchantment.MENDING, 1);
            enchant(sword, Enchantment.KNOCKBACK, 2);

            ItemStack pickaxe = new ItemStack(Material.NETHERITE_PICKAXE);
            enchant(pickaxe, Enchantment.EFFICIENCY, 5);
            enchant(pickaxe, Enchantment.FORTUNE, 3);
            enchant(pickaxe, Enchantment.UNBREAKING, 3);
            enchant(pickaxe, Enchantment.MENDING, 1);

            ItemStack axe = new ItemStack(Material.NETHERITE_AXE);
            enchant(axe, Enchantment.EFFICIENCY, 5);
            enchant(axe, Enchantment.SHARPNESS, 5);
            enchant(axe, Enchantment.FORTUNE, 3);
            enchant(axe, Enchantment.UNBREAKING, 3);
            enchant(axe, Enchantment.MENDING, 1);

            ItemStack shovel = new ItemStack(Material.NETHERITE_SHOVEL);
            enchant(shovel, Enchantment.EFFICIENCY, 5);
            enchant(shovel, Enchantment.SILK_TOUCH, 1);
            enchant(shovel, Enchantment.UNBREAKING, 3);
            enchant(shovel, Enchantment.MENDING, 1);

            ItemStack hoe = new ItemStack(Material.NETHERITE_HOE);
            enchant(hoe, Enchantment.EFFICIENCY, 5);
            enchant(hoe, Enchantment.FORTUNE, 3);
            enchant(hoe, Enchantment.UNBREAKING, 3);
            enchant(hoe, Enchantment.MENDING, 1);

            org.bukkit.inventory.Inventory contents = shulkerBox.getInventory();
            contents.setItem(0, helmet);
            contents.setItem(1, chestplate);
            contents.setItem(2, leggings);
            contents.setItem(3, boots);
            contents.setItem(4, sword);
            contents.setItem(5, pickaxe);
            contents.setItem(6, axe);
            contents.setItem(7, shovel);
            contents.setItem(8, hoe);
            contents.setItem(9, new ItemStack(Material.ENDER_PEARL, 16));
            contents.setItem(10, new ItemStack(Material.ENDER_PEARL, 16));

            for (int slot = 11; slot < 27; slot++) {
                contents.setItem(slot, new ItemStack(Material.TOTEM_OF_UNDYING, 1));
            }

            blockMeta.setBlockState(shulkerBox);
        }

        blockMeta.setDisplayName(ChatColor.DARK_PURPLE + "Full Netherite Gear Box");
        blockMeta.setLore(List.of(
                ChatColor.GRAY + "Fully enchanted Netherite armor and tools",
                ChatColor.GRAY + "32 Ender Pearls and 16 Totems",
                ChatColor.GRAY + "Elytra is not included"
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

        switch (event.getRawSlot()) {
            case 10 -> purchase(player, new ItemStack(Material.TOTEM_OF_UNDYING),
                    TOTEM_PRICE, "Totem of Undying");
            case 11 -> purchase(player, new ItemStack(Material.ENDER_PEARL, 16),
                    ENDER_PEARL_STACK_PRICE, "16 Ender Pearls");
            case 12 -> purchase(player, new ItemStack(Material.SHULKER_BOX),
                    SHULKER_BOX_PRICE, "Shulker Box");
            case 13 -> purchase(player, createFullGearBox(),
                    FULL_GEAR_BOX_PRICE, "Full Netherite Gear Box");
            case 14 -> purchase(player, new ItemStack(Material.COOKED_BEEF, 64),
                    STEAK_STACK_PRICE, "64 Steak");
            case 15 -> purchase(player, new ItemStack(Material.GOLDEN_APPLE, 64),
                    GOLDEN_APPLE_STACK_PRICE, "64 Golden Apples");
            case 16 -> {
                ItemStack rockets = new ItemStack(Material.FIREWORK_ROCKET, 64);
                if (rockets.getItemMeta() instanceof FireworkMeta meta) {
                    meta.setPower(3);
                    rockets.setItemMeta(meta);
                }
                purchase(player, rockets, ROCKET_STACK_PRICE, "64 Flight Duration 3 Rockets");
            }
            case 17 -> purchase(player, new ItemStack(Material.EXPERIENCE_BOTTLE, 64),
                    EXP_BOTTLE_STACK_PRICE, "64 Experience Bottles");
            case 22 -> purchase(player, createMaxElytra(),
                    MAX_ELYTRA_PRICE, "Max Enchanted Elytra");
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
