package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.Furnace;
import org.bukkit.block.TileState;
import org.bukkit.entity.Player;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.FurnaceBurnEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;

public class CookieToolsManager implements Listener {

    private static final int MAX_TREE_LOGS = 64;

    private final MyLabSMP plugin;
    private final NamespacedKey specialItemKey;
    private final NamespacedKey sellChestOwnerKey;
    private final NamespacedKey superFurnaceKey;
    private final NamespacedKey superFurnaceOwnerKey;

    public CookieToolsManager(MyLabSMP plugin) {
        this.plugin = plugin;
        this.specialItemKey = new NamespacedKey(plugin, "cookie_special");
        this.sellChestOwnerKey = new NamespacedKey(plugin, "sell_chest_owner");
        this.superFurnaceKey = new NamespacedKey(plugin, "super_furnace");
        this.superFurnaceOwnerKey = new NamespacedKey(plugin, "super_furnace_owner");
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    private String getSpecialType(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }
        return item.getItemMeta().getPersistentDataContainer().get(
                specialItemKey, PersistentDataType.STRING);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSpecialToolBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        String type = getSpecialType(player.getInventory().getItemInMainHand());
        if (type == null) {
            return;
        }

        Block origin = event.getBlock();
        if (isThreeByThreePickaxe(type)) {
            Bukkit.getScheduler().runTask(plugin, () -> breakThreeByThree(player, origin, type));
        } else if (type.equals("tree_axe") && isLog(origin.getType())) {
            Bukkit.getScheduler().runTask(plugin, () -> fellTree(player, origin));
        }
    }

    private boolean isThreeByThreePickaxe(String type) {
        return "three_by_three_pickaxe".equals(type)
                || "three_by_three_silk_touch".equals(type)
                || "three_by_three_flameos".equals(type);
    }

    private void breakThreeByThree(Player player, Block origin, String type) {
        if (!player.isOnline()) {
            return;
        }
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (!type.equals(getSpecialType(tool))) {
            return;
        }

        float pitch = player.getLocation().getPitch();
        double dirX = player.getLocation().getDirection().getX();
        double dirZ = player.getLocation().getDirection().getZ();

        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                if (a == 0 && b == 0) {
                    continue;
                }

                Block target;
                if (pitch > 60 || pitch < -60) {
                    target = origin.getRelative(a, 0, b);
                } else if (Math.abs(dirX) > Math.abs(dirZ)) {
                    target = origin.getRelative(0, a, b);
                } else {
                    target = origin.getRelative(a, b, 0);
                }
                breakExtraBlock(player, target, tool, type);
            }
        }
    }

    private void fellTree(Player player, Block origin) {
        if (!player.isOnline()) {
            return;
        }
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (!"tree_axe".equals(getSpecialType(tool))) {
            return;
        }

        Queue<Block> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        List<Block> logs = new ArrayList<>();
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    if (x != 0 || y != 0 || z != 0) {
                        Block neighbor = origin.getRelative(x, y, z);
                        if (isLog(neighbor.getType())) {
                            queue.add(neighbor);
                        }
                    }
                }
            }
        }

        while (!queue.isEmpty() && logs.size() < MAX_TREE_LOGS) {
            Block block = queue.remove();
            String key = block.getX() + ":" + block.getY() + ":" + block.getZ();
            if (!visited.add(key) || !isLog(block.getType())) {
                continue;
            }
            logs.add(block);

            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        if (x == 0 && y == 0 && z == 0) {
                            continue;
                        }
                        Block next = block.getRelative(x, y, z);
                        if (isLog(next.getType())) {
                            queue.add(next);
                        }
                    }
                }
            }
        }

        boolean hasLeaves = false;
        for (Block log : logs) {
            for (int x = -3; x <= 3 && !hasLeaves; x++) {
                for (int y = -3; y <= 3 && !hasLeaves; y++) {
                    for (int z = -3; z <= 3; z++) {
                        if (log.getRelative(x, y, z).getType().name().endsWith("_LEAVES")) {
                            hasLeaves = true;
                            break;
                        }
                    }
                }
            }
            if (hasLeaves) {
                break;
            }
        }

        if (!hasLeaves) {
            return;
        }

        for (Block log : logs) {
            breakExtraBlock(player, log, tool, "tree_axe");
        }
    }

    private boolean isLog(Material material) {
        String name = material.name();
        return name.endsWith("_LOG") || name.endsWith("_WOOD");
    }

    private void breakExtraBlock(Player player, Block block, ItemStack tool, String specialType) {
        if (block.getType().isAir() || !block.getType().isBlock()
                || block.getState() instanceof TileState
                || block.getType() == Material.BEDROCK) {
            return;
        }

        org.bukkit.event.block.BlockBreakEvent extraEvent =
                new org.bukkit.event.block.BlockBreakEvent(block, player);
        Bukkit.getPluginManager().callEvent(extraEvent);
        if (extraEvent.isCancelled()) {
            return;
        }

        if ("three_by_three_flameos".equals(specialType)) {
            List<ItemStack> drops = new ArrayList<>();
            for (ItemStack drop : block.getDrops(tool)) {
                drops.add(smeltIfPossible(drop));
            }
            block.setType(Material.AIR, false);
            for (ItemStack drop : drops) {
                if (drop != null && drop.getType() != Material.AIR) {
                    block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), drop);
                }
            }
        } else {
            block.breakNaturally(tool);
        }
    }

    private ItemStack smeltIfPossible(ItemStack input) {
        if (input == null || input.getType().isAir()) {
            return input;
        }

        for (org.bukkit.inventory.Recipe recipe : Bukkit.getRecipesFor(new ItemStack(input.getType()))) {
            if (recipe instanceof FurnaceRecipe furnaceRecipe
                    && furnaceRecipe.getInput().getType() == input.getType()) {
                ItemStack result = furnaceRecipe.getResult().clone();
                result.setAmount(result.getAmount() * input.getAmount());
                return result;
            }
        }
        return input.clone();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFlameosMainBlockDrops(org.bukkit.event.block.BlockDropItemEvent event) {
        ItemStack tool = event.getPlayer().getInventory().getItemInMainHand();
        if (!"three_by_three_flameos".equals(getSpecialType(tool))) {
            return;
        }

        for (Item itemEntity : event.getItems()) {
            ItemStack cooked = smeltIfPossible(itemEntity.getItemStack());
            if (cooked != null && !cooked.isSimilar(itemEntity.getItemStack())) {
                itemEntity.setItemStack(cooked);
            }
        }
    }

    @EventHandler
    public void onSuperFurnacePlace(BlockPlaceEvent event) {
        if (!"super_furnace".equals(getSpecialType(event.getItemInHand()))) {
            return;
        }
        if (!(event.getBlockPlaced().getState() instanceof Furnace furnace)) {
            return;
        }
        furnace.getPersistentDataContainer().set(superFurnaceKey, PersistentDataType.BYTE, (byte) 1);
        furnace.getPersistentDataContainer().set(superFurnaceOwnerKey, PersistentDataType.STRING,
                event.getPlayer().getUniqueId().toString());
        furnace.update();
        event.getPlayer().sendMessage(ChatColor.GOLD + "Super Furnace placed! It has unlimited fuel.");
    }

    @EventHandler
    public void onSuperFurnaceBreak(BlockBreakEvent event) {
        if (!(event.getBlock().getState() instanceof Furnace furnace)
                || !furnace.getPersistentDataContainer().has(superFurnaceKey, PersistentDataType.BYTE)) {
            return;
        }
        String owner = furnace.getPersistentDataContainer().get(superFurnaceOwnerKey, PersistentDataType.STRING);
        if (owner != null && !owner.equals(event.getPlayer().getUniqueId().toString())
                && !event.getPlayer().hasPermission("mylabsmp.admin")) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(ChatColor.RED + "This Super Furnace belongs to another player.");
            return;
        }
        event.setCancelled(true);
        event.getBlock().setType(Material.AIR, false);
        ItemStack item = new ItemStack(Material.FURNACE);
        org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.GOLD + "Super Furnace");
            meta.setLore(List.of(ChatColor.GRAY + "Unlimited fuel."));
            meta.getPersistentDataContainer().set(specialItemKey, PersistentDataType.STRING, "super_furnace");
            item.setItemMeta(meta);
        }
        event.getBlock().getWorld().dropItemNaturally(event.getBlock().getLocation(), item);
    }

    @EventHandler
    public void onSuperFurnaceOpen(InventoryOpenEvent event) {
        if (!(event.getInventory().getHolder() instanceof Furnace furnace)
                || !furnace.getPersistentDataContainer().has(superFurnaceKey, PersistentDataType.BYTE)) {
            return;
        }
        String owner = furnace.getPersistentDataContainer().get(superFurnaceOwnerKey, PersistentDataType.STRING);
        if (owner != null && !owner.equals(event.getPlayer().getUniqueId().toString())
                && !event.getPlayer().hasPermission("mylabsmp.admin")) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(ChatColor.RED + "This Super Furnace belongs to another player.");
        }
    }

    @EventHandler
    public void onSuperFurnaceClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Furnace furnace)
                || !furnace.getPersistentDataContainer().has(superFurnaceKey, PersistentDataType.BYTE)) {
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!furnace.getBlock().getType().isAir()
                    && furnace.getInventory().getSmelting() != null
                    && !furnace.getInventory().getSmelting().getType().isAir()
                    && (furnace.getInventory().getFuel() == null
                    || furnace.getInventory().getFuel().getType().isAir())) {
                furnace.getInventory().setFuel(new ItemStack(Material.COAL, 1));
            }
        });
    }

    @EventHandler
    public void onSuperFurnaceBurn(FurnaceBurnEvent event) {
        if (!(event.getBlock().getState() instanceof Furnace furnace)
                || !furnace.getPersistentDataContainer().has(superFurnaceKey, PersistentDataType.BYTE)) {
            return;
        }
        event.setBurnTime(32767);
        event.setBurning(true);
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (furnace.getInventory().getSmelting() != null
                    && !furnace.getInventory().getSmelting().getType().isAir()
                    && (furnace.getInventory().getFuel() == null
                    || furnace.getInventory().getFuel().getType().isAir())) {
                furnace.getInventory().setFuel(new ItemStack(Material.COAL, 1));
            }
        });
    }

    @EventHandler
    public void onSellChestPlace(BlockPlaceEvent event) {
        if (!"sell_chest".equals(getSpecialType(event.getItemInHand()))) {
            return;
        }

        if (!(event.getBlockPlaced().getState() instanceof Chest chest)) {
            return;
        }

        chest.getPersistentDataContainer().set(
                sellChestOwnerKey, PersistentDataType.STRING,
                event.getPlayer().getUniqueId().toString());
        chest.update();
        event.getPlayer().sendMessage(ChatColor.GOLD
                + "Sell Chest placed. Only you can use it.");
    }

    @EventHandler
    public void onSellChestOpen(InventoryOpenEvent event) {
        if (!(event.getInventory().getHolder() instanceof Chest chest)) {
            return;
        }

        String owner = chest.getPersistentDataContainer().get(
                sellChestOwnerKey, PersistentDataType.STRING);
        if (owner == null) {
            return;
        }

        if (event.getPlayer() instanceof Player player
                && !player.getUniqueId().toString().equals(owner)) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.RED
                    + "This Sell Chest belongs to another player.");
        }
    }

    @EventHandler
    public void onSellChestClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof Chest chest)) {
            return;
        }

        String owner = chest.getPersistentDataContainer().get(
                sellChestOwnerKey, PersistentDataType.STRING);
        if (owner == null || !(event.getPlayer() instanceof Player player)
                || !player.getUniqueId().toString().equals(owner)) {
            return;
        }

        plugin.getSellManager().sellContents(player, event.getInventory());
    }

    @EventHandler
    public void onSellStickUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_AIR
                && event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (!"sell_stick".equals(getSpecialType(event.getItem()))) {
            return;
        }

        event.setCancelled(true);
        plugin.getSellManager().sellContents(
                event.getPlayer(), event.getPlayer().getInventory());
    }
}
