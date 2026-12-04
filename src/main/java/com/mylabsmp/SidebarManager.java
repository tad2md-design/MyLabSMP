
package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

public class SidebarManager {

    private final MyLabSMP plugin;

    public SidebarManager(MyLabSMP plugin) {
        this.plugin = plugin;
    }

    public void update(Player player) {
        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();

        Objective objective = board.registerNewObjective(
                "mylabsmp",
                "dummy",
                ChatColor.GOLD + "" + ChatColor.BOLD + "MY LAB SMP"
        );

        objective.setDisplaySlot(DisplaySlot.SIDEBAR);

        String[] lines = {
                ChatColor.GRAY + "----------------",
                ChatColor.YELLOW + "Money:",
                ChatColor.GREEN + "Loading...",
                ChatColor.YELLOW + "Spawner Income:",
                ChatColor.GREEN + "Loading...",
                ChatColor.GRAY + "----------------",
                ChatColor.AQUA + "play.mylabsmp.net"
        };

        for (int i = 0; i < lines.length; i++) {
            Team team = board.registerNewTeam("line" + i);
            String entry = ChatColor.values()[i].toString() + ChatColor.values()[i].name();
            team.addEntry(entry);
            team.setPrefix(lines[i]);
            objective.getScore(entry).setScore(lines.length - i);
        }

        player.setScoreboard(board);
    }
}
