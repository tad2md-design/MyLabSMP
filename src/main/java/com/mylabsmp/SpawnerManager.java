
package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SpawnerManager {

    private final MyLabSMP plugin;

    private final Map<String, Double> spawnerIncomes = new HashMap<>();
    private final Map<Location, String> placedSpawners = new HashMap<>();

    private BukkitTask incomeTask;

    public SpawnerManager(MyLabSMP plugin) {
        this.plugin = plugin;
        loadSpawners();
        startIncomeTask();
    }

    private void loadSpawners() {
        ConfigurationSection section =
                plugin.getConfig().getConfigurationSection("money-spawners");

        if (section == null) return;

        for (String key : section.getKeys(false)) {
            spawnerIncomes.put(key, section.getDouble(key));
        }
    }

    public void registerSpawner(Location location, String mob, double income) {
        spawnerIncomes.put(mob.toUpperCase(), income);

        placedSpawners.put(location, mob.toUpperCase());

        saveSpawners();
    }

    public void removeSpawner(Location location) {
        placedSpawners.remove(location);
        saveSpawners();
    }

    private void startIncomeTask() {
        incomeTask = Bukkit.getScheduler().runTaskTimer(
                plugin,
                () -> {
                    for (Map.Entry<Location, String> entry
                            : placedSpawners.entrySet()) {

                        Location location = entry.getKey();
                        String mob = entry.getValue();

                        if (location.getWorld() == null) continue;

                        if (location.getBlock().getType() != Material.SPAWNER) {
                            continue;
                        }

                        double income = spawnerIncomes.getOrDefault(mob, 0.0);

                        // Výdělek přidáme v dalším kroku.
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
