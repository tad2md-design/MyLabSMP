package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class HomeManager {

    private final MyLabSMP plugin;
    private final Map<UUID, UUID> incomingRequests = new HashMap<>();
    private final Map<UUID, BukkitTask> expiryTasks = new HashMap<>();
    private final Map<UUID, Long> requestCooldowns = new HashMap<>();

    public HomeManager(MyLabSMP plugin) {
        this.plugin = plugin;
    }

    public boolean handleHome(Player player, String command) {
        UUID id = player.getUniqueId();
        String path = "homes." + id;

        if (command.equalsIgnoreCase("sethome")) {
            Location location = player.getLocation();
            if (location.getWorld() == null) {
                player.sendMessage(ChatColor.RED + "Could not save your home here.");
                return true;
            }

            plugin.getConfig().set(path + ".world", location.getWorld().getName());
            plugin.getConfig().set(path + ".x", location.getX());
            plugin.getConfig().set(path + ".y", location.getY());
            plugin.getConfig().set(path + ".z", location.getZ());
            plugin.getConfig().set(path + ".yaw", location.getYaw());
            plugin.getConfig().set(path + ".pitch", location.getPitch());
            plugin.saveConfig();

            player.sendMessage(ChatColor.GREEN + "Your home has been set!");
            return true;
        }

        if (!plugin.getConfig().contains(path + ".world")) {
            player.sendMessage(ChatColor.RED + "You haven't set a home yet. Use /sethome first.");
            return true;
        }

        String worldName = plugin.getConfig().getString(path + ".world");
        World world = worldName == null ? null : Bukkit.getWorld(worldName);
        if (world == null) {
            player.sendMessage(ChatColor.RED + "Your home world is not available.");
            return true;
        }

        Location home = new Location(
                world,
                plugin.getConfig().getDouble(path + ".x"),
                plugin.getConfig().getDouble(path + ".y"),
                plugin.getConfig().getDouble(path + ".z"),
                (float) plugin.getConfig().getDouble(path + ".yaw"),
                (float) plugin.getConfig().getDouble(path + ".pitch")
        );

        player.teleportAsync(home).thenAccept(success ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (player.isOnline() && Boolean.TRUE.equals(success)) {
                        player.sendMessage(ChatColor.GREEN + "Teleported home!");
                    } else if (player.isOnline()) {
                        player.sendMessage(ChatColor.RED + "Could not teleport you home.");
                    }
                })
        );
        return true;
    }

    public boolean handleTpa(Player player, String[] args) {
        if (args.length == 0) {
            player.sendMessage(ChatColor.YELLOW + "Use /tpa <player>, /tpa accept or /tpa deny.");
            return true;
        }

        if (args[0].equalsIgnoreCase("accept")) {
            UUID requesterId = incomingRequests.remove(player.getUniqueId());
            BukkitTask task = expiryTasks.remove(player.getUniqueId());
            if (task != null) {
                task.cancel();
            }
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
                        if (requester.isOnline()) {
                            requester.sendMessage(Boolean.TRUE.equals(success)
                                    ? ChatColor.GREEN + "Your teleport request was accepted!"
                                    : ChatColor.RED + "Teleport failed.");
                        }
                    })
            );
            player.sendMessage(ChatColor.GREEN + "Teleport request accepted.");
            return true;
        }

        if (args[0].equalsIgnoreCase("deny")) {
            UUID requesterId = incomingRequests.remove(player.getUniqueId());
            BukkitTask task = expiryTasks.remove(player.getUniqueId());
            if (task != null) {
                task.cancel();
            }
            if (requesterId == null) {
                player.sendMessage(ChatColor.RED + "You don't have a pending teleport request.");
                return true;
            }
            Player requester = Bukkit.getPlayer(requesterId);
            if (requester != null) {
                requester.sendMessage(ChatColor.RED + player.getName() + " denied your teleport request.");
            }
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

        target.sendMessage(ChatColor.GOLD + player.getName()
                + ChatColor.YELLOW + " wants to teleport to you.");
        target.sendMessage(ChatColor.YELLOW + "Use /tpa accept or /tpa deny. Request expires in 60 seconds.");
        player.sendMessage(ChatColor.GREEN + "Teleport request sent to " + target.getName() + ".");

        BukkitTask expiry = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            UUID pending = incomingRequests.get(target.getUniqueId());
            if (player.getUniqueId().equals(pending)) {
                incomingRequests.remove(target.getUniqueId());
                expiryTasks.remove(target.getUniqueId());
                if (player.isOnline()) {
                    player.sendMessage(ChatColor.RED + "Your teleport request expired.");
                }
                if (target.isOnline()) {
                    target.sendMessage(ChatColor.GRAY + "Teleport request expired.");
                }
            }
        }, 20L * 60L);
        expiryTasks.put(target.getUniqueId(), expiry);
        return true;
    }
}
