
package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerVelocityEvent;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.projectiles.ProjectileSource;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class SpawnProtectionManager implements Listener, CommandExecutor {

    private final MyLabSMP plugin;

    private final String WORLD = "world";

    private final double SPAWN_X = 21.2;
    private final double SPAWN_Y = 69;
    private final double SPAWN_Z = -55.5;

    private final int MIN_X = 16;
    private final int MAX_X = 26;
    private final int MIN_Y = 68;
    private final int MAX_Y = 106;
    private final int MIN_Z = -63;
    private final int MAX_Z = -53;

    // Hráči, kteří už opustili spawn
    private final Set<UUID> leftSpawn = new HashSet<>();

    // Hráči, kterým už byla zobrazena zpráva o bariéře
    private final Set<UUID> blockedMessageSent = new HashSet<>();
    private final Set<UUID> automaticRtpPending = new HashSet<>();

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

            Bukkit.getScheduler().runTaskTimer(
                    plugin,
                    () -> removeMobsFromSpawn(world),
                    10L,
                    10L
            );
        } else {
            plugin.getLogger().warning("World 'world' was not found!");
        }
    }

    public void clearAutomaticRtpPending(UUID playerId) {
        automaticRtpPending.remove(playerId);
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
                new ArrayList<>(leftSpawn.stream()
                        .map(UUID::toString)
                        .toList())
        );

        plugin.saveConfig();
    }

    // Moby nesmí zůstat uvnitř spawnu
    private void removeMobsFromSpawn(World world) {
        for (Mob mob : world.getEntitiesByClass(Mob.class)) {

            if (mob instanceof Villager && mob.getCustomName() != null) {
                continue;
            }

            Location location = mob.getLocation();

            if (!isProtected(location)) {
                continue;
            }

            double left = location.getX() - MIN_X;
            double right = MAX_X + 1 - location.getX();
            double north = location.getZ() - MIN_Z;
            double south = MAX_Z + 1 - location.getZ();

            double nearest = Math.min(
                    Math.min(left, right),
                    Math.min(north, south)
            );

            Location outside = location.clone();

            if (nearest == left) {
                outside.setX(MIN_X - 1.5);
            } else if (nearest == right) {
                outside.setX(MAX_X + 1.5);
            } else if (nearest == north) {
                outside.setZ(MIN_Z - 1.5);
            } else {
                outside.setZ(MAX_Z + 1.5);
            }

            mob.teleport(outside);
        }
    }

    // Jednosměrný vstup na spawn – chová se jako bariéra
    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        if (event.getTo() == null) return;

        Player player = event.getPlayer();

        if (event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return;
        }

        boolean fromSpawn = isProtected(event.getFrom());
        boolean toSpawn = isProtected(event.getTo());

        // Hráč opustil spawn
        if (fromSpawn && !toSpawn) {
            if (leftSpawn.add(player.getUniqueId())) {
                saveLeftSpawn();
            }

            // After leaving the protected spawn, move the player away from spawn
            // so waiting players cannot attack them just outside the border.
            if (automaticRtpPending.add(player.getUniqueId())) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (player.isOnline() && !isProtected(player.getLocation())) {
                        plugin.getRandomTeleportManager().teleportRandom(player, true);
                    } else {
                        automaticRtpPending.remove(player.getUniqueId());
                    }
                });
            }
        }

        // Hráč se pokouší vrátit bez /spawn
        if (!fromSpawn && toSpawn
                && leftSpawn.contains(player.getUniqueId())) {

            // Zastavíme hráče na místě jako u bariéry
            event.setTo(event.getFrom());

            // Zpráva se zobrazí pouze jednou
            if (blockedMessageSent.add(player.getUniqueId())) {
                player.sendMessage(
                        ChatColor.RED + "Use /spawn to return!"
                );
            }
        }
    }

    // Zákaz spawnování mobů uvnitř oblasti
    @EventHandler
    public void onMobSpawn(EntitySpawnEvent event) {
        if (event.getEntity() instanceof Mob
                && isProtected(event.getLocation())) {

            if (event.getEntity() instanceof Villager
                    && event.getEntity().getCustomName() != null) {
                return;
            }

            event.setCancelled(true);
        }
    }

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

        if (isProtected(event.getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(
                block -> isProtected(block.getLocation())
        );
    }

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

    // Hráči nedostávají žádné poškození
    @EventHandler
    public void onPlayerDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player
                && isProtected(player.getLocation())) {
            event.setCancelled(true);
        }
    }

    // Žádný knockback
    @EventHandler
    public void onPlayerVelocity(PlayerVelocityEvent event) {
        if (isProtected(event.getPlayer().getLocation())) {
            event.setCancelled(true);
        }
    }

    // Zákaz PvP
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

        if (attacker != null
                && (isProtected(victim.getLocation())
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
                blockedMessageSent.remove(event.getPlayer().getUniqueId());
                saveLeftSpawn();
            }
        }
    }

    // Příkaz /spawn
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

        leftSpawn.remove(player.getUniqueId());
        blockedMessageSent.remove(player.getUniqueId());
        automaticRtpPending.remove(player.getUniqueId());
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
