package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.concurrent.ThreadLocalRandom;

public class RandomTeleportManager implements CommandExecutor {

    private final MyLabSMP plugin;
    private static final int MAX_RADIUS = 5000;
    private static final int MIN_RADIUS = 250;
    private static final int MAX_ATTEMPTS = 80;

    public RandomTeleportManager(MyLabSMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }
        teleportRandom(player, false);
        return true;
    }

    public void teleportRandom(Player player, boolean leavingSpawn) {
        if (!player.isOnline()) return;

        World world = Bukkit.getWorld("world");
        if (world == null) {
            player.sendMessage(ChatColor.RED + "RTP world was not found.");
            return;
        }

        Location destination = findSafeLocation(world);
        if (destination == null) {
            player.sendMessage(ChatColor.RED + "Could not find a safe RTP location. Please try /rtp again.");
            return;
        }

        player.teleportAsync(destination).thenAccept(success -> {
            if (!success || !player.isOnline()) return;
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (leavingSpawn) {
                    player.sendMessage(ChatColor.GREEN + "You left spawn and were randomly teleported!");
                    player.sendMessage(ChatColor.YELLOW + "You can use " + ChatColor.GOLD + "/rtp"
                            + ChatColor.YELLOW + " any time to teleport somewhere random again.");
                } else {
                    player.sendMessage(ChatColor.GREEN + "Random teleport successful!");
                }
            });
        });
    }

    private Location findSafeLocation(World world) {
        ThreadLocalRandom random = ThreadLocalRandom.current();

        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            double angle = random.nextDouble(0, Math.PI * 2);
            int radius = random.nextInt(MIN_RADIUS, MAX_RADIUS + 1);
            int x = (int) Math.round(21.2 + Math.cos(angle) * radius);
            int z = (int) Math.round(-55.5 + Math.sin(angle) * radius);

            if (!world.getWorldBorder().isInside(new Location(world, x, 64, z))) {
                continue;
            }

            Block ground = world.getHighestBlockAt(x, z);
            Block feet = ground.getRelative(0, 1, 0);
            Block head = ground.getRelative(0, 2, 0);

            if (!ground.getType().isSolid()
                    || ground.isLiquid()
                    || !feet.isPassable()
                    || !head.isPassable()
                    || feet.isLiquid()
                    || head.isLiquid()) {
                continue;
            }

            Location result = new Location(world, x + 0.5, ground.getY() + 1.0, z + 0.5);
            result.setYaw(random.nextFloat() * 360.0f);
            result.setPitch(0.0f);
            return result;
        }
        return null;
    }
}
