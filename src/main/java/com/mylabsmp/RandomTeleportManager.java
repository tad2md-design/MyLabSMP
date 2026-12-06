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

    private static final int MIN_RADIUS = 500;
    private static final int MAX_RADIUS = 5000;
    private static final int MAX_ATTEMPTS = 120;
    private static final double PLAYER_CLEARANCE = 32.0;

    private final MyLabSMP plugin;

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
        if (!player.isOnline()) {
            return;
        }

        World world = Bukkit.getWorld("world");
        if (world == null) {
            player.sendMessage(ChatColor.RED + "RTP world was not found.");
            clearAutomaticPending(player, leavingSpawn);
            return;
        }

        Location destination = findSafeLocation(world, player);
        if (destination == null) {
            player.sendMessage(ChatColor.RED
                    + "Could not find a safe RTP location. Please try /rtp again.");
            clearAutomaticPending(player, leavingSpawn);
            return;
        }

        player.teleportAsync(destination).whenComplete((success, error) ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (error != null || !Boolean.TRUE.equals(success)) {
                        if (player.isOnline()) {
                            player.sendMessage(ChatColor.RED + "RTP failed. Please try /rtp again.");
                        }
                        clearAutomaticPending(player, leavingSpawn);
                        return;
                    }

                    if (!player.isOnline()) {
                        return;
                    }

                    if (leavingSpawn) {
                        player.sendMessage(ChatColor.GREEN
                                + "You left spawn and were randomly teleported!");
                        player.sendMessage(ChatColor.YELLOW + "Use "
                                + ChatColor.GOLD + "/rtp"
                                + ChatColor.YELLOW
                                + " whenever you want another random location.");
                    } else {
                        player.sendMessage(ChatColor.GREEN + "Random teleport successful!");
                    }
                })
        );
    }

    private void clearAutomaticPending(Player player, boolean leavingSpawn) {
        if (leavingSpawn && plugin.getSpawnProtectionManager() != null) {
            plugin.getSpawnProtectionManager().clearAutomaticRtpPending(player.getUniqueId());
        }
    }

    private Location findSafeLocation(World world, Player teleportingPlayer) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Location spawn = world.getSpawnLocation();

        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            double angle = random.nextDouble(0, Math.PI * 2);
            int radius = random.nextInt(MIN_RADIUS, MAX_RADIUS + 1);
            int x = (int) Math.round(spawn.getX() + Math.cos(angle) * radius);
            int z = (int) Math.round(spawn.getZ() + Math.sin(angle) * radius);

            Location borderCheck = new Location(world, x + 0.5, world.getMinHeight() + 1, z + 0.5);
            if (!world.getWorldBorder().isInside(borderCheck)) {
                continue;
            }

            Block ground = world.getHighestBlockAt(x, z);
            Block feet = ground.getRelative(0, 1, 0);
            Block head = ground.getRelative(0, 2, 0);
            Material groundType = ground.getType();

            if (!groundType.isSolid()
                    || ground.isLiquid()
                    || groundType.name().endsWith("_LEAVES")
                    || groundType == Material.MAGMA_BLOCK
                    || groundType == Material.CACTUS
                    || groundType == Material.CAMPFIRE
                    || groundType == Material.SOUL_CAMPFIRE
                    || !feet.isPassable()
                    || !head.isPassable()
                    || feet.isLiquid()
                    || head.isLiquid()) {
                continue;
            }

            Location result = new Location(
                    world, x + 0.5, ground.getY() + 1.0, z + 0.5
            );

            boolean crowded = false;
            for (Player nearby : world.getPlayers()) {
                if (nearby.equals(teleportingPlayer)) {
                    continue;
                }
                if (nearby.getLocation().distanceSquared(result)
                        < PLAYER_CLEARANCE * PLAYER_CLEARANCE) {
                    crowded = true;
                    break;
                }
            }

            if (crowded) {
                continue;
            }

            result.setYaw(random.nextFloat() * 360.0f);
            result.setPitch(0.0f);
            return result;
        }

        return null;
    }
}
