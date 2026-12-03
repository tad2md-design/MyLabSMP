
package com.mylabsmp;

import java.util.UUID;
import java.util.Map;
import java.util.HashMap;

public class EconomyManager {

    private final MyLabSMP plugin;
    private final Map<UUID, Double> balances = new HashMap<>();

    public EconomyManager(MyLabSMP plugin) {
        this.plugin = plugin;
        loadBalances();
    }

    public double getBalance(UUID player) {
        return balances.getOrDefault(player, 0.0);
    }

    public void addMoney(UUID player, double amount) {
        if (amount <= 0) return;
        balances.put(player, getBalance(player) + amount);
        saveBalances();
    }

    public boolean removeMoney(UUID player, double amount) {
        if (amount <= 0 || getBalance(player) < amount) {
            return false;
        }

        balances.put(player, getBalance(player) - amount);
        saveBalances();
        return true;
    }

    private void loadBalances() {
        plugin.getConfig().getConfigurationSection("balances");

        if (plugin.getConfig().isConfigurationSection("balances")) {
            for (String key : plugin.getConfig()
                    .getConfigurationSection("balances").getKeys(false)) {
                try {
                    balances.put(
                        UUID.fromString(key),
                        plugin.getConfig().getDouble("balances." + key)
                    );
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
    }

    public void saveBalances() {
        for (Map.Entry<UUID, Double> entry : balances.entrySet()) {
            plugin.getConfig().set(
                "balances." + entry.getKey(),
                entry.getValue()
            );
        }

        plugin.saveConfig();
    }
}
