
package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.plugin.java.JavaPlugin;

public class MyLabSMP extends JavaPlugin {

    private static MyLabSMP instance;

    @Override
    public void onEnable() {
        instance = this;

        getLogger().info("================================");
        getLogger().info("       MY LAB SMP ENABLED");
        getLogger().info("================================");

        getServer().getOnlinePlayers().forEach(player ->
                player.sendMessage(ChatColor.GOLD + "[MyLabSMP] "
                        + ChatColor.GREEN + "Plugin byl zapnut!")
        );
    }

    @Override
    public void onDisable() {
        getLogger().info("MyLabSMP has been disabled.");
    }

    public static MyLabSMP getInstance() {
        return instance;
    }
}
