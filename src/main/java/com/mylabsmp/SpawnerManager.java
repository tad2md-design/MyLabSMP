
package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.entity.EntityType;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.Entity;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SpawnerManager implements Listener {

    private final MyLabSMP plugin;
    private final NamespacedKey spawnerKey;
    private final NamespacedKey spawnerLevelKey;

    private final Map<String, Double> spawnerIncomes = new HashMap<>();
    private final Map<String, PlacedSpawner> placedSpawners = new HashMap<>();

    private BukkitTask incomeTask;
    private long lastSave = 0;

    private static class PlacedSpawner {
        private final String mob;
        private final UUID owner;
        private final String world;
        private long level;
        private final int x, y, z;
        private long lastPaid;

        private PlacedSpawner(
                String mob, UUID owner, String world,
                int x, int y, int z, long lastPaid, long level) {
            this.mob = mob;
            this.owner = owner;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.lastPaid = lastPaid;
            this.level = Math.max(1L, level);
        }
    }

    public SpawnerManager(MyLabSMP plugin) {
        this.plugin = plugin;
        this.spawnerKey = new NamespacedKey(plugin, "money_spawner");
        this.spawnerLevelKey = new NamespacedKey(plugin, "money_spawner_level");

        loadMobIncomes();
        loadPlacedSpawners();
        payOfflineEarnings();

        Bukkit.getPluginManager().registerEvents(this, plugin);
        startIncomeTask();
    }

    private void loadMobIncomes() {
        // Hostile mobs
        add("Zombie", 0.5);
        add("Skeleton", 0.5);
        add("Creeper", 2);
        add("Spider", 0.5);
        add("Cave Spider", 0.05);
        add("Slime", 1);
        add("Witch", 1);
        add("Drowned", 0.5);
        add("Husk", 0.5);
        add("Stray", 0.5);
        add("Phantom", 1);
        add("Endermite", 1);
        add("Silverfish", 1);
        add("Blaze", 3);
        add("Ghast", 10);
        add("Magma Cube", 1);
        add("Wither Skeleton", 4);
        add("Piglin", 8);
        add("Piglin Brute", 1);
        add("Hoglin", 1);
        add("Zoglin", 1);
        add("Zombified Piglin", 1);
        add("Enderman", 10);
        add("Guardian", 20);
        add("Elder Guardian", 500);
        add("Shulker", 10);
        add("Evoker", 30);
        add("Vindicator", 30);
        add("Pillager", 5);
        add("Ravager", 10);
        add("Vex", 1);
        add("Warden", 1000);
        add("Breeze", 10);
        add("Bogged", 5);
        add("Creaking", 10);
        add("Ender Dragon", 2000);
        add("Wither", 500);

        // Newly added mobs
        add("Camel Husk", 10);
        add("Giant", 100);
        add("Illusioner", 30);
        add("Parched", 5);
        add("Sulfur Cube", 10);
        add("Zombie Nautilus", 10);

        // Animals
        add("Cow", 1);
        add("Pig", 1);
        add("Sheep", 1);
        add("Chicken", 0.5);
        add("Rabbit", 2);
        add("Wolf", 0.5);
        add("Fox", 2);
        add("Bee", 1);
        add("Goat", 3);
        add("Polar Bear", 10);
        add("Panda", 5);
        add("Horse", 5);
        add("Donkey", 10);
        add("Mule", 2);
        add("Llama", 5);
        add("Trader Llama", 10);
        add("Cat", 1);
        add("Ocelot", 2);
        add("Parrot", 3);
        add("Turtle", 15);
        add("Dolphin", 20);
        add("Squid", 1);
        add("Glow Squid", 5);
        add("Cod", 1);
        add("Salmon", 1);
        add("Pufferfish", 10);
        add("Tropical Fish", 1);
        add("Axolotl", 10);
        add("Frog", 5);
        add("Tadpole", 1);
        add("Bat", 1);
        add("Allay", 20);
        add("Armadillo", 3);
        add("Camel", 10);
        add("Sniffer", 40);
        add("Mooshroom", 50);
        add("Strider", 1);
        add("Villager", 5);
        add("Wandering Trader", 10);
        add("Iron Golem", 30);
        add("Snow Golem", 5);
        add("Copper Golem", 5);
        add("Happy Ghast", 5);
        add("Skeleton Horse", 10);
        add("Zombie Horse", 10);
        add("Zombie Villager", 10);

        // Water mobs
        add("Nautilus", 20);

        ConfigurationSection section =
                plugin.getConfig().getConfigurationSection("money-spawner-incomes");

        if (section != null) {
            for (String key : section.getKeys(false)) {
                if (spawnerIncomes.containsKey(key)) {
                    spawnerIncomes.put(key, section.getDouble(key));
                }
            }
        }
    }

    private void add(String mob, double income) {
        spawnerIncomes.put(mob, income);
    }

    public double getIncome(String mob) {
        return spawnerIncomes.getOrDefault(mob, 0.0);
    }

    public Map<String, Double> getAllIncomes() {
        return Map.copyOf(spawnerIncomes);
    }

    public ItemStack createSpawnerItem(String mob, int amount) {
        return createSpawnerItem(mob, amount, 1L);
    }

    public ItemStack createSpawnerItem(String mob, int amount, long level) {
        if (!spawnerIncomes.containsKey(mob) || amount < 1 || level < 1) {
            return null;
        }

        ItemStack item = new ItemStack(Material.SPAWNER, amount);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;

        double rate = getIncome(mob) * level;
        meta.setDisplayName(ChatColor.GOLD + mob + " Money Spawner " + ChatColor.YELLOW + "Level " + level);
        meta.setLore(java.util.List.of(
                ChatColor.GRAY + "Generates money automatically",
                ChatColor.GREEN + "$" + String.format(java.util.Locale.US, "%.2f", rate) + " per second",
                ChatColor.YELLOW + "Level: " + level,
                ChatColor.YELLOW + "Place to activate"
        ));
        meta.getPersistentDataContainer().set(spawnerKey, PersistentDataType.STRING, mob);
        meta.getPersistentDataContainer().set(spawnerLevelKey, PersistentDataType.LONG, level);
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onSpawnerPlace(BlockPlaceEvent event) {
        if (event.isCancelled()) return;
        ItemStack item = event.getItemInHand();
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;

        String mob = meta.getPersistentDataContainer().get(spawnerKey, PersistentDataType.STRING);
        if (mob == null || !spawnerIncomes.containsKey(mob)) return;

        long level = meta.getPersistentDataContainer().getOrDefault(
                spawnerLevelKey, PersistentDataType.LONG, 1L
        );
        // Set the actual mob shown inside the placed spawner cage.
        if (event.getBlockPlaced().getState() instanceof CreatureSpawner creatureSpawner) {
            try {
                EntityType entityType = EntityType.valueOf(
                        mob.toUpperCase(java.util.Locale.ROOT).replace(' ', '_')
                );
                creatureSpawner.setSpawnedType(entityType);
                creatureSpawner.update(true, false);
            } catch (IllegalArgumentException ignored) {
                plugin.getLogger().warning("Could not set spawner display mob for: " + mob);
            }
        }

        registerSpawner(event.getBlockPlaced().getLocation(), mob,
                event.getPlayer().getUniqueId(), Math.max(1L, level));

        event.getPlayer().sendMessage(ChatColor.GREEN + "You placed a "
                + mob + " Money Spawner (Level " + level + ")!");
    }

    // Shift + pravé kliknutí stejným typem spawneru na položený spawner = sloučení levelů.
    @EventHandler
    public void onSpawnerMerge(PlayerInteractEvent event) {
        if (event.isCancelled()) return;
        if (event.getHand() != EquipmentSlot.HAND
                || event.getAction() != Action.RIGHT_CLICK_BLOCK
                || !event.getPlayer().isSneaking()
                || event.getClickedBlock() == null
                || event.getClickedBlock().getType() != Material.SPAWNER) {
            return;
        }

        ItemStack held = event.getPlayer().getInventory().getItemInMainHand();
        ItemMeta meta = held.getItemMeta();
        if (meta == null) return;

        String heldMob = meta.getPersistentDataContainer().get(spawnerKey, PersistentDataType.STRING);
        if (heldMob == null || !spawnerIncomes.containsKey(heldMob)) return;

        String key = getKey(event.getClickedBlock().getLocation());
        PlacedSpawner placed = placedSpawners.get(key);
        if (placed == null) return;

        event.setCancelled(true);
        if (!placed.mob.equalsIgnoreCase(heldMob)) {
            event.getPlayer().sendMessage(ChatColor.RED
                    + "You can only merge the same type of spawner!");
            return;
        }

        long heldLevel = meta.getPersistentDataContainer().getOrDefault(
                spawnerLevelKey, PersistentDataType.LONG, 1L
        );
        if (heldLevel < 1) heldLevel = 1L;

        final long newLevel;
        try {
            newLevel = Math.addExact(placed.level, heldLevel);
        } catch (ArithmeticException overflow) {
            event.getPlayer().sendMessage(ChatColor.RED + "This spawner has reached the maximum supported level.");
            return;
        }

        // Vyplatíme dosavadní čas podle starého levelu, než změníme násobitel.
        long now = System.currentTimeMillis();
        double elapsedSeconds = Math.max(0L, now - placed.lastPaid) / 1000.0;
        if (elapsedSeconds > 0) {
            plugin.getEconomy().addMoney(placed.owner,
                    getIncome(placed.mob) * placed.level * elapsedSeconds);
        }

        placed.level = newLevel;
        placed.lastPaid = now;

        if (held.getAmount() > 1) {
            held.setAmount(held.getAmount() - 1);
        } else {
            event.getPlayer().getInventory().setItemInMainHand(null);
        }

        saveSpawners();
        event.getPlayer().sendMessage(ChatColor.GREEN + "Spawner merged! "
                + ChatColor.YELLOW + placed.mob + " Level " + newLevel
                + ChatColor.GREEN + " now earns "
                + ChatColor.YELLOW + "$" + String.format(java.util.Locale.US, "%.2f",
                getIncome(placed.mob) * newLevel) + "/s"
                + ChatColor.GREEN + ". The added spawner was consumed.");
    }

    @EventHandler
    public void onMobDeath(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();

        if (killer == null) {
            return;
        }

        String mob = event.getEntity().getType().name()
                .replace('_', ' ');

        String matchingMob = null;
        for (String availableMob : spawnerIncomes.keySet()) {
            if (availableMob.equalsIgnoreCase(mob)) {
                matchingMob = availableMob;
                break;
            }
        }

        if (matchingMob == null) {
            return;
        }

        ItemStack spawnerItem = createSpawnerItem(matchingMob, 1);
        if (spawnerItem == null) {
            return;
        }

        Entity entity = event.getEntity();
        entity.getWorld().dropItemNaturally(
                entity.getLocation(),
                spawnerItem
        );

        killer.sendMessage(
                ChatColor.GREEN + "You received a "
                + matchingMob + " Money Spawner!"
        );
    }

    @EventHandler
    public void onSpawnerBreak(BlockBreakEvent event) {
        // A claim may already have cancelled this break. Never drop or unregister
        // the spawner when protection denied the action.
        if (event.isCancelled()) return;
        Location location = event.getBlock().getLocation();
        String key = getKey(location);

        PlacedSpawner spawner = placedSpawners.get(key);
        if (spawner == null) return;

        Player player = event.getPlayer();

        event.setDropItems(false);
        event.setExpToDrop(0);

        ItemStack item = createSpawnerItem(spawner.mob, 1, spawner.level);
        if (item != null) {
            event.getBlock().getWorld().dropItemNaturally(location, item);
        }

        placedSpawners.remove(key);
        saveSpawners();

        if (!player.getUniqueId().equals(spawner.owner)) {
            String ownerName = Bukkit.getOfflinePlayer(spawner.owner).getName();
            if (ownerName == null) ownerName = "Unknown";

            Bukkit.broadcastMessage(
                    ChatColor.GOLD + "[My Lab SMP] "
                    + ChatColor.YELLOW + player.getName()
                    + " stole a " + spawner.mob
                    + " MONEY SPAWNER from " + ownerName + "!"
            );
        }
    }

    private void loadPlacedSpawners() {
        ConfigurationSection section =
                plugin.getConfig().getConfigurationSection("placed-spawners");

        if (section == null) return;

        for (String key : section.getKeys(false)) {
            String path = "placed-spawners." + key;

            try {
                String mob = plugin.getConfig().getString(path + ".mob");
                String ownerText = plugin.getConfig().getString(path + ".owner");
                String world = plugin.getConfig().getString(path + ".world");

                if (mob == null || ownerText == null || world == null) continue;

                PlacedSpawner spawner = new PlacedSpawner(
                        mob,
                        UUID.fromString(ownerText),
                        world,
                        plugin.getConfig().getInt(path + ".x"),
                        plugin.getConfig().getInt(path + ".y"),
                        plugin.getConfig().getInt(path + ".z"),
                        plugin.getConfig().getLong(path + ".last-paid"),
                        plugin.getConfig().getLong(path + ".level", 1L)
                );

                if (spawnerIncomes.containsKey(mob)) {
                    placedSpawners.put(key, spawner);
                }
            } catch (Exception exception) {
                plugin.getLogger().warning("Could not load Money Spawner: " + key);
            }
        }
    }

    public boolean registerSpawner(Location location, String mob, UUID owner) {
        return registerSpawner(location, mob, owner, 1L);
    }

    public boolean registerSpawner(Location location, String mob, UUID owner, long level) {
        if (location.getWorld() == null || !spawnerIncomes.containsKey(mob) || level < 1) {
            return false;
        }

        placedSpawners.put(getKey(location), new PlacedSpawner(
                mob, owner, location.getWorld().getName(),
                location.getBlockX(), location.getBlockY(), location.getBlockZ(),
                System.currentTimeMillis(), level
        ));
        saveSpawners();
        return true;
    }

    public void removeSpawner(Location location) {
        placedSpawners.remove(getKey(location));
        saveSpawners();
    }

    private String getKey(Location location) {
        return location.getWorld().getName()
                + "_" + location.getBlockX()
                + "_" + location.getBlockY()
                + "_" + location.getBlockZ();
    }

    private void payOfflineEarnings() {
        long now = System.currentTimeMillis();

        for (PlacedSpawner spawner : placedSpawners.values()) {
            long elapsed = Math.max(0, now - spawner.lastPaid);
            double seconds = elapsed / 1000.0;
            double income = getIncome(spawner.mob) * spawner.level;

            if (income > 0 && seconds > 0) {
                plugin.getEconomy().addMoney(spawner.owner, income * seconds);
            }

            spawner.lastPaid = now;
        }

        saveSpawners();
    }

    private void startIncomeTask() {
        incomeTask = Bukkit.getScheduler().runTaskTimer(
                plugin,
                () -> {
                    long now = System.currentTimeMillis();

                    for (PlacedSpawner spawner : placedSpawners.values()) {
                        long elapsed = Math.max(0, now - spawner.lastPaid);
                        double seconds = elapsed / 1000.0;

                        if (seconds <= 0) continue;

                        double income = getIncome(spawner.mob) * spawner.level;

                        if (income > 0) {
                            plugin.getEconomy().addMoney(
                                    spawner.owner,
                                    income * seconds
                            );
                        }

                        spawner.lastPaid = now;
                    }

                    if (now - lastSave >= 60000) {
                        saveSpawners();
                        lastSave = now;
                    }
                },
                20L,
                20L
        );
    }

    public void saveSpawners() {
        for (Map.Entry<String, Double> entry : spawnerIncomes.entrySet()) {
            plugin.getConfig().set(
                    "money-spawner-incomes." + entry.getKey(),
                    entry.getValue()
            );
        }

        plugin.getConfig().set("placed-spawners", null);

        for (Map.Entry<String, PlacedSpawner> entry : placedSpawners.entrySet()) {
            String path = "placed-spawners." + entry.getKey();
            PlacedSpawner spawner = entry.getValue();

            plugin.getConfig().set(path + ".mob", spawner.mob);
            plugin.getConfig().set(path + ".owner", spawner.owner.toString());
            plugin.getConfig().set(path + ".world", spawner.world);
            plugin.getConfig().set(path + ".x", spawner.x);
            plugin.getConfig().set(path + ".y", spawner.y);
            plugin.getConfig().set(path + ".z", spawner.z);
            plugin.getConfig().set(path + ".last-paid", spawner.lastPaid);
            plugin.getConfig().set(path + ".level", spawner.level);
        }

        plugin.saveConfig();
    }

    public void stop() {
        if (incomeTask != null) {
            incomeTask.cancel();
        }

        saveSpawners();
    }
}
