package com.mylabsmp;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MobSackManager implements Listener {
    private static final int CAPACITY = 10;
    private final NamespacedKey mobSackKey;

    public MobSackManager(MyLabSMP plugin) {
        this.mobSackKey = new NamespacedKey(plugin, "mob_sack_contents");
    }

    public ItemStack createMobSack() {
        ItemStack sack = new ItemStack(Material.BLUE_BUNDLE);
        ItemMeta meta = sack.getItemMeta();
        if (meta == null) return sack;
        meta.setDisplayName(ChatColor.AQUA + "" + ChatColor.BOLD + "Mob Sack");
        meta.getPersistentDataContainer().set(mobSackKey, PersistentDataType.STRING, "");
        updateLore(meta, 0);
        sack.setItemMeta(meta);
        return sack;
    }

    private boolean isMobSack(ItemStack item) {
        return item != null && item.getType() == Material.BLUE_BUNDLE
                && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer()
                .has(mobSackKey, PersistentDataType.STRING);
    }

    private List<String> getContents(ItemStack sack) {
        String stored = sack.getItemMeta().getPersistentDataContainer()
                .getOrDefault(mobSackKey, PersistentDataType.STRING, "");
        if (stored.isBlank()) return new ArrayList<>();
        return new ArrayList<>(Arrays.asList(stored.split(",")));
    }

    private void saveContents(ItemStack sack, List<String> contents) {
        ItemMeta meta = sack.getItemMeta();
        if (meta == null) return;
        meta.getPersistentDataContainer().set(
                mobSackKey, PersistentDataType.STRING, String.join(",", contents));
        updateLore(meta, contents.size());
        sack.setItemMeta(meta);
    }

    private void updateLore(ItemMeta meta, int count) {
        meta.setLore(List.of(
                ChatColor.GRAY + "Stores up to " + CAPACITY + " mobs.",
                ChatColor.YELLOW + "Stored: " + count + "/" + CAPACITY,
                "",
                ChatColor.GREEN + "Shift + Right-click a mob to capture it.",
                ChatColor.GREEN + "Shift + Right-click air to release one."
        ));
    }

    @EventHandler
    public void onCapture(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !event.getPlayer().isSneaking()) return;
        ItemStack sack = event.getPlayer().getInventory().getItemInMainHand();
        if (!isMobSack(sack) || !(event.getRightClicked() instanceof Mob mob)) return;

        event.setCancelled(true);
        if (isForbiddenMob(mob.getType())) {
            event.getPlayer().sendMessage(ChatColor.RED
                    + "This powerful boss mob cannot be stored in a Mob Sack!");
            return;
        }
        List<String> contents = getContents(sack);
        if (contents.size() >= CAPACITY) {
            event.getPlayer().sendMessage(ChatColor.RED + "Your Mob Sack is full (10/10)!");
            return;
        }
        if (mob.isDead() || !mob.getPassengers().isEmpty() || mob.isInsideVehicle()) {
            event.getPlayer().sendMessage(ChatColor.RED + "This mob cannot be stored right now.");
            return;
        }

        contents.add(mob.getType().name());
        saveContents(sack, contents);
        mob.remove();
        event.getPlayer().sendMessage(ChatColor.AQUA + "Captured " + ChatColor.YELLOW
                + formatName(mob.getType()) + ChatColor.AQUA + "! "
                + ChatColor.GRAY + "(" + contents.size() + "/" + CAPACITY + ")");
    }

    @EventHandler
    public void onRelease(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND
                || (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK)
                || !event.getPlayer().isSneaking()) return;

        Player player = event.getPlayer();
        ItemStack sack = player.getInventory().getItemInMainHand();
        if (!isMobSack(sack)) return;

        event.setCancelled(true);
        List<String> contents = getContents(sack);
        if (contents.isEmpty()) {
            player.sendMessage(ChatColor.YELLOW + "Your Mob Sack is empty.");
            return;
        }

        String mobName = contents.get(0);
        EntityType type;
        try {
            type = EntityType.valueOf(mobName);
        } catch (IllegalArgumentException exception) {
            player.sendMessage(ChatColor.RED + "The stored mob type is no longer supported.");
            contents.remove(0);
            saveContents(sack, contents);
            return;
        }

        Location spawnAt = player.getLocation().clone();
        spawnAt.add(player.getLocation().getDirection().normalize().multiply(1.5));
        try {
            Entity released = player.getWorld().spawnEntity(spawnAt, type);
            if (!(released instanceof Mob)) {
                released.remove();
                player.sendMessage(ChatColor.RED + "That mob cannot be released from this sack.");
                return;
            }
        } catch (IllegalArgumentException exception) {
            player.sendMessage(ChatColor.RED + "This mob cannot be spawned here.");
            return;
        }

        contents.remove(0);
        saveContents(sack, contents);
        player.sendMessage(ChatColor.GREEN + "Released " + ChatColor.YELLOW
                + formatName(type) + ChatColor.GREEN + "! "
                + ChatColor.GRAY + "(" + contents.size() + "/" + CAPACITY + ")");
    }

    private boolean isForbiddenMob(EntityType type) {
        return type == EntityType.WARDEN
                || type == EntityType.ELDER_GUARDIAN
                || type == EntityType.ENDER_DRAGON;
    }

    private String formatName(EntityType type) {
        String[] words = type.name().toLowerCase(java.util.Locale.ROOT).split("_");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (result.length() > 0) result.append(' ');
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return result.toString();
    }
}
