
package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Color;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.Particle;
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
import org.bukkit.event.player.PlayerQuitEvent;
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

    private final double SPAWN_X = -128.5;
    private final double SPAWN_Y = 71.0;
    private final double SPAWN_Z = -0.5;

    private final int MIN_X = -136;
    private final int MAX_X = -122;
    private final int MIN_Y = 70;
    private final int MAX_Y = 74;
    private final int MIN_Z = -4;
    private final int MAX_Z = 9;

    private static final int SHOP_MIN_X = -126, SHOP_MAX_X = -125;
    private static final int RTP_MIN_X = -133, RTP_MAX_X = -132;
    private static final int PORTAL_MIN_Y = 71, PORTAL_MAX_Y = 73, PORTAL_Z = 6;
    private final Set<UUID> insideShopPortal = new HashSet<>();
    private final Set<UUID> insideRtpPortal = new HashSet<>();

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
            createPortalLabels(world);
            Bukkit.getScheduler().runTaskTimer(plugin, () -> spawnPortalEffects(world), 5L, 5L);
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

    private boolean isInsidePortal(Location location, int minX, int maxX) {
        if (location == null || location.getWorld() == null
                || !location.getWorld().getName().equalsIgnoreCase(WORLD)) return false;
        int x = location.getBlockX(), y = location.getBlockY(), z = location.getBlockZ();
        return x >= minX && x <= maxX && y >= PORTAL_MIN_Y && y <= PORTAL_MAX_Y && z == PORTAL_Z;
    }

    private void createPortalLabels(World world) {
        createPortalLabel(world, "mylabsmp_shop_portal_label", -125.0, "§6§lSHOP");
        createPortalLabel(world, "mylabsmp_rtp_portal_label", -132.0, "§b§lRTP");
    }

    // Viditelné částicové efekty uvnitř obou portálových otvorů.
    private void spawnPortalEffects(World world) {
        for (int x = SHOP_MIN_X; x <= SHOP_MAX_X; x++) {
            for (int y = PORTAL_MIN_Y; y <= PORTAL_MAX_Y; y++) {
                Location point = new Location(world, x + 0.5, y + 0.5, PORTAL_Z + 0.5);
                world.spawnParticle(Particle.FLAME, point, 5, 0.12, 0.28, 0.025, 0.005);
                world.spawnParticle(Particle.END_ROD, point, 1, 0.10, 0.22, 0.02, 0.005);
            }
        }
        for (int x = RTP_MIN_X; x <= RTP_MAX_X; x++) {
            for (int y = PORTAL_MIN_Y; y <= PORTAL_MAX_Y; y++) {
                Location point = new Location(world, x + 0.5, y + 0.5, PORTAL_Z + 0.5);
                world.spawnParticle(Particle.PORTAL, point, 12, 0.18, 0.30, 0.025, 0.08);
                world.spawnParticle(Particle.END_ROD, point, 1, 0.10, 0.22, 0.02, 0.005);
            }
        }
    }

    private void createPortalLabel(World world, String tag, double x, String text) {
        // Přesný střed dvoublokového portálu; ponecháme vždy jen jeden hologram.
        Location loc = new Location(world, x, 74.15, 6.5);
        TextDisplay keep = null;

        for (TextDisplay existing : world.getEntitiesByClass(TextDisplay.class)) {
            if (!existing.getScoreboardTags().contains(tag)) {
                continue;
            }

            if (keep == null) {
                keep = existing;
            } else {
                // Odstraň všechny starší duplicitní kopie stejného nápisu.
                existing.remove();
            }
        }

        if (keep != null) {
            keep.teleport(loc);
            keep.setText(text);
            keep.setBillboard(Display.Billboard.CENTER);
            keep.setAlignment(TextDisplay.TextAlignment.CENTER);
            keep.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            keep.setSeeThrough(true);
            keep.setShadowed(true);
            keep.setLineWidth(200);
            return;
        }

        world.spawn(loc, TextDisplay.class, display -> {
            display.setText(text);
            display.setBillboard(Display.Billboard.CENTER);
            display.setAlignment(TextDisplay.TextAlignment.CENTER);
            display.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            display.setSeeThrough(true);
            display.setShadowed(true);
            display.setLineWidth(200);
            display.addScoreboardTag(tag);
        });
    }

    // Vstup do oblasti portálu otevře odpovídající funkci.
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

        UUID playerId = player.getUniqueId();
        boolean fromShop = isInsidePortal(event.getFrom(), SHOP_MIN_X, SHOP_MAX_X);
        boolean toShop = isInsidePortal(event.getTo(), SHOP_MIN_X, SHOP_MAX_X);
        boolean fromRtp = isInsidePortal(event.getFrom(), RTP_MIN_X, RTP_MAX_X);
        boolean toRtp = isInsidePortal(event.getTo(), RTP_MIN_X, RTP_MAX_X);
        if (!toShop) insideShopPortal.remove(playerId);
        if (!toRtp) insideRtpPortal.remove(playerId);
        if (toShop && !fromShop && insideShopPortal.add(playerId) && plugin.getShopGUI() != null) {
            plugin.getShopGUI().open(player);
        }
        if (toRtp && !fromRtp && insideRtpPortal.add(playerId) && plugin.getRandomTeleportManager() != null) {
            plugin.getRandomTeleportManager().teleportRandom(player, false);
        }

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

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        insideShopPortal.remove(id);
        insideRtpPortal.remove(id);
        blockedMessageSent.remove(id);
        automaticRtpPending.remove(id);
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
