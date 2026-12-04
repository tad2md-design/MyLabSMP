
package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.HashMap;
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

            for (int i = 0; i < 5; i++) {
                String entry = ChatColor.values()[i].toString();

                Team team = board.registerNewTeam("line" + i);
                team.addEntry(entry);
                objective.getScore(entry).setScore(5 - i);
            }

            boards.put(uuid, board);
        }

        setLine(board, 0, ChatColor.GRAY + "----------------");
        setLine(board, 1, ChatColor.YELLOW + "Money: "
                + ChatColor.GREEN
                + String.format("%.2f", plugin.getEconomy()
                .getBalance(uuid)) + " $");
        setLine(board, 2, ChatColor.YELLOW + "Spawner Income: "
                + ChatColor.GREEN + "Soon");
        setLine(board, 3, ChatColor.GRAY + "----------------");
        setLine(board, 4, ChatColor.AQUA + "MY LAB SMP");

        player.setScoreboard(board);
    }

    private void setLine(Scoreboard board, int index, String text) {
        Team team = board.getTeam("line" + index);

        if (team != null) {
            team.setPrefix(text);
        }
    }
}
