package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CookieShopGUI implements Listener {

    private final MyLabSMP plugin;
    private final NamespacedKey specialItemKey;

    private static class CookieShopHolder implements InventoryHolder {
        private Inventory inventory;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    public CookieShopGUI(MyLabSMP plugin) {
        this.plugin = plugin;
        this.specialItemKey = new NamespacedKey(plugin, "cookie_special");
    }

    public void open(Player player) {
        CookieShopHolder holder = new CookieShopHolder();
        Inventory inventory = Bukkit.createInventory(
                holder, 54, ChatColor.GOLD + "Cookie Shop");
        holder.inventory = inventory;

        ItemStack filler = named(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < inventory.getSize(); i++) {
            inventory.setItem(i, filler);
        }

        inventory.setItem(4, named(
                Material.COOKIE,
                ChatColor.GOLD + "Your Cookies",
                ChatColor.YELLOW + String.valueOf(
                        plugin.getCookieManager().getCookies(player.getUniqueId()))
        ));

        inventory.setItem(10, shopItem(
                Material.NETHERITE_PICKAXE, "three-by-three-silk-touch",
                ChatColor.AQUA + "3x3 Silk Touch Pickaxe",
                "Mines a 3x3 area and keeps ores intact."));
        inventory.setItem(11, shopItem(
                Material.NETHERITE_PICKAXE, "three-by-three-flameos",
                ChatColor.GOLD + "3x3 Flameos Pickaxe",
                "Mines a 3x3 area and instantly smelts smeltable ores."));
        inventory.setItem(13, shopItem(
                Material.NETHERITE_CHESTPLATE, "netherite-armor-elytra",
                ChatColor.DARK_PURPLE + "Netherite Armor + Elytra",
                "A full Netherite armor set and Elytra."));
        inventory.setItem(14, shopItem(
                Material.FURNACE, "super-furnace",
                ChatColor.GOLD + "Super Furnace",
                "A furnace that smelts without using up fuel."));
        inventory.setItem(15, shopItem(
                Material.NETHERITE_AXE, "tree-axe",
                ChatColor.GREEN + "Tree Axe",
                "Breaks a tree in one go."));
        inventory.setItem(16, shopItem(
                Material.CHEST, "sell-chest",
                ChatColor.GOLD + "Sell Chest",
                "A special chest that sells stored items."));
        inventory.setItem(22, shopItem(
                Material.STICK, "sell-stick",
                ChatColor.YELLOW + "Sell Stick",
                "Use it to sell sellable items from your inventory."));
        inventory.setItem(25, shopItem(
                Material.BLUE_DYE, "mini-ore-robot",
                ChatColor.AQUA + "Mini Ore Robot",
                "A small blue robot that follows you and mines generators."));
        inventory.setItem(28, shopItem(Material.COAL_BLOCK, "coal-generator",
                ChatColor.GRAY + "Coal Generator", "One coal each time your robot mines it."));
        inventory.setItem(29, shopItem(Material.IRON_BLOCK, "iron-generator",
                ChatColor.WHITE + "Iron Generator", "One iron ore each time your robot mines it."));
        inventory.setItem(30, shopItem(Material.GOLD_BLOCK, "gold-generator",
                ChatColor.GOLD + "Gold Generator", "One gold ore each time your robot mines it."));
        inventory.setItem(31, shopItem(Material.DIAMOND_BLOCK, "diamond-generator",
                ChatColor.AQUA + "Diamond Generator", "One diamond ore each time your robot mines it."));
        inventory.setItem(32, shopItem(Material.EMERALD_BLOCK, "emerald-generator",
                ChatColor.GREEN + "Emerald Generator", "One emerald ore each time your robot mines it."));
        inventory.setItem(33, shopItem(Material.NETHERITE_BLOCK, "debris-generator",
                ChatColor.DARK_PURPLE + "Ancient Debris Generator", "One ancient debris each time your robot mines it."));
        inventory.setItem(34, shopItem(Material.QUARTZ_BLOCK, "quartz-generator",
                ChatColor.WHITE + "Nether Quartz Generator", "One Nether Quartz each time your robot mines it."));
        inventory.setItem(35, shopItem(Material.GOLD_BLOCK, "nether-gold-generator",
                ChatColor.GOLD + "Nether Gold Generator", "One Raw Gold each time your robot mines it."));

        player.openInventory(inventory);
    }

    private int getShopPrice(String key) {
        return switch (key) {
            case "three-by-three-silk-touch" -> 80;
            case "three-by-three-flameos" -> 100;
            case "netherite-armor-elytra" -> 250;
            case "tree-axe" -> 70;
            case "sell-chest" -> 60;
            case "sell-stick" -> 45;
            case "super-furnace" -> 75;
            case "mini-ore-robot" -> 100;
            case "coal-generator" -> 15;
            case "iron-generator" -> 30;
            case "gold-generator" -> 50;
            case "diamond-generator" -> 80;
            case "emerald-generator" -> 110;
            case "debris-generator" -> 160;
            case "quartz-generator" -> 45;
            case "nether-gold-generator" -> 55;
            default -> 0;
        };
    }

    private ItemStack shopItem(
            Material material, String priceKey, String name, String description) {
        int price = getShopPrice(priceKey);
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + description);
        lore.add("");
        if (price > 0) {
            lore.add(ChatColor.YELLOW + "Price: " + ChatColor.GOLD + price + " Cookies");
            lore.add(ChatColor.GRAY + "Click to purchase");
        } else {
            lore.add(ChatColor.RED + "Price not configured yet");
        }
        return named(material, name, lore.toArray(new String[0]));
    }

    private ItemStack named(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(List.of(lore));
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack specialItem(Material material, String name, String description, String specialType) {
        ItemStack item = named(material, name, ChatColor.GRAY + description);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(
                    specialItemKey, PersistentDataType.STRING, specialType);
            applyBestEnchantments(meta, specialType, material);
            item.setItemMeta(meta);
        }
        return item;
    }


    private void applyBestEnchantments(ItemMeta meta, String specialType, Material material) {
        switch (specialType) {
            case "three_by_three_pickaxe", "three_by_three_silk_touch", "three_by_three_flameos" -> {
                meta.addEnchant(org.bukkit.enchantments.Enchantment.EFFICIENCY, 5, true);
                meta.addEnchant(org.bukkit.enchantments.Enchantment.UNBREAKING, 3, true);
                meta.addEnchant(org.bukkit.enchantments.Enchantment.MENDING, 1, true);
                if (specialType.equals("three_by_three_silk_touch")) {
                    meta.addEnchant(org.bukkit.enchantments.Enchantment.SILK_TOUCH, 1, true);
                } else {
                    meta.addEnchant(org.bukkit.enchantments.Enchantment.FORTUNE, 3, true);
                }
            }
            case "tree_axe" -> {
                meta.addEnchant(org.bukkit.enchantments.Enchantment.EFFICIENCY, 5, true);
                meta.addEnchant(org.bukkit.enchantments.Enchantment.FORTUNE, 3, true);
                meta.addEnchant(org.bukkit.enchantments.Enchantment.UNBREAKING, 3, true);
                meta.addEnchant(org.bukkit.enchantments.Enchantment.MENDING, 1, true);
            }
            case "cookie_armor" -> {
                if (material == Material.ELYTRA) {
                    meta.addEnchant(org.bukkit.enchantments.Enchantment.UNBREAKING, 3, true);
                    meta.addEnchant(org.bukkit.enchantments.Enchantment.MENDING, 1, true);
                } else {
                    meta.addEnchant(org.bukkit.enchantments.Enchantment.PROTECTION, 4, true);
                    meta.addEnchant(org.bukkit.enchantments.Enchantment.THORNS, 3, true);
                    meta.addEnchant(org.bukkit.enchantments.Enchantment.UNBREAKING, 3, true);
                    meta.addEnchant(org.bukkit.enchantments.Enchantment.MENDING, 1, true);
                    if (material == Material.NETHERITE_HELMET) {
                        meta.addEnchant(org.bukkit.enchantments.Enchantment.RESPIRATION, 3, true);
                        meta.addEnchant(org.bukkit.enchantments.Enchantment.AQUA_AFFINITY, 1, true);
                    } else if (material == Material.NETHERITE_LEGGINGS) {
                        meta.addEnchant(org.bukkit.enchantments.Enchantment.SWIFT_SNEAK, 3, true);
                    } else if (material == Material.NETHERITE_BOOTS) {
                        meta.addEnchant(org.bukkit.enchantments.Enchantment.FEATHER_FALLING, 4, true);
                        meta.addEnchant(org.bukkit.enchantments.Enchantment.DEPTH_STRIDER, 3, true);
                        meta.addEnchant(org.bukkit.enchantments.Enchantment.SOUL_SPEED, 3, true);
                    }
                }
            }
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof CookieShopHolder)) {
            return;
        }
        event.setCancelled(true);

        if (event.getClickedInventory() != event.getView().getTopInventory()
                || !(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        String key = switch (event.getRawSlot()) {
            case 10 -> "three-by-three-silk-touch";
            case 11 -> "three-by-three-flameos";
            case 13 -> "netherite-armor-elytra";
            case 14 -> "super-furnace";
            case 15 -> "tree-axe";
            case 16 -> "sell-chest";
            case 22 -> "sell-stick";
            case 25 -> "mini-ore-robot";
            case 28 -> "coal-generator";
            case 29 -> "iron-generator";
            case 30 -> "gold-generator";
            case 31 -> "diamond-generator";
            case 32 -> "emerald-generator";
            case 33 -> "debris-generator";
            case 34 -> "quartz-generator";
            case 35 -> "nether-gold-generator";
            default -> null;
        };
        if (key == null) {
            return;
        }

        int price = getShopPrice(key);
        if (price <= 0) {
            player.sendMessage(ChatColor.RED + "This Cookie Shop price has not been configured yet.");
            return;
        }

        List<ItemStack> rewards = createRewards(key);
        Inventory simulated = Bukkit.createInventory(null, 36);
        ItemStack[] contents = player.getInventory().getStorageContents();
        ItemStack[] cloned = new ItemStack[contents.length];
        for (int i = 0; i < contents.length; i++) {
            cloned[i] = contents[i] == null ? null : contents[i].clone();
        }
        simulated.setContents(cloned);
        for (ItemStack reward : rewards) {
            Map<Integer, ItemStack> leftovers = simulated.addItem(reward.clone());
            if (!leftovers.isEmpty()) {
                player.sendMessage(ChatColor.RED + "Your inventory is full!");
                return;
            }
        }

        if (!plugin.getCookieManager().removeCookies(player.getUniqueId(), price)) {
            player.sendMessage(ChatColor.RED + "You don't have enough Cookies!");
            return;
        }

        for (ItemStack reward : rewards) {
            player.getInventory().addItem(reward);
        }
        player.sendMessage(ChatColor.GREEN + "Purchase successful!");
        open(player);
    }

    private List<ItemStack> createRewards(String key) {
        List<ItemStack> rewards = new ArrayList<>();
        switch (key) {
            case "three-by-three-silk-touch" -> rewards.add(specialItem(
                    Material.NETHERITE_PICKAXE, ChatColor.AQUA + "3x3 Silk Touch Pickaxe",
                    "Mines a 3x3 area and keeps ores intact.", "three_by_three_silk_touch"));
            case "three-by-three-flameos" -> rewards.add(specialItem(
                    Material.NETHERITE_PICKAXE, ChatColor.GOLD + "3x3 Flameos Pickaxe",
                    "Mines a 3x3 area and instantly smelts smeltable ores.", "three_by_three_flameos"));
            case "netherite-armor-elytra" -> {
                rewards.add(specialItem(Material.NETHERITE_HELMET,
                        ChatColor.DARK_PURPLE + "Cookie Netherite Helmet", "Cookie Shop armor.", "cookie_armor"));
                rewards.add(specialItem(Material.NETHERITE_CHESTPLATE,
                        ChatColor.DARK_PURPLE + "Cookie Netherite Chestplate", "Cookie Shop armor.", "cookie_armor"));
                rewards.add(specialItem(Material.NETHERITE_LEGGINGS,
                        ChatColor.DARK_PURPLE + "Cookie Netherite Leggings", "Cookie Shop armor.", "cookie_armor"));
                rewards.add(specialItem(Material.NETHERITE_BOOTS,
                        ChatColor.DARK_PURPLE + "Cookie Netherite Boots", "Cookie Shop armor.", "cookie_armor"));
                rewards.add(specialItem(Material.ELYTRA,
                        ChatColor.LIGHT_PURPLE + "Cookie Elytra", "Cookie Shop Elytra.", "cookie_armor"));
            }
            case "super-furnace" -> rewards.add(specialItem(
                    Material.FURNACE, ChatColor.GOLD + "Super Furnace",
                    "Place it to create a furnace with infinite fuel.", "super_furnace"));
            case "tree-axe" -> rewards.add(specialItem(
                    Material.NETHERITE_AXE, ChatColor.GREEN + "Tree Axe",
                    "Breaks a tree in one go.", "tree_axe"));
            case "sell-chest" -> rewards.add(specialItem(
                    Material.CHEST, ChatColor.GOLD + "Sell Chest",
                    "A special chest that sells stored items.", "sell_chest"));
            case "sell-stick" -> rewards.add(specialItem(
                    Material.STICK, ChatColor.YELLOW + "Sell Stick",
                    "Use it to sell sellable items from your inventory.", "sell_stick"));
            case "mini-ore-robot" -> rewards.add(plugin.getOreSystemManager().createRobotItem());
            case "coal-generator" -> rewards.add(plugin.getOreSystemManager().createGeneratorItem("COAL_ORE"));
            case "iron-generator" -> rewards.add(plugin.getOreSystemManager().createGeneratorItem("IRON_ORE"));
            case "gold-generator" -> rewards.add(plugin.getOreSystemManager().createGeneratorItem("GOLD_ORE"));
            case "diamond-generator" -> rewards.add(plugin.getOreSystemManager().createGeneratorItem("DIAMOND_ORE"));
            case "emerald-generator" -> rewards.add(plugin.getOreSystemManager().createGeneratorItem("EMERALD_ORE"));
            case "debris-generator" -> rewards.add(plugin.getOreSystemManager().createGeneratorItem("ANCIENT_DEBRIS"));
            case "quartz-generator" -> rewards.add(plugin.getOreSystemManager().createGeneratorItem("NETHER_QUARTZ_ORE"));
            case "nether-gold-generator" -> rewards.add(plugin.getOreSystemManager().createGeneratorItem("NETHER_GOLD_ORE"));
            default -> {
            }
        }
        return rewards;
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof CookieShopHolder) {
            event.setCancelled(true);
        }
    }

    public boolean isSpecialItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer().has(
                specialItemKey, PersistentDataType.STRING);
    }
}
