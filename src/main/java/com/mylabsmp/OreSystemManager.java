package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class OreSystemManager implements Listener {
    private static final long REGEN_TICKS = 20L * 60L * 5L;
    private static final long ROBOT_COOLDOWN_MS = 3000L;
    private static final double ROBOT_RANGE_SQUARED = 100.0;

    private final MyLabSMP plugin;
    private final NamespacedKey generatorItemKey;
    private final NamespacedKey generatorOreKey;
    private final NamespacedKey robotItemKey;
    private final NamespacedKey robotEntityKey;
    private final NamespacedKey robotOwnerKey;
    private final Map<String, String> generators = new HashMap<>();
    private final Map<UUID, UUID> robots = new HashMap<>();
    private final Map<UUID, Long> robotCooldowns = new HashMap<>();
    private final Map<String, Long> generatorCooldowns = new HashMap<>();
    private final Map<String, Long> pendingRestore = new HashMap<>();
    private boolean pendingRestoreDirty;
    private BukkitTask restoreTask;
    private BukkitTask robotTask;

    public OreSystemManager(MyLabSMP plugin) {
        this.plugin = plugin;
        generatorItemKey = new NamespacedKey(plugin, "ore_generator_item");
        generatorOreKey = new NamespacedKey(plugin, "ore_generator_type");
        robotItemKey = new NamespacedKey(plugin, "ore_robot_item");
        robotEntityKey = new NamespacedKey(plugin, "ore_robot_entity");
        robotOwnerKey = new NamespacedKey(plugin, "ore_robot_owner");
        loadGenerators();
        loadPendingRestores();
        Bukkit.getPluginManager().registerEvents(this, plugin);
        startRestoreTask();
        startRobotTask();
    }

    public ItemStack createRobotItem() {
        ItemStack item = new ItemStack(Material.BLUE_DYE);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.AQUA + "Mini Ore Robot");
            meta.setLore(List.of(ChatColor.GRAY + "Right-click to summon your robot.",
                    ChatColor.GRAY + "Place it near an Ore Generator.",
                    ChatColor.YELLOW + "It mines one ore when you left-click a generator."));
            meta.getPersistentDataContainer().set(robotItemKey, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
        }
        return item;
    }

    public ItemStack createGeneratorItem(String ore) {
        Material oreMaterial = getOreMaterial(ore);
        if (oreMaterial == null) return null;
        Material display = switch (ore.toUpperCase()) {
            case "COAL_ORE" -> Material.COAL_BLOCK;
            case "IRON_ORE" -> Material.IRON_BLOCK;
            case "GOLD_ORE" -> Material.GOLD_BLOCK;
            case "DIAMOND_ORE" -> Material.DIAMOND_BLOCK;
            case "EMERALD_ORE" -> Material.EMERALD_BLOCK;
            case "ANCIENT_DEBRIS" -> Material.NETHERITE_BLOCK;
            case "NETHER_QUARTZ_ORE" -> Material.QUARTZ_BLOCK;
            case "NETHER_GOLD_ORE" -> Material.GOLD_BLOCK;
            default -> Material.LAPIS_BLOCK;
        };
        ItemStack item = new ItemStack(display);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String nice = ore.toLowerCase().replace('_', ' ');
            meta.setDisplayName(ChatColor.AQUA + nice.substring(0, 1).toUpperCase()
                    + nice.substring(1) + " Generator");
            meta.setLore(List.of(ChatColor.GRAY + "Place this generator.",
                    ChatColor.YELLOW + "Your Mini Ore Robot can mine it."));
            meta.getPersistentDataContainer().set(generatorItemKey, PersistentDataType.BYTE, (byte) 1);
            meta.getPersistentDataContainer().set(generatorOreKey, PersistentDataType.STRING, ore.toUpperCase());
            item.setItemMeta(meta);
        }
        return item;
    }

    private Material getOreMaterial(String ore) {
        try {
            Material material = Material.valueOf(ore.toUpperCase());
            return material.isItem() ? material : null;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private boolean isGeneratorItem(ItemStack item) {
        return item != null && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer()
                .has(generatorItemKey, PersistentDataType.BYTE);
    }

    private String locationKey(Location location) {
        return location.getWorld().getName() + "," + location.getBlockX()
                + "," + location.getBlockY() + "," + location.getBlockZ();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGeneratorPlace(BlockPlaceEvent event) {
        ItemStack item = event.getItemInHand();
        if (!isGeneratorItem(item)) return;
        String ore = item.getItemMeta().getPersistentDataContainer()
                .get(generatorOreKey, PersistentDataType.STRING);
        if (ore == null || getOreMaterial(ore) == null) return;
        String key = locationKey(event.getBlockPlaced().getLocation());
        generators.put(key, ore);
        plugin.getConfig().set("ore-generators." + key, ore);
        plugin.saveConfig();
        event.getPlayer().sendMessage(ChatColor.GREEN + "Ore Generator placed: "
                + ChatColor.AQUA + ore.toLowerCase().replace('_', ' '));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onGeneratorBreak(BlockBreakEvent event) {
        String key = locationKey(event.getBlock().getLocation());
        if (!generators.containsKey(key)) return;
        String ore = generators.remove(key);
        event.setDropItems(false);
        ItemStack generatorItem = createGeneratorItem(ore);
        if (generatorItem != null) {
            event.getBlock().getWorld().dropItemNaturally(
                    event.getBlock().getLocation(), generatorItem);
        }
        plugin.getConfig().set("ore-generators." + key, null);
        plugin.saveConfig();
    }

    @EventHandler
    public void onRobotSummon(PlayerInteractEvent event) {
        if (event.getHand() == null || event.getHand().name().equals("OFF_HAND")) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()
                || !item.getItemMeta().getPersistentDataContainer()
                .has(robotItemKey, PersistentDataType.BYTE)) return;

        event.setCancelled(true);
        Player player = event.getPlayer();
        removeRobot(player.getUniqueId());
        Location spawn = player.getLocation().clone().add(0, 0, 0);
        ArmorStand robot = player.getWorld().spawn(spawn, ArmorStand.class, stand -> {
            stand.setSmall(true);
            stand.setArms(true);
            stand.setBasePlate(false);
            stand.setPersistent(true);
            stand.setCustomName(ChatColor.AQUA + player.getName() + "'s Ore Bot");
            stand.setCustomNameVisible(true);
            stand.getPersistentDataContainer().set(robotEntityKey, PersistentDataType.BYTE, (byte) 1);
            stand.getPersistentDataContainer().set(robotOwnerKey, PersistentDataType.STRING,
                    player.getUniqueId().toString());
            ItemStack blueHelmet = dyedLeather(Material.LEATHER_HELMET, Color.fromRGB(35, 145, 255));
            ItemStack blueChest = dyedLeather(Material.LEATHER_CHESTPLATE, Color.fromRGB(25, 105, 230));
            stand.getEquipment().setHelmet(blueHelmet);
            stand.getEquipment().setChestplate(blueChest);
            stand.getEquipment().setLeggings(dyedLeather(Material.LEATHER_LEGGINGS, Color.fromRGB(20, 85, 190)));
            stand.getEquipment().setBoots(dyedLeather(Material.LEATHER_BOOTS, Color.fromRGB(15, 65, 155)));
        });
        robots.put(player.getUniqueId(), robot.getUniqueId());
        player.sendMessage(ChatColor.AQUA + "Your Mini Ore Robot is ready!");
    }

    private ItemStack dyedLeather(Material material, Color color) {
        ItemStack item = new ItemStack(material);
        ItemMeta raw = item.getItemMeta();
        if (raw instanceof LeatherArmorMeta meta) {
            meta.setColor(color);
            item.setItemMeta(meta);
        }
        return item;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onGeneratorClick(PlayerInteractEvent event) {
        if (event.getHand() == null || event.getHand().name().equals("OFF_HAND")
                || event.getAction() != Action.LEFT_CLICK_BLOCK || event.getClickedBlock() == null) return;
        Player player = event.getPlayer();
        String key = locationKey(event.getClickedBlock().getLocation());
        String ore = generators.get(key);
        if (ore == null) return;
        event.setCancelled(true);

        long now = System.currentTimeMillis();
        long generatorDelay = generatorDelayMillis(ore);
        Long generatorLast = generatorCooldowns.get(key);
        if (generatorLast != null && now - generatorLast < generatorDelay) {
            long secondsLeft = Math.max(1L, (generatorDelay - (now - generatorLast) + 999L) / 1000L);
            player.sendActionBar(net.kyori.adventure.text.Component.text(
                    "Generator se obnoví za " + secondsLeft + " s",
                    net.kyori.adventure.text.format.NamedTextColor.YELLOW));
            return;
        }
        Long last = robotCooldowns.get(player.getUniqueId());
        if (last != null && now - last < ROBOT_COOLDOWN_MS) return;

        UUID robotId = robots.get(player.getUniqueId());
        Entity robot = robotId == null ? null : Bukkit.getEntity(robotId);
        if (!(robot instanceof ArmorStand stand) || !stand.isValid()
                || !stand.getPersistentDataContainer().has(robotEntityKey, PersistentDataType.BYTE)
                || !stand.getWorld().equals(event.getClickedBlock().getWorld())
                || stand.getLocation().distanceSquared(event.getClickedBlock().getLocation().add(0.5, 0.5, 0.5))
                > ROBOT_RANGE_SQUARED) {
            player.sendMessage(ChatColor.RED + "Your Mini Ore Robot must be nearby (within 10 blocks).");
            return;
        }

        Material drop = switch (ore) {
            case "COAL_ORE", "DEEPSLATE_COAL_ORE" -> Material.COAL;
            case "IRON_ORE", "DEEPSLATE_IRON_ORE" -> Material.RAW_IRON;
            case "GOLD_ORE", "DEEPSLATE_GOLD_ORE", "NETHER_GOLD_ORE" -> Material.RAW_GOLD;
            case "DIAMOND_ORE", "DEEPSLATE_DIAMOND_ORE" -> Material.DIAMOND;
            case "NETHER_QUARTZ_ORE" -> Material.QUARTZ;
            case "EMERALD_ORE", "DEEPSLATE_EMERALD_ORE" -> Material.EMERALD;
            case "ANCIENT_DEBRIS" -> Material.ANCIENT_DEBRIS;
            default -> getOreMaterial(ore);
        };
        if (drop == null) return;
        ItemStack mined = new ItemStack(drop);
        Map<Integer, ItemStack> leftovers = player.getInventory().addItem(mined);
        leftovers.values().forEach(leftover -> player.getWorld().dropItemNaturally(
                player.getLocation(), leftover));
        robotCooldowns.put(player.getUniqueId(), now);
        generatorCooldowns.put(key, now);
        player.sendMessage(ChatColor.GREEN + "Mini Ore Robot mined "
                + ChatColor.AQUA + ore.toLowerCase().replace('_', ' ') + ChatColor.GREEN + "!");
    }

    private long generatorDelayMillis(String ore) {
        return switch (ore) {
            case "COAL_ORE", "DEEPSLATE_COAL_ORE" -> 5_000L;
            case "IRON_ORE", "DEEPSLATE_IRON_ORE" -> 10_000L;
            case "GOLD_ORE", "DEEPSLATE_GOLD_ORE" -> 15_000L;
            case "NETHER_GOLD_ORE" -> 20_000L;
            case "DIAMOND_ORE", "DEEPSLATE_DIAMOND_ORE" -> 30_000L;
            case "EMERALD_ORE", "DEEPSLATE_EMERALD_ORE" -> 40_000L;
            case "NETHER_QUARTZ_ORE" -> 45_000L;
            case "ANCIENT_DEBRIS" -> 60_000L;
            default -> 30_000L;
        };
    }

    private void removeRobot(UUID owner) {
        UUID id = robots.remove(owner);
        if (id == null) return;
        Entity entity = Bukkit.getEntity(id);
        if (entity != null) entity.remove();
    }

    private void startRobotTask() {
        robotTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            java.util.Iterator<Map.Entry<UUID, UUID>> iterator = robots.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<UUID, UUID> entry = iterator.next();
                Player owner = Bukkit.getPlayer(entry.getKey());
                Entity entity = Bukkit.getEntity(entry.getValue());
                if (owner == null || !owner.isOnline() || !(entity instanceof ArmorStand stand)
                        || !stand.isValid()) {
                    if (entity != null) entity.remove();
                    iterator.remove();
                    continue;
                }
                Location target = owner.getLocation().clone().subtract(
                        owner.getLocation().getDirection().multiply(1.25));
                target.setY(owner.getLocation().getY());
                if (stand.getWorld().equals(owner.getWorld())
                        && stand.getLocation().distanceSquared(target) > 2.25) {
                    stand.teleport(target);
                }
            }
        }, 20L, 20L);
    }

    @EventHandler
    public void onEndPortal(PlayerPortalEvent event) {
        if (event.getTo() == null || event.getTo().getWorld() == null
                || event.getTo().getWorld().getEnvironment() != World.Environment.THE_END) {
            return;
        }
        if (!plugin.getConfig().getBoolean("end-unlocked", false)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(ChatColor.RED + "The End is currently locked. It will open later!");
        }
    }

    private void loadGenerators() {
        if (!plugin.getConfig().isConfigurationSection("ore-generators")) return;
        for (String key : plugin.getConfig().getConfigurationSection("ore-generators").getKeys(false)) {
            String ore = plugin.getConfig().getString("ore-generators." + key);
            if (ore != null && getOreMaterial(ore) != null) generators.put(key, ore);
        }
    }

    private void loadPendingRestores() {
        if (!plugin.getConfig().isConfigurationSection("ore-regeneration")) return;
        for (String key : plugin.getConfig().getConfigurationSection("ore-regeneration").getKeys(false)) {
            long due = plugin.getConfig().getLong("ore-regeneration." + key + ".due");
            String data = plugin.getConfig().getString("ore-regeneration." + key + ".data");
            if (data != null) pendingRestore.put(key, due);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onNaturalOreBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        World world = block.getWorld();
        if (world.getEnvironment() == World.Environment.THE_END) return;
        String worldName = world.getName().toLowerCase();
        if (!worldName.equals("world") && !worldName.equals("world_nether")
                && world.getEnvironment() != World.Environment.NETHER) return;
        if (!isRegeneratingOre(block.getType())) return;

        String key = locationKey(block.getLocation());
        String blockData = block.getBlockData().getAsString();
        long due = System.currentTimeMillis() + 5L * 60L * 1000L;
        plugin.getConfig().set("ore-regeneration." + key + ".data", blockData);
        plugin.getConfig().set("ore-regeneration." + key + ".due", due);
        pendingRestore.put(key, due);
        pendingRestoreDirty = true;
    }

    private boolean isRegeneratingOre(Material material) {
        String name = material.name();
        return name.endsWith("_ORE") || material == Material.ANCIENT_DEBRIS;
    }

    private void startRestoreTask() {
        restoreTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            long now = System.currentTimeMillis();
            Set<String> completed = new HashSet<>();
            for (Map.Entry<String, Long> entry : pendingRestore.entrySet()) {
                if (entry.getValue() > now) continue;
                String[] parts = entry.getKey().split(",", 4);
                if (parts.length != 4) {
                    completed.add(entry.getKey());
                    continue;
                }
                World world = Bukkit.getWorld(parts[0]);
                if (world == null) continue;
                int x, y, z;
                try {
                    x = Integer.parseInt(parts[1]);
                    y = Integer.parseInt(parts[2]);
                    z = Integer.parseInt(parts[3]);
                } catch (NumberFormatException exception) {
                    completed.add(entry.getKey());
                    continue;
                }
                if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
                Block block = world.getBlockAt(x, y, z);
                String path = "ore-regeneration." + entry.getKey() + ".data";
                String data = plugin.getConfig().getString(path);
                if (data != null && block.getType().isAir()) {
                    try {
                        block.setBlockData(Bukkit.createBlockData(data), false);
                    } catch (IllegalArgumentException exception) {
                        plugin.getLogger().warning("Could not restore ore at " + entry.getKey());
                    }
                }
                completed.add(entry.getKey());
            }
            if (!completed.isEmpty()) {
                for (String key : completed) {
                    pendingRestore.remove(key);
                    plugin.getConfig().set("ore-regeneration." + key, null);
                }
                pendingRestoreDirty = true;
            }
            if (pendingRestoreDirty) {
                plugin.saveConfig();
                pendingRestoreDirty = false;
            }
        }, 20L, 100L);
    }

    public void stop() {
        if (restoreTask != null) restoreTask.cancel();
        if (robotTask != null) robotTask.cancel();
        for (UUID owner : Set.copyOf(robots.keySet())) removeRobot(owner);
        plugin.getConfig().set("ore-generators", null);
        for (Map.Entry<String, String> entry : generators.entrySet()) {
            plugin.getConfig().set("ore-generators." + entry.getKey(), entry.getValue());
        }
        plugin.saveConfig();
    }
}