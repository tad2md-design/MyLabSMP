
package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.entity.Entity;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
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

    private final Map<String, Double> spawnerIncomes = new HashMap<>();
    private final Map<String, PlacedSpawner> placedSpawners = new HashMap<>();

    private BukkitTask incomeTask;
    private long lastSave = 0;

    private static class PlacedSpawner {
        private final String mob;
        private final UUID owner;
        private final String world;
        private final int x, y, z;
        private long lastPaid;

        private PlacedSpawner(
                String mob, UUID owner, String world,
                int x, int y, int z, long lastPaid) {
            this.mob = mob;
            this.owner = owner;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.lastPaid = lastPaid;
        }
    }

    public SpawnerManager(MyLabSMP plugin) {
        this.plugin = plugin;
        this.spawnerKey = new NamespacedKey(plugin, "money_spawner");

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
        if (!spawnerIncomes.containsKey(mob) || amount < 1) {
            return null;
        }

        ItemStack item = new ItemStack(Material.SPAWNER, amount);
        ItemMeta meta = item.getItemMeta();

        if (meta == null) return null;

        meta.setDisplayName(ChatColor.GOLD + mob + " Money Spawner");
        meta.setLore(java.util.List.of(
                ChatColor.GRAY + "Generates money automatically",
                ChatColor.GREEN + "$" + getIncome(mob) + " per second",
                ChatColor.YELLOW + "Place to activate"
        ));

        meta.getPersistentDataContainer().set(
                spawnerKey,
                PersistentDataType.STRING,
                mob
        );

        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onSpawnerPlace(BlockPlaceEvent event) {
        ItemStack item = event.getItemInHand();
        ItemMeta meta = item.getItemMeta();

        if (meta == null) return;

        String mob = meta.getPersistentDataContainer().get(
                spawnerKey,
                PersistentDataType.STRING
        );

        if (mob == null || !spawnerIncomes.containsKey(mob)) return;

        Location location = event.getBlockPlaced().getLocation();

        registerSpawner(location, mob, event.getPlayer().getUniqueId());

        event.getPlayer().sendMessage(
                ChatColor.GREEN + "You placed a " + mob + " Money Spawner!"
        );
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
        Location location = event.getBlock().getLocation();
        String key = getKey(location);

        PlacedSpawner spawner = placedSpawners.get(key);
        if (spawner == null) return;

        Player player = event.getPlayer();

        event.setDropItems(false);
        event.setExpToDrop(0);

        ItemStack item = createSpawnerItem(spawner.mob, 1);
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
                        plugin.getConfig().getLong(path + ".last-paid")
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
        if (location.getWorld() == null || !spawnerIncomes.containsKey(mob)) {
            return false;
        }

        placedSpawners.put(getKey(location), new PlacedSpawner(
                mob,
                owner,
                location.getWorld().getName(),
                location.getBlockX(),
                location.getBlockY(),
                location.getBlockZ(),
                System.currentTimeMillis()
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
            double income = getIncome(spawner.mob);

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

                        double income = getIncome(spawner.mob);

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
