package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class HomeManager implements Listener {

    private static final int MAX_HOMES = 5;
    private static final int[] HOME_SLOTS = {2, 3, 4, 5, 6};

    private final MyLabSMP plugin;
    private final Map<UUID, UUID> incomingRequests = new HashMap<>();
    private final Map<UUID, BukkitTask> expiryTasks = new HashMap<>();
    private final Map<UUID, Long> requestCooldowns = new HashMap<>();
    private final Map<UUID, Integer> pendingRename = new HashMap<>();

    public HomeManager(MyLabSMP plugin) {
        this.plugin = plugin;
        migrateOldHomes();
    }

    private String homesPath(UUID id) {
        return "homes." + id + ".slots";
    }

    private String homePath(UUID id, int slot) {
        return homesPath(id) + "." + slot;
    }

    private ConfigurationSection getHomes(UUID id) {
        return plugin.getConfig().getConfigurationSection(homesPath(id));
    }

    private void migrateOldHomes() {
        for (String key : plugin.getConfig().getKeys(false)) {
            if (!key.equals("homes")) continue;
            ConfigurationSection players = plugin.getConfig().getConfigurationSection("homes");
            if (players == null) return;
            for (String playerId : players.getKeys(false)) {
                String oldPath = "homes." + playerId;
                String newPath = oldPath + ".slots.0";
                if (plugin.getConfig().contains(oldPath + ".world")
                        && !plugin.getConfig().contains(newPath + ".world")) {
                    plugin.getConfig().set(newPath + ".name", "Home");
                    plugin.getConfig().set(newPath + ".icon", Material.RED_BED.name());
                    for (String field : List.of("world", "x", "y", "z", "yaw", "pitch")) {
                        plugin.getConfig().set(newPath + "." + field,
                                plugin.getConfig().get(oldPath + "." + field));
                    }
                    for (String field : List.of("world", "x", "y", "z", "yaw", "pitch")) {
                        plugin.getConfig().set(oldPath + "." + field, null);
                    }
                }
            }
            plugin.saveConfig();
            return;
        }
    }

    public boolean handleHome(Player player, String command, String[] args) {
        if (command.equalsIgnoreCase("sethome")) {
            if (args.length == 0) {
                player.sendMessage(ChatColor.YELLOW + "Usage: /sethome <name>");
                return true;
            }
            String name = String.join(" ", args).trim();
            if (name.length() > 24) {
                player.sendMessage(ChatColor.RED + "Home name can have at most 24 characters.");
                return true;
            }
            if (name.isBlank()) {
                player.sendMessage(ChatColor.RED + "Enter a valid home name.");
                return true;
            }
            ConfigurationSection homes = getHomes(player.getUniqueId());
            if (homes != null) {
                for (String key : homes.getKeys(false)) {
                    String existing = homes.getString(key + ".name", "");
                    if (existing.equalsIgnoreCase(name)) {
                        player.sendMessage(ChatColor.RED + "You already have a home with that name.");
                        return true;
                    }
                }
            }
            int freeSlot = firstFreeSlot(player.getUniqueId());
            if (freeSlot == -1) {
                player.sendMessage(ChatColor.RED + "You already have the maximum of 5 homes.");
                return true;
            }
            saveHome(player, freeSlot, name);
            player.sendMessage(ChatColor.GREEN + "Home '" + name + "' saved! (" + (countHomes(player.getUniqueId())) + "/5)");
            return true;
        }

        if (args.length == 0) {
            openHomes(player);
            return true;
        }

        String requestedName = String.join(" ", args);
        Integer slot = findHome(player.getUniqueId(), requestedName);
        if (slot == null) {
            player.sendMessage(ChatColor.RED + "Home not found. Use /homes to see your homes.");
            return true;
        }
        teleportHome(player, slot);
        return true;
    }

    public boolean handleHomes(Player player) {
        openHomes(player);
        return true;
    }

    private void saveHome(Player player, int slot, String name) {
        Location location = player.getLocation();
        String path = homePath(player.getUniqueId(), slot);
        plugin.getConfig().set(path + ".name", name);
        plugin.getConfig().set(path + ".icon", Material.RED_BED.name());
        plugin.getConfig().set(path + ".world", location.getWorld().getName());
        plugin.getConfig().set(path + ".x", location.getX());
        plugin.getConfig().set(path + ".y", location.getY());
        plugin.getConfig().set(path + ".z", location.getZ());
        plugin.getConfig().set(path + ".yaw", location.getYaw());
        plugin.getConfig().set(path + ".pitch", location.getPitch());
        plugin.saveConfig();
    }

    private int countHomes(UUID id) {
        ConfigurationSection homes = getHomes(id);
        return homes == null ? 0 : homes.getKeys(false).size();
    }

    private int firstFreeSlot(UUID id) {
        ConfigurationSection homes = getHomes(id);
        for (int i = 0; i < MAX_HOMES; i++) {
            if (homes == null || !homes.contains(String.valueOf(i) + ".world")) return i;
        }
        return -1;
    }

    private Integer findHome(UUID id, String name) {
        ConfigurationSection homes = getHomes(id);
        if (homes == null) return null;
        for (String key : homes.getKeys(false)) {
            if (homes.getString(key + ".name", "").equalsIgnoreCase(name)) {
                try { return Integer.parseInt(key); }
                catch (NumberFormatException ignored) { return null; }
            }
        }
        return null;
    }

    private void openHomes(Player player) {
        Inventory inventory = Bukkit.createInventory(new HomeMenuHolder(MenuType.HOMES, -1), 9,
                ChatColor.DARK_GRAY + "Your Homes");
        for (int i = 0; i < MAX_HOMES; i++) {
            int slot = i;
            String path = homePath(player.getUniqueId(), slot);
            if (plugin.getConfig().contains(path + ".world")) {
                String name = plugin.getConfig().getString(path + ".name", "Home " + (slot + 1));
                Material icon = getIcon(path);
                ItemStack item = new ItemStack(icon);
                ItemMeta meta = item.getItemMeta();
                meta.setDisplayName(ChatColor.GREEN + name);
                List<String> lore = new ArrayList<>();
                lore.add(ChatColor.GRAY + "Left-click: teleport");
                lore.add(ChatColor.GRAY + "Right-click: options");
                meta.setLore(lore);
                item.setItemMeta(meta);
                inventory.setItem(HOME_SLOTS[i], item);
            } else {
                ItemStack empty = new ItemStack(Material.LIGHT_GRAY_STAINED_GLASS_PANE);
                ItemMeta meta = empty.getItemMeta();
                meta.setDisplayName(ChatColor.GRAY + "Empty home slot");
                meta.setLore(List.of(ChatColor.DARK_GRAY + "Set a home with /sethome <name>"));
                empty.setItemMeta(meta);
                inventory.setItem(HOME_SLOTS[i], empty);
            }
        }
        player.openInventory(inventory);
    }

    private void openOptions(Player player, int slot) {
        String path = homePath(player.getUniqueId(), slot);
        String name = plugin.getConfig().getString(path + ".name", "Home");
        Inventory inventory = Bukkit.createInventory(new HomeMenuHolder(MenuType.OPTIONS, slot), 9,
                ChatColor.DARK_GRAY + "Home: " + name);

        inventory.setItem(2, menuItem(Material.NAME_TAG, ChatColor.YELLOW + "Rename home",
                ChatColor.GRAY + "Choose a new name in chat"));
        inventory.setItem(4, menuItem(Material.ITEM_FRAME, ChatColor.AQUA + "Change icon",
                ChatColor.GRAY + "Hold an item and click here",
                ChatColor.GRAY + "Your held item will become the icon"));
        inventory.setItem(6, menuItem(Material.BARRIER, ChatColor.RED + "Delete home",
                ChatColor.GRAY + "Permanently deletes this home"));
        inventory.setItem(8, menuItem(Material.ARROW, ChatColor.WHITE + "Back",
                ChatColor.GRAY + "Return to your homes"));
        player.openInventory(inventory);
    }

    private ItemStack menuItem(Material material, String name, String... loreLines) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(List.of(loreLines));
        item.setItemMeta(meta);
        return item;
    }

    private Material getIcon(String path) {
        String iconName = plugin.getConfig().getString(path + ".icon", Material.RED_BED.name());
        Material material = Material.matchMaterial(iconName == null ? "" : iconName);
        return material == null || !material.isItem() ? Material.RED_BED : material;
    }

    private void teleportHome(Player player, int slot) {
        String path = homePath(player.getUniqueId(), slot);
        String worldName = plugin.getConfig().getString(path + ".world");
        World world = worldName == null ? null : Bukkit.getWorld(worldName);
        if (world == null) {
            player.sendMessage(ChatColor.RED + "Your home world is not available.");
            return;
        }
        Location home = new Location(world,
                plugin.getConfig().getDouble(path + ".x"),
                plugin.getConfig().getDouble(path + ".y"),
                plugin.getConfig().getDouble(path + ".z"),
                (float) plugin.getConfig().getDouble(path + ".yaw"),
                (float) plugin.getConfig().getDouble(path + ".pitch"));
        player.closeInventory();
        player.teleportAsync(home).thenAccept(success ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (player.isOnline()) {
                        player.sendMessage(Boolean.TRUE.equals(success)
                                ? ChatColor.GREEN + "Teleported to your home!"
                                : ChatColor.RED + "Could not teleport you home.");
                    }
                }));
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof HomeMenuHolder holder)) return;
        event.setCancelled(true);

        int rawSlot = event.getRawSlot();
        if (rawSlot < 0 || rawSlot >= event.getView().getTopInventory().getSize()) return;

        if (holder.type == MenuType.HOMES) {
            for (int i = 0; i < HOME_SLOTS.length; i++) {
                if (rawSlot != HOME_SLOTS[i]) continue;
                String path = homePath(player.getUniqueId(), i);
                if (!plugin.getConfig().contains(path + ".world")) return;
                if (event.isRightClick()) openOptions(player, i);
                else if (event.isLeftClick()) teleportHome(player, i);
                return;
            }
            return;
        }

        int homeSlot = holder.homeSlot;
        String path = homePath(player.getUniqueId(), homeSlot);
        if (rawSlot == 2) {
            pendingRename.put(player.getUniqueId(), homeSlot);
            player.closeInventory();
            player.sendMessage(ChatColor.YELLOW + "Type the new home name in chat. Type 'cancel' to cancel.");
        } else if (rawSlot == 4) {
            Material held = player.getInventory().getItemInMainHand().getType();
            if (held == Material.AIR || !held.isItem()) {
                player.sendMessage(ChatColor.RED + "Hold the item you want to use as the home icon.");
                return;
            }
            plugin.getConfig().set(path + ".icon", held.name());
            plugin.saveConfig();
            player.sendMessage(ChatColor.GREEN + "Home icon changed to " + held.name().toLowerCase().replace('_', ' ') + ".");
            openHomes(player);
        } else if (rawSlot == 6) {
            plugin.getConfig().set(path, null);
            plugin.saveConfig();
            player.sendMessage(ChatColor.GREEN + "Home deleted.");
            openHomes(player);
        } else if (rawSlot == 8) {
            openHomes(player);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof HomeMenuHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onRenameChat(AsyncPlayerChatEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        Integer slot = pendingRename.remove(playerId);
        if (slot == null) return;
        event.setCancelled(true);
        String newName = event.getMessage().trim();
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) return;
            if (newName.equalsIgnoreCase("cancel")) {
                player.sendMessage(ChatColor.YELLOW + "Home rename cancelled.");
                openHomes(player);
                return;
            }
            if (newName.isBlank() || newName.length() > 24) {
                player.sendMessage(ChatColor.RED + "Name must be between 1 and 24 characters. Try again with /homes.");
                openHomes(player);
                return;
            }
            Integer duplicate = findHome(playerId, newName);
            if (duplicate != null && duplicate != slot) {
                player.sendMessage(ChatColor.RED + "You already have a home with that name.");
                openHomes(player);
                return;
            }
            plugin.getConfig().set(homePath(playerId, slot) + ".name", newName);
            plugin.saveConfig();
            player.sendMessage(ChatColor.GREEN + "Home renamed to '" + newName + "'.");
            openHomes(player);
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pendingRename.remove(event.getPlayer().getUniqueId());
    }

    public boolean handleTpa(Player player, String[] args) {
        if (args.length == 0) {
            player.sendMessage(ChatColor.YELLOW + "Use /tpa <player>, /tpa accept or /tpa deny.");
            return true;
        }

        if (args[0].equalsIgnoreCase("accept")) {
            UUID requesterId = incomingRequests.remove(player.getUniqueId());
            BukkitTask task = expiryTasks.remove(player.getUniqueId());
            if (task != null) task.cancel();
            if (requesterId == null) {
                player.sendMessage(ChatColor.RED + "You don't have a pending teleport request.");
                return true;
            }
            Player requester = Bukkit.getPlayer(requesterId);
            if (requester == null) {
                player.sendMessage(ChatColor.RED + "That player is no longer online.");
                return true;
            }
            requester.teleportAsync(player.getLocation()).thenAccept(success ->
                    Bukkit.getScheduler().runTask(plugin, () -> {
                        if (requester.isOnline()) requester.sendMessage(Boolean.TRUE.equals(success)
                                ? ChatColor.GREEN + "Your teleport request was accepted!"
                                : ChatColor.RED + "Teleport failed.");
                    }));
            player.sendMessage(ChatColor.GREEN + "Teleport request accepted.");
            return true;
        }

        if (args[0].equalsIgnoreCase("deny")) {
            UUID requesterId = incomingRequests.remove(player.getUniqueId());
            BukkitTask task = expiryTasks.remove(player.getUniqueId());
            if (task != null) task.cancel();
            if (requesterId == null) {
                player.sendMessage(ChatColor.RED + "You don't have a pending teleport request.");
                return true;
            }
            Player requester = Bukkit.getPlayer(requesterId);
            if (requester != null) requester.sendMessage(ChatColor.RED + player.getName() + " denied your teleport request.");
            player.sendMessage(ChatColor.YELLOW + "Teleport request denied.");
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            player.sendMessage(ChatColor.RED + "Player not found or not online.");
            return true;
        }
        if (target.equals(player)) {
            player.sendMessage(ChatColor.RED + "You cannot send a request to yourself.");
            return true;
        }
        if (incomingRequests.containsKey(target.getUniqueId())) {
            player.sendMessage(ChatColor.RED + "That player already has a pending request.");
            return true;
        }

        long now = System.currentTimeMillis();
        long nextAllowed = requestCooldowns.getOrDefault(player.getUniqueId(), 0L);
        if (now < nextAllowed) {
            long seconds = Math.max(1, (nextAllowed - now) / 1000);
            player.sendMessage(ChatColor.RED + "Wait " + seconds + " seconds before sending another request.");
            return true;
        }

        incomingRequests.put(target.getUniqueId(), player.getUniqueId());
        requestCooldowns.put(player.getUniqueId(), now + 15000L);
        target.sendMessage(ChatColor.GOLD + player.getName() + ChatColor.YELLOW + " wants to teleport to you.");
        target.sendMessage(ChatColor.YELLOW + "Use /tpa accept or /tpa deny. Request expires in 60 seconds.");
        player.sendMessage(ChatColor.GREEN + "Teleport request sent to " + target.getName() + ".");

        BukkitTask expiry = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            UUID pending = incomingRequests.get(target.getUniqueId());
            if (player.getUniqueId().equals(pending)) {
                incomingRequests.remove(target.getUniqueId());
                expiryTasks.remove(target.getUniqueId());
                if (player.isOnline()) player.sendMessage(ChatColor.RED + "Your teleport request expired.");
                if (target.isOnline()) target.sendMessage(ChatColor.GRAY + "Teleport request expired.");
            }
        }, 20L * 60L);
        expiryTasks.put(target.getUniqueId(), expiry);
        return true;
    }

    private enum MenuType { HOMES, OPTIONS }

    private static final class HomeMenuHolder implements InventoryHolder {
        private final MenuType type;
        private final int homeSlot;
        private Inventory inventory;

        private HomeMenuHolder(MenuType type, int homeSlot) {
            this.type = type;
            this.homeSlot = homeSlot;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
