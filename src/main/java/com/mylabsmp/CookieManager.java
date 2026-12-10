package com.mylabsmp;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class CookieManager {
    private static final long TICKS_PER_COOKIE = 20L * 60L;
    private static final String SPAWN_WORLD = "world";
    private static final int MIN_X = -136, MAX_X = -122;
    private static final int MIN_Y = 70, MAX_Y = 106;
    private static final int MIN_Z = -4, MAX_Z = 9;

    private final MyLabSMP plugin;
    private final Set<String> cookieBlocks = new HashSet<>();
    private final Map<UUID, Integer> cookies = new HashMap<>();
    private final Map<UUID, Long> timeOnCookieBlock = new HashMap<>();
    private BukkitTask task;

    public CookieManager(MyLabSMP plugin) {
        this.plugin = plugin;
        cookieBlocks.addAll(plugin.getConfig().getStringList("cookie-blocks"));
        if (plugin.getConfig().isConfigurationSection("cookies")) {
            for (String id : plugin.getConfig().getConfigurationSection("cookies").getKeys(false)) {
                try { cookies.put(UUID.fromString(id), plugin.getConfig().getInt("cookies." + id)); }
                catch (IllegalArgumentException ignored) { }
            }
        }
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    private boolean isCookieArea(Location location) {
        if (location == null || location.getWorld() == null
                || !SPAWN_WORLD.equalsIgnoreCase(location.getWorld().getName())) return false;
        int x = location.getBlockX(), y = location.getBlockY(), z = location.getBlockZ();
        return cookieBlocks.contains(key(location))
                || (x >= MIN_X && x <= MAX_X && y >= MIN_Y && y <= MAX_Y
                && z >= MIN_Z && z <= MAX_Z);
    }

    private void tick() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID id = player.getUniqueId();
            if (!isCookieArea(player.getLocation())) {
                timeOnCookieBlock.remove(id);
                continue;
            }
            long ticks = timeOnCookieBlock.getOrDefault(id, 0L) + 20L;
            long remaining = Math.max(0L, TICKS_PER_COOKIE - ticks);
            int seconds = (int) Math.ceil(remaining / 20.0);
            player.sendActionBar(Component.text("🍪 Cookie za: " + seconds + " s", NamedTextColor.GOLD));
            if (ticks >= TICKS_PER_COOKIE) {
                ticks -= TICKS_PER_COOKIE;
                cookies.put(id, getCookies(id) + 1);
                player.sendActionBar(Component.text("+1 Cookie!  Celkem: " + getCookies(id), NamedTextColor.GOLD));
                saveCookies();
            }
            timeOnCookieBlock.put(id, ticks);
        }
        timeOnCookieBlock.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
    }

    private String key(Location location) {
        return location.getWorld().getName() + "," + location.getBlockX() + ","
                + location.getBlockY() + "," + location.getBlockZ();
    }

    public int getCookies(UUID playerId) { return cookies.getOrDefault(playerId, 0); }

    public boolean removeCookies(UUID playerId, int amount) {
        if (amount <= 0 || getCookies(playerId) < amount) return false;
        cookies.put(playerId, getCookies(playerId) - amount);
        saveCookies();
        return true;
    }

    public void addCookies(UUID playerId, int amount) {
        if (amount <= 0) return;
        cookies.put(playerId, getCookies(playerId) + amount);
        saveCookies();
    }

    public boolean handleBlockCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command."); return true;
        }
        if (!player.getName().equalsIgnoreCase("Tad7js")
                && !player.hasPermission("mylabsmp.admin")) {
            player.sendMessage(ChatColor.RED + "You are not allowed to use this command."); return true;
        }
        if (args.length == 0) {
            player.sendMessage(ChatColor.YELLOW + "Use /cookieblock add, remove or list."); return true;
        }
        if (args[0].equalsIgnoreCase("list")) {
            player.sendMessage(ChatColor.GOLD + "Spawn Cookie area: world X -136–-122, Y 70–106, Z -4–9");
            player.sendMessage(ChatColor.GOLD + "Extra marked blocks: " + cookieBlocks.size());
            for (String block : cookieBlocks) player.sendMessage(ChatColor.GRAY + "- " + block);
            return true;
        }
        var target = player.getTargetBlockExact(6);
        if (target == null || target.getType().isAir()) {
            player.sendMessage(ChatColor.RED + "Look at a block within 6 blocks."); return true;
        }
        String blockKey = key(target.getLocation());
        if (args[0].equalsIgnoreCase("add")) {
            if (cookieBlocks.add(blockKey)) {
                saveCookieBlocks(); player.sendMessage(ChatColor.GREEN + "Extra Cookie block marked: " + blockKey);
            } else player.sendMessage(ChatColor.YELLOW + "This block is already marked.");
            return true;
        }
        if (args[0].equalsIgnoreCase("remove")) {
            if (cookieBlocks.remove(blockKey)) {
                saveCookieBlocks(); player.sendMessage(ChatColor.GREEN + "Extra Cookie block removed.");
            } else player.sendMessage(ChatColor.RED + "This block is not marked.");
            return true;
        }
        player.sendMessage(ChatColor.YELLOW + "Use /cookieblock add, remove or list.");
        return true;
    }

    private void saveCookieBlocks() {
        plugin.getConfig().set("cookie-blocks", cookieBlocks.stream().sorted().toList());
        plugin.saveConfig();
    }
    private void saveCookies() {
        for (Map.Entry<UUID, Integer> entry : cookies.entrySet())
            plugin.getConfig().set("cookies." + entry.getKey(), entry.getValue());
        plugin.saveConfig();
    }
    public void stop() {
        if (task != null) task.cancel();
        saveCookies(); saveCookieBlocks();
    }
}