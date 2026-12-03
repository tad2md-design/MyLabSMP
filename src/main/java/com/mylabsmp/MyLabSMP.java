
package com.mylabsmp;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class MyLabSMP extends JavaPlugin {

    private static MyLabSMP instance;

    private EconomyManager economy;
    private SellManager sellManager;
    private SpawnerManager spawnerManager;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();

        economy = new EconomyManager(this);
        sellManager = new SellManager(this);
        spawnerManager = new SpawnerManager(this);

        getServer().getScheduler().runTaskTimer(
                this,
                () -> economy.saveBalances(),
                1200L,
                1200L
        );

        getLogger().info("================================");
        getLogger().info("       MY LAB SMP ENABLED");
        getLogger().info("================================");
    }

    @Override
    public void onDisable() {
        if (economy != null) {
            economy.saveBalances();
        }

        if (spawnerManager != null) {
            spawnerManager.stop();
            spawnerManager.saveSpawners();
        }

        getLogger().info("MyLabSMP has been disabled.");
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }

        if (command.getName().equalsIgnoreCase("bal")) {
            double balance = economy.getBalance(player.getUniqueId());

            player.sendMessage(
                    ChatColor.GOLD + "Your balance: "
                    + ChatColor.GREEN
                    + String.format("%.2f", balance)
                    + " $"
            );

            return true;
        }

        if (command.getName().equalsIgnoreCase("sell")) {
            sellManager.sellAll(player);
            return true;
        }

        return false;
    }

    public EconomyManager getEconomy() {
        return economy;
    }

    public static MyLabSMP getInstance() {
        return instance;
    }
}
