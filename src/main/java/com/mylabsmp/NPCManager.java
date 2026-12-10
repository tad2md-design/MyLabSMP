package com.mylabsmp;

import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.persistence.PersistentDataType;

public class NPCManager implements Listener {

    private final MyLabSMP plugin;
    private final NamespacedKey npcKey;

    public NPCManager(MyLabSMP plugin) {
        this.plugin = plugin;
        this.npcKey = new NamespacedKey(plugin, "mylabsmp_npc");
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    public boolean handleCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }
        if (!player.getName().equalsIgnoreCase("Tad7js")
                && !player.hasPermission("mylabsmp.admin")) {
            player.sendMessage(ChatColor.RED + "You are not allowed to use this command.");
            return true;
        }
        if (args.length != 1) {
            player.sendMessage(ChatColor.YELLOW
                    + "Usage: /mylabnpc <shop|sell|ah|cookieshop>");
            return true;
        }

        String type = args[0].toLowerCase();
        Villager.Profession profession;
        String displayName;

        switch (type) {
            case "shop" -> {
                profession = Villager.Profession.LIBRARIAN;
                displayName = ChatColor.GOLD + "Shop";
            }
            case "sell" -> {
                profession = Villager.Profession.CARTOGRAPHER;
                displayName = ChatColor.GREEN + "Sell Items";
            }
            case "ah" -> {
                profession = Villager.Profession.TOOLSMITH;
                displayName = ChatColor.LIGHT_PURPLE + "Auction House";
            }
            case "cookieshop" -> {
                profession = Villager.Profession.CLERIC;
                displayName = ChatColor.GOLD + "Cookie Shop";
            }
            default -> {
                player.sendMessage(ChatColor.RED
                        + "Unknown NPC. Use shop, sell, ah or cookieshop.");
                return true;
            }
        }

        Villager villager = player.getWorld().spawn(
                player.getLocation(), Villager.class, npc -> {
                    npc.setProfession(profession);
                    npc.setCustomName(displayName);
                    npc.setCustomNameVisible(true);
                    npc.setAI(false);
                    npc.setInvulnerable(true);
                    npc.setCollidable(false);
                    npc.setPersistent(true);
                    npc.setRemoveWhenFarAway(false);
                    npc.getPersistentDataContainer().set(
                            npcKey, PersistentDataType.STRING, type);
                });

        player.sendMessage(ChatColor.GREEN + "Created "
                + ChatColor.YELLOW + displayName
                + ChatColor.GREEN + " villager.");
        return true;
    }

    @EventHandler
    public void onNpcInteract(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof Villager villager)) {
            return;
        }

        String type = villager.getPersistentDataContainer().get(
                npcKey, PersistentDataType.STRING);
        if (type == null) {
            return;
        }

        event.setCancelled(true);
        Player player = event.getPlayer();

        switch (type) {
            case "shop" -> plugin.getShopGUI().open(player);
            case "sell" -> plugin.getSellGUI().open(player);
            case "ah" -> plugin.getAuctionHouse().open(player);
            case "cookieshop" -> plugin.getCookieShopGUI().open(player);
            default -> player.sendMessage(ChatColor.RED + "This NPC is not configured.");
        }
    }
}
