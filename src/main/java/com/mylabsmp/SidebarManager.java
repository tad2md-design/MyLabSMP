package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class SidebarManager {

    private final MyLabSMP plugin;
    private final Map<UUID, Scoreboard> boards = new HashMap<>();

    public SidebarManager(MyLabSMP plugin) {
        this.plugin = plugin;
    }

    public void update(Player player) {
        UUID uuid = player.getUniqueId();

        Scoreboard board = boards.get(uuid);

        if (board == null) {
            board = Bukkit.getScoreboardManager().getNewScoreboard();

            Objective objective = board.registerNewObjective(
                    "mylabsmp",
                    "dummy",
                    ChatColor.GOLD + "" + ChatColor.BOLD + "MY LAB SMP"
            );

            objective.setDisplaySlot(DisplaySlot.SIDEBAR);

            for (int i = 0; i < 6; i++) {
                String entry = ChatColor.values()[i].toString();

                Team team = board.registerNewTeam("line" + i);
                team.addEntry(entry);
                objective.getScore(entry).setScore(6 - i);
            }

            boards.put(uuid, board);
        }

        double balance = plugin.getEconomy().getBalance(uuid);
        double income = getPlayerIncome(uuid);
        int cookies = plugin.getCookieManager().getCookies(uuid);

        setLine(board, 0,
                ChatColor.GRAY + "----------------", "");

        setLine(board, 1,
                ChatColor.YELLOW + "Money: ",
                ChatColor.GREEN + formatNumber(balance) + "$");

        setLine(board, 2,
                ChatColor.YELLOW + "Income: ",
                ChatColor.GREEN + formatNumber(income) + "$/s");

        setLine(board, 3,
                ChatColor.GOLD + "🍪 Cookies: ",
                ChatColor.YELLOW + String.valueOf(cookies));

        setLine(board, 4,
                ChatColor.GRAY + "----------------", "");

        setLine(board, 5,
                ChatColor.AQUA + "MY LAB SMP", "");

        player.setScoreboard(board);
    }

    private double getPlayerIncome(UUID playerId) {
        double total = 0;

        ConfigurationSection section =
                plugin.getConfig().getConfigurationSection("placed-spawners");

        if (section == null) {
            return 0;
        }

        for (String key : section.getKeys(false)) {
            String path = "placed-spawners." + key;

            String owner = plugin.getConfig().getString(path + ".owner");
            String mob = plugin.getConfig().getString(path + ".mob");

            if (owner == null || mob == null) {
                continue;
            }

            if (!owner.equals(playerId.toString())) {
                continue;
            }

            total += plugin.getConfig().getDouble(
                    "money-spawner-incomes." + mob
            );
        }

        return total;
    }

    private String formatNumber(double number) {
        return String.format(Locale.US, "%,.2f", number);
    }

    private void setLine(
            Scoreboard board,
            int index,
            String prefix,
            String suffix) {

        Team team = board.getTeam("line" + index);

        if (team != null) {
            team.setPrefix(prefix);
            team.setSuffix(suffix);
        }
    }
}
