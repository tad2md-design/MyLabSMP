
package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.*;

public class TeamManager {

    private final MyLabSMP plugin;

    private final Map<UUID, Team> teams = new HashMap<>();
    private final Map<UUID, UUID> invitations = new HashMap<>();

    private static class Team {
        private final UUID owner;
        private final Set<UUID> members = new HashSet<>();

        private Team(UUID owner) {
            this.owner = owner;
            members.add(owner);
        }
    }

    public TeamManager(MyLabSMP plugin) {
        this.plugin = plugin;
        loadTeams();
    }

    private void loadTeams() {
        ConfigurationSection section =
                plugin.getConfig().getConfigurationSection("teams");

        if (section == null) return;

        for (String key : section.getKeys(false)) {
            try {
                UUID owner = UUID.fromString(key);
                Team team = new Team(owner);

                List<String> savedMembers =
                        plugin.getConfig().getStringList("teams." + key + ".members");

                for (String member : savedMembers) {
                    team.members.add(UUID.fromString(member));
                }

                team.members.add(owner);

                if (team.members.size() <= 4) {
                    teams.put(owner, team);
                }
            } catch (Exception exception) {
                plugin.getLogger().warning("Could not load team: " + key);
            }
        }
    }

    private void saveTeams() {
        plugin.getConfig().set("teams", null);

        for (Team team : teams.values()) {
            String path = "teams." + team.owner;

            List<String> members = new ArrayList<>();

            for (UUID member : team.members) {
                members.add(member.toString());
            }

            plugin.getConfig().set(path + ".members", members);
        }

        plugin.saveConfig();
    }

    public UUID getTeamId(UUID player) {
        for (Team team : teams.values()) {
            if (team.members.contains(player)) {
                return team.owner;
            }
        }

        return null;
    }

    public boolean areTeammates(UUID first, UUID second) {
        UUID firstTeam = getTeamId(first);
        UUID secondTeam = getTeamId(second);

        return firstTeam != null && firstTeam.equals(secondTeam);
    }

    public boolean isTeamOwner(UUID player) {
        UUID teamId = getTeamId(player);
        return teamId != null && teamId.equals(player);
    }

    public Set<UUID> getTeamMembers(UUID player) {
        UUID teamId = getTeamId(player);

        if (teamId == null) {
            return Collections.emptySet();
        }

        Team team = teams.get(teamId);

        if (team == null) {
            return Collections.emptySet();
        }

        return Collections.unmodifiableSet(team.members);
    }

    public boolean handleCommand(Player player, String[] args) {

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        String subcommand = args[0].toLowerCase();

        switch (subcommand) {

            case "create" -> {
                if (getTeamId(player.getUniqueId()) != null) {
                    player.sendMessage(ChatColor.RED + "You are already in a team!");
                    return true;
                }

                Team team = new Team(player.getUniqueId());
                teams.put(player.getUniqueId(), team);
                saveTeams();

                player.sendMessage(ChatColor.GREEN + "Your team has been created!");
                return true;
            }

            case "invite" -> {
                if (args.length < 2) {
                    player.sendMessage(ChatColor.YELLOW + "Usage: /team invite PLAYER");
                    return true;
                }

                UUID teamId = getTeamId(player.getUniqueId());

                if (teamId == null) {
                    player.sendMessage(ChatColor.RED + "You are not in a team!");
                    return true;
                }

                if (!teamId.equals(player.getUniqueId())) {
                    player.sendMessage(ChatColor.RED + "Only the team owner can invite players!");
                    return true;
                }

                Team team = teams.get(teamId);

                if (team.members.size() >= 4) {
                    player.sendMessage(ChatColor.RED + "Your team is full! Maximum: 4 players.");
                    return true;
                }

                Player target = Bukkit.getPlayerExact(args[1]);

                if (target == null) {
                    player.sendMessage(ChatColor.RED + "Player is not online!");
                    return true;
                }

                if (getTeamId(target.getUniqueId()) != null) {
                    player.sendMessage(ChatColor.RED + "That player is already in a team!");
                    return true;
                }

                invitations.put(target.getUniqueId(), teamId);

                player.sendMessage(ChatColor.GREEN + "Invitation sent to " + target.getName() + "!");
                target.sendMessage(ChatColor.GOLD + player.getName()
                        + " invited you to their team!");
                target.sendMessage(ChatColor.YELLOW + "Type /team accept to join.");

                return true;
            }

            case "accept" -> {
                UUID teamId = invitations.remove(player.getUniqueId());

                if (teamId == null) {
                    player.sendMessage(ChatColor.RED + "You don't have a team invitation!");
                    return true;
                }

                if (getTeamId(player.getUniqueId()) != null) {
                    player.sendMessage(ChatColor.RED + "You are already in a team!");
                    return true;
                }

                Team team = teams.get(teamId);

                if (team == null || team.members.size() >= 4) {
                    player.sendMessage(ChatColor.RED + "This team is no longer available or is full!");
                    return true;
                }

                team.members.add(player.getUniqueId());
                saveTeams();

                player.sendMessage(ChatColor.GREEN + "You joined the team!");

                Player owner = Bukkit.getPlayer(team.owner);

                if (owner != null) {
                    owner.sendMessage(ChatColor.GREEN + player.getName() + " joined your team!");
                }

                return true;
            }

            case "leave" -> {
                UUID teamId = getTeamId(player.getUniqueId());

                if (teamId == null) {
                    player.sendMessage(ChatColor.RED + "You are not in a team!");
                    return true;
                }

                Team team = teams.get(teamId);

                if (team.owner.equals(player.getUniqueId())) {
                    if (team.members.size() > 1) {
                        player.sendMessage(ChatColor.RED
                                + "You must remove all members before leaving your team!");
                        return true;
                    }

                    teams.remove(teamId);
                } else {
                    team.members.remove(player.getUniqueId());
                }

                saveTeams();

                player.sendMessage(ChatColor.GREEN + "You left the team!");
                return true;
            }

            case "kick" -> {
                if (args.length < 2) {
                    player.sendMessage(ChatColor.YELLOW + "Usage: /team kick PLAYER");
                    return true;
                }

                UUID teamId = getTeamId(player.getUniqueId());

                if (teamId == null || !teamId.equals(player.getUniqueId())) {
                    player.sendMessage(ChatColor.RED + "Only the team owner can kick players!");
                    return true;
                }

                Player target = Bukkit.getPlayerExact(args[1]);

                if (target == null) {
                    player.sendMessage(ChatColor.RED + "Player is not online!");
                    return true;
                }

                Team team = teams.get(teamId);

                if (target.getUniqueId().equals(team.owner)) {
                    player.sendMessage(ChatColor.RED + "You cannot kick yourself!");
                    return true;
                }

                if (!team.members.remove(target.getUniqueId())) {
                    player.sendMessage(ChatColor.RED + "That player is not in your team!");
                    return true;
                }

                saveTeams();

                player.sendMessage(ChatColor.GREEN + "You kicked " + target.getName() + "!");
                target.sendMessage(ChatColor.RED + "You were removed from the team!");

                return true;
            }

            case "info" -> {
                UUID teamId = getTeamId(player.getUniqueId());

                if (teamId == null) {
                    player.sendMessage(ChatColor.RED + "You are not in a team!");
                    return true;
                }

                Team team = teams.get(teamId);

                player.sendMessage(ChatColor.GOLD + "===== MY LAB TEAM =====");
                player.sendMessage(ChatColor.YELLOW + "Owner: "
                        + getName(team.owner));

                player.sendMessage(ChatColor.YELLOW + "Members: "
                        + team.members.size() + "/4");

                for (UUID member : team.members) {
                    player.sendMessage(ChatColor.GRAY + "- " + getName(member));
                }

                return true;
            }

            default -> {
                sendHelp(player);
                return true;
            }
        }
    }

    private String getName(UUID uuid) {
        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(uuid);

        String name = offlinePlayer.getName();

        return name == null ? uuid.toString() : name;
    }

    private void sendHelp(Player player) {
        player.sendMessage(ChatColor.GOLD + "===== TEAM COMMANDS =====");
        player.sendMessage(ChatColor.YELLOW + "/team create");
        player.sendMessage(ChatColor.YELLOW + "/team invite PLAYER");
        player.sendMessage(ChatColor.YELLOW + "/team accept");
        player.sendMessage(ChatColor.YELLOW + "/team leave");
        player.sendMessage(ChatColor.YELLOW + "/team kick PLAYER");
        player.sendMessage(ChatColor.YELLOW + "/team info");
    }
}
