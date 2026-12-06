package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class CookieManager {

    private static final long TICKS_PER_COOKIE = 20L * 60L;

    private final MyLabSMP plugin;
    private final Set<String> cookieBlocks = new HashSet<>();
    private final Map<UUID, Integer> cookies = new HashMap<>();
    private final Map<UUID, Long> timeOnCookieBlock = new HashMap<>();
    private BukkitTask task;

    public CookieManager(MyLabSMP plugin) {
        this.plugin = plugin;
        cookieBlocks.addAll(plugin.getConfig().getStringList("cookie-blocks"));

        if (plugin.getConfig().isConfigurationSection("cookies")) {
            for (String id : plugin.getConfig().getConfigurationSection("cookies").getKeys(false)) {
                try {
                    cookies.put(UUID.fromString(id),
                            plugin.getConfig().getInt("cookies." + id));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }

        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    private void tick() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID id = player.getUniqueId();
            if (!isStandingOnCookieBlock(player.getLocation())) {
                timeOnCookieBlock.remove(id);
                continue;
            }

            long ticks = timeOnCookieBlock.getOrDefault(id, 0L) + 20L;
            if (ticks >= TICKS_PER_COOKIE) {
                ticks -= TICKS_PER_COOKIE;
                cookies.put(id, getCookies(id) + 1);
                player.sendMessage(ChatColor.GOLD + "+1 Cookie "
                        + ChatColor.GRAY + "(Total: " + ChatColor.YELLOW
                        + getCookies(id) + ChatColor.GRAY + ")");
                saveCookies();
            }
            timeOnCookieBlock.put(id, ticks);
        }

        timeOnCookieBlock.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
    }

    private boolean isStandingOnCookieBlock(Location playerLocation) {
        if (playerLocation.getWorld() == null) {
            return false;
        }
        Block block = playerLocation.getBlock().getRelative(0, -1, 0);
        return cookieBlocks.contains(key(block.getLocation()));
    }

    private String key(Location location) {
        return location.getWorld().getName() + ","
                + location.getBlockX() + ","
                + location.getBlockY() + ","
                + location.getBlockZ();
    }

    public int getCookies(UUID playerId) {
        return cookies.getOrDefault(playerId, 0);
    }

    public boolean removeCookies(UUID playerId, int amount) {
        if (amount <= 0 || getCookies(playerId) < amount) {
            return false;
        }
        cookies.put(playerId, getCookies(playerId) - amount);
        saveCookies();
        return true;
    }

    public void addCookies(UUID playerId, int amount) {
        if (amount <= 0) {
            return;
        }
        cookies.put(playerId, getCookies(playerId) + amount);
        saveCookies();
    }

    public boolean handleBlockCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }
        if (!player.getName().equalsIgnoreCase("Tad7js")
                && !player.hasPermission("mylabsmp.admin")) {
            player.sendMessage(ChatColor.RED + "You are not allowed to use this command.");
            return true;
        }
        if (args.length == 0) {
            player.sendMessage(ChatColor.YELLOW + "Use /cookieblock add, remove or list.");
            return true;
        }

        if (args[0].equalsIgnoreCase("list")) {
            player.sendMessage(ChatColor.GOLD + "Cookie blocks: " + cookieBlocks.size());
            for (String block : cookieBlocks) {
                player.sendMessage(ChatColor.GRAY + "- " + block);
            }
            return true;
        }

        Block target = player.getTargetBlockExact(6);
        if (target == null || target.getType().isAir()) {
            player.sendMessage(ChatColor.RED + "Look at a block within 6 blocks.");
            return true;
        }

        String key = key(target.getLocation());
        if (args[0].equalsIgnoreCase("add")) {
            if (cookieBlocks.add(key)) {
                saveCookieBlocks();
                player.sendMessage(ChatColor.GREEN + "Cookie block marked: " + key);
            } else {
                player.sendMessage(ChatColor.YELLOW + "This block is already marked.");
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("remove")) {
            if (cookieBlocks.remove(key)) {
                saveCookieBlocks();
                player.sendMessage(ChatColor.GREEN + "Cookie block removed.");
            } else {
                player.sendMessage(ChatColor.RED + "This block is not marked.");
            }
            return true;
        }

        player.sendMessage(ChatColor.YELLOW + "Use /cookieblock add, remove or list.");
        return true;
    }

    private void saveCookieBlocks() {
        plugin.getConfig().set("cookie-blocks", cookieBlocks.stream().sorted().toList());
        plugin.saveConfig();
    }

    private void saveCookies() {
        for (Map.Entry<UUID, Integer> entry : cookies.entrySet()) {
            plugin.getConfig().set("cookies." + entry.getKey(), entry.getValue());
        }
        plugin.saveConfig();
    }

    public void stop() {
        if (task != null) {
            task.cancel();
        }
        saveCookies();
        saveCookieBlocks();
    }
}
