package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

public class EndAccessManager implements Listener {
    private final MyLabSMP plugin;

    public EndAccessManager(MyLabSMP plugin) {
        this.plugin = plugin;
    }

    public boolean isUnlocked() {
        return plugin.getConfig().getBoolean("end-unlocked", false);
    }

    public boolean openEnd(org.bukkit.command.CommandSender sender) {
        if (!(sender instanceof Player player)
                || (!player.getName().equalsIgnoreCase("Tad7js")
                && !player.hasPermission("mylabsmp.admin"))) {
            sender.sendMessage(ChatColor.RED + "You are not allowed to open the End.");
            return true;
        }

        if (isUnlocked()) {
            player.sendMessage(ChatColor.YELLOW + "The End is already open.");
            return true;
        }

        plugin.getConfig().set("end-unlocked", true);
        plugin.saveConfig();
        Bukkit.broadcastMessage(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD
                + "THE END HAS BEEN UNLOCKED!");
        player.sendMessage(ChatColor.GREEN + "The End is now open for everyone.");
        return true;
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        if (isUnlocked() || event.getTo() == null || event.getTo().getWorld() == null) return;
        if (event.getTo().getWorld().getEnvironment() != World.Environment.THE_END) return;

        event.setCancelled(true);
        if (event.getCause() == PlayerTeleportEvent.TeleportCause.END_PORTAL
                || event.getCause() == PlayerTeleportEvent.TeleportCause.END_GATEWAY) {
            event.getPlayer().sendMessage(ChatColor.RED
                    + "The End is locked! The admin has not opened it yet.");
        } else {
            event.getPlayer().sendMessage(ChatColor.RED
                    + "You cannot enter the End until the admin opens it.");
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (isUnlocked()) return;
        Player player = event.getPlayer();
        if (player.getWorld().getEnvironment() != World.Environment.THE_END) return;
        World world = Bukkit.getWorld("world");
        if (world == null) return;
        player.teleport(new Location(world, -128.5, 71.0, -0.5));
        player.sendMessage(ChatColor.RED + "The End is locked. You were returned to spawn.");
    }
}
