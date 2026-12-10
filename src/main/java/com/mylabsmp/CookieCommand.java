package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Displays a player's Cookie balance and provides a restricted admin test grant.
 */
public class CookieCommand implements CommandExecutor {
    private final MyLabSMP plugin;

    public CookieCommand(MyLabSMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Console usage: /cookies give <player> <amount>");
                return true;
            }
            int balance = plugin.getCookieManager().getCookies(player.getUniqueId());
            player.sendMessage(ChatColor.GOLD + "Your Cookies: "
                    + ChatColor.YELLOW + balance);
            player.sendMessage(ChatColor.GRAY
                    + "Stand on a block marked with /cookieblock add for 60 seconds to earn 1 Cookie.");
            return true;
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            if (!sender.hasPermission("mylabsmp.admin")
                    && (!(sender instanceof Player player)
                    || !player.getName().equalsIgnoreCase("Tad7js"))) {
                sender.sendMessage(ChatColor.RED + "You are not allowed to use this command.");
                return true;
            }

            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Player is not online.");
                return true;
            }

            int amount;
            try {
                amount = Integer.parseInt(args[2]);
            } catch (NumberFormatException exception) {
                sender.sendMessage(ChatColor.RED + "Amount must be a whole number.");
                return true;
            }
            if (amount < 1 || amount > 100000) {
                sender.sendMessage(ChatColor.RED + "Amount must be between 1 and 100000.");
                return true;
            }

            plugin.getCookieManager().addCookies(target.getUniqueId(), amount);
            sender.sendMessage(ChatColor.GREEN + "Added " + amount
                    + " Cookies to " + target.getName() + ".");
            target.sendMessage(ChatColor.GOLD + "+" + amount
                    + " Cookies " + ChatColor.GRAY + "(Total: "
                    + plugin.getCookieManager().getCookies(target.getUniqueId()) + ")");
            return true;
        }

        sender.sendMessage(ChatColor.YELLOW + "Usage: /cookies or /cookies give <player> <amount>");
        return true;
    }
}
