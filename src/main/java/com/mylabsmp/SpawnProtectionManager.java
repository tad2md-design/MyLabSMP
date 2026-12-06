
package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.projectiles.ProjectileSource;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class SpawnProtectionManager implements Listener, CommandExecutor {

    private final MyLabSMP plugin;
    private final String WORLD = "world";

    private final double SPAWN_X = 21.2;
    private final double SPAWN_Y = 69;
    private final double SPAWN_Z = -55.5;

    // Přesná oblast spawnu
    private final int MIN_X = 16;
    private final int MAX_X = 26;
    private final int MIN_Y = 68;
    private final int MAX_Y = 106;
    private final int MIN_Z = -63;
    private final int MAX_Z = -53;

    // Hráči, kteří už spawn opustili
    private final Set<UUID> leftSpawn = new HashSet<>();

    // Povolené teleporty příkazem /spawn
    private final Set<UUID> allowedTeleport = new HashSet<>();

    public SpawnProtectionManager(MyLabSMP plugin) {
        this.plugin = plugin;

        Bukkit.getPluginManager().registerEvents(this, plugin);

        for (String id : plugin.getConfig().getStringList("spawn-left")) {
            try {
                leftSpawn.add(UUID.fromString(id));
            } catch (IllegalArgumentException ignored) {
            }
        }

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

    private void saveLeftSpawn() {
        plugin.getConfig().set(
                "spawn-left",
                leftSpawn.stream().map(UUID::toString).toList()
        );
        plugin.saveConfig();
    }

    // Hráč může spawn opustit, ale nemůže se vrátit pěšky
    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        if (event.getTo() == null) return;

        Player player = event.getPlayer();

        if (allowedTeleport.contains(player.getUniqueId())) {
            allowedTeleport.remove(player.getUniqueId());
            return;
        }

        if (event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return;
        }

        boolean fromSpawn = isProtected(event.getFrom());
        boolean toSpawn = isProtected(event.getTo());

        if (fromSpawn && !toSpawn) {
            leftSpawn.add(player.getUniqueId());
            saveLeftSpawn();
        }

        if (!fromSpawn && toSpawn
                && leftSpawn.contains(player.getUniqueId())) {
            event.setCancelled(true);
            player.sendMessage(
                    ChatColor.RED + "You must use /spawn to return!"
            );
        }
    }

    // Zákaz vstupu mobů do spawnu, i shora
    @EventHandler
    public void onMobMove(EntityMoveEvent event) {
        Entity entity = event.getEntity();

        if (!(entity instanceof Mob)) return;

        // Naši pojmenovaní obchodníci mohou zůstat na spawnu
        if (entity.customName() != null
                && entity instanceof org.bukkit.entity.Villager) {
            return;
        }

        if (isProtected(event.getTo())) {
            event.setCancelled(true);
        }
    }

    // Mobové se na spawnu nemohou nově spawnovat
    @EventHandler
    public void onMobSpawn(EntitySpawnEvent event) {
        if (!(event.getEntity() instanceof Mob)) return;

        if (isProtected(event.getLocation())
                && !(event.getEntity() instanceof org.bukkit.entity.Villager
                && event.getEntity().customName() != null)) {
            event.setCancelled(true);
        }
    }

    // Zákaz ničení a pokládání bloků
    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        if (isProtected(event.getBlock().getLocation())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(
                    ChatColor.RED + "You cannot break blocks at spawn!"
            );
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        if (isProtected(event.getBlock().getLocation())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(
                    ChatColor.RED + "You cannot place blocks at spawn!"
            );
        }
    }

    // Ochrana proti výbuchům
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

    // Ochrana proti ohni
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

    // Ochrana proti kýblům
    @EventHandler
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        if (isProtected(event.getBlock().getRelative(event.getBlockFace()).getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBucketFill(PlayerBucketFillEvent event) {
        if (isProtected(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    // Hráči nedostávají damage
    @EventHandler
    public void onPlayerDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player
                && isProtected(player.getLocation())) {
            event.setCancelled(true);
        }
    }

    // Žádný knockback na spawnu
    @EventHandler
    public void onPlayerVelocity(PlayerVelocityEvent event) {
        if (isProtected(event.getPlayer().getLocation())) {
            event.setCancelled(true);
        }
    }

    // Žádné PvP
    @EventHandler
    public void onPlayerDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;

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
        }
    }

    // Respawn hráče
    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        if (event.getPlayer().getBedSpawnLocation() == null) {
            World world = Bukkit.getWorld(WORLD);

            if (world != null) {
                event.setRespawnLocation(
                        new Location(world, SPAWN_X, SPAWN_Y, SPAWN_Z)
                );
                leftSpawn.remove(event.getPlayer().getUniqueId());
                saveLeftSpawn();
            }
        }
    }

    // /spawn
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
            player.sendMessage(ChatColor.RED + "Spawn world not found!");
            return true;
        }

        allowedTeleport.add(player.getUniqueId());

        leftSpawn.remove(player.getUniqueId());
        saveLeftSpawn();

        player.teleport(
                new Location(world, SPAWN_X, SPAWN_Y, SPAWN_Z)
        );

        player.sendMessage(
                ChatColor.GREEN + "Teleported to spawn!"
        );

        return true;
    }
}
