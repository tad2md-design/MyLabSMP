
package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.projectiles.ProjectileSource;

public class SpawnProtectionManager implements Listener, CommandExecutor {

    private final MyLabSMP plugin;

    private final String WORLD = "world";

    private final double SPAWN_X = 21.2;
    private final double SPAWN_Y = 69;
    private final double SPAWN_Z = -55.5;

    private final int MIN_X = 16;
    private final int MAX_X = 26;
    private final int MIN_Y = 68;
    private final int MAX_Y = 96;
    private final int MIN_Z = -63;
    private final int MAX_Z = -53;

    public SpawnProtectionManager(MyLabSMP plugin) {
        this.plugin = plugin;

        Bukkit.getPluginManager().registerEvents(this, plugin);

        World world = Bukkit.getWorld(WORLD);

        if (world != null) {
            world.setSpawnLocation(
                    new Location(world, SPAWN_X, SPAWN_Y, SPAWN_Z)
            );
        } else {
            plugin.getLogger().warning("World 'world' was not found!");
        }
    }

    private boolean isProtected(Location location) {
        if (location == null || location.getWorld() == null) {
            return false;
        }

        if (!location.getWorld().getName().equalsIgnoreCase(WORLD)) {
            return false;
        }

        int x = location.getBlockX();
        int y = location.getBlockY();
        int z = location.getBlockZ();

        return x >= MIN_X && x <= MAX_X
                && y >= MIN_Y && y <= MAX_Y
                && z >= MIN_Z && z <= MAX_Z;
    }

    // BLOCK BREAK PROTECTION
    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        if (isProtected(event.getBlock().getLocation())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(
                    ChatColor.RED + "You cannot break blocks at spawn!"
            );
        }
    }

    // BLOCK PLACE PROTECTION
    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        if (isProtected(event.getBlock().getLocation())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(
                    ChatColor.RED + "You cannot place blocks at spawn!"
            );
        }
    }

    // EXPLOSION PROTECTION
    @EventHandler
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(
                block -> isProtected(block.getLocation())
        );
    }

    @EventHandler
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(
                block -> isProtected(block.getLocation())
        );
    }

    // FIRE PROTECTION
    @EventHandler
    public void onBlockBurn(BlockBurnEvent event) {
        if (isProtected(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBlockIgnite(BlockIgniteEvent event) {
        if (isProtected(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    // BUCKET PROTECTION
    @EventHandler
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        Block target = event.getBlock().getRelative(event.getBlockFace());

        if (isProtected(target.getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBucketFill(PlayerBucketFillEvent event) {
        if (isProtected(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    // COMPLETE PLAYER DAMAGE PROTECTION
    @EventHandler
    public void onPlayerDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        if (isProtected(player.getLocation())) {
            event.setCancelled(true);
        }
    }

    // NO PVP AT SPAWN
    @EventHandler
    public void onPlayerDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }

        Player attacker = null;

        if (event.getDamager() instanceof Player player) {
            attacker = player;
        } else if (event.getDamager() instanceof Projectile projectile) {
            ProjectileSource shooter = projectile.getShooter();

            if (shooter instanceof Player player) {
                attacker = player;
            }
        }

        if (attacker != null &&
                (isProtected(victim.getLocation())
                || isProtected(attacker.getLocation()))) {

            event.setCancelled(true);

            attacker.sendMessage(
                    ChatColor.RED + "PvP is disabled at spawn!"
            );
        }
    }

    // RESPAWN AT SPAWN
    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();

        if (player.getBedSpawnLocation() == null) {
            World world = Bukkit.getWorld(WORLD);

            if (world != null) {
                event.setRespawnLocation(
                        new Location(world, SPAWN_X, SPAWN_Y, SPAWN_Z)
                );
            }
        }
    }

    // /spawn COMMAND
    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }

        World world = Bukkit.getWorld(WORLD);

        if (world == null) {
            player.sendMessage(
                    ChatColor.RED + "Spawn world not found!"
            );
            return true;
        }

        player.teleport(
                new Location(world, SPAWN_X, SPAWN_Y, SPAWN_Z)
        );

        player.sendMessage(
                ChatColor.GREEN + "Teleported to spawn!"
        );

        return true;
    }
}
