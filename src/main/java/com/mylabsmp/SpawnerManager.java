
package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;

public class SpawnerManager {

    private final MyLabSMP plugin;

    private final Map<String, Double> spawnerIncomes = new HashMap<>();
    private final Map<Location, String> placedSpawners = new HashMap<>();

    private BukkitTask incomeTask;

    public SpawnerManager(MyLabSMP plugin) {
        this.plugin = plugin;

        loadMobIncomes();
        startIncomeTask();
    }

    private void loadMobIncomes() {

        // HOSTILE MOBS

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

        // PASSIVE AND NEUTRAL MOBS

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

        ConfigurationSection section =
                plugin.getConfig().getConfigurationSection("money-spawners");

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

    public void registerSpawner(Location location, String mob, double income) {
        if (!spawnerIncomes.containsKey(mob)) {
            return;
        }

        placedSpawners.put(location, mob);
    }

    public void removeSpawner(Location location) {
        placedSpawners.remove(location);
    }

    private void startIncomeTask() {
        incomeTask = Bukkit.getScheduler().runTaskTimer(
                plugin,
                () -> {
                    for (Map.Entry<Location, String> entry
                            : placedSpawners.entrySet()) {

                        Location location = entry.getKey();
                        String mob = entry.getValue();

                        if (location.getWorld() == null) {
                            continue;
                        }

                        if (location.getBlock().getType() != Material.SPAWNER) {
                            continue;
                        }

                        double income = getIncome(mob);

                        // Skutečné připisování peněz doplníme v další části.
                    }
                },
                20L,
                20L
        );
    }

    public void saveSpawners() {
        for (Map.Entry<String, Double> entry : spawnerIncomes.entrySet()) {
            plugin.getConfig().set(
                    "money-spawners." + entry.getKey(),
                    entry.getValue()
            );
        }

        plugin.saveConfig();
    }

    public void stop() {
        if (incomeTask != null) {
            incomeTask.cancel();
        }
    }
}
