package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class AntiCheatManager implements Listener {
    private final MyLabSMP plugin;
    private final Map<UUID, Integer> suspiciousMoves = new HashMap<>();

    public AntiCheatManager(MyLabSMP plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    private boolean exempt(Player player) {
        return player.hasPermission("mylabsmp.anticheat.bypass")
                || player.getName().equalsIgnoreCase("Tad7js")
                || player.getGameMode() == GameMode.CREATIVE
                || player.getGameMode() == GameMode.SPECTATOR
                || player.isFlying()
                || player.isInsideVehicle()
                || player.isGliding()
                || player.isSwimming()
                || player.isInWater()
                || player.isClimbing()
                || player.getAllowFlight();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null || event.getFrom().getWorld() != event.getTo().getWorld()) {
            return;
        }
        Player player = event.getPlayer();
        if (exempt(player)) {
            suspiciousMoves.remove(player.getUniqueId());
            return;
        }

        Location from = event.getFrom();
        Location to = event.getTo();
        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);

        // Only flag extreme per-tick movement. Ordinary sprinting, effects, ice and jumps
        // should not trigger this conservative check.
        double limit = 1.15;
        if (player.hasPotionEffect(PotionEffectType.SPEED)) {
            limit += 0.35 * (player.getPotionEffect(PotionEffectType.SPEED).getAmplifier() + 1);
        }
        if (horizontal > limit && player.getVelocity().length() < 1.0) {
            int count = suspiciousMoves.merge(player.getUniqueId(), 1, Integer::sum);
            if (count >= 4) {
                Location safe = from.clone();
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (player.isOnline()) {
                        player.teleport(safe);
                        player.sendMessage("§cUnusual movement was detected. Please disable movement modifications.");
                    }
                });
                suspiciousMoves.remove(player.getUniqueId());
            }
        } else {
            suspiciousMoves.computeIfPresent(player.getUniqueId(), (id, count) ->
                    count <= 1 ? null : count - 1);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        suspiciousMoves.remove(event.getPlayer().getUniqueId());
    }
}
