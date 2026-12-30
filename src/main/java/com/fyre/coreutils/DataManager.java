package com.fyre.coreutils;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DataManager {

    private JavaPlugin plugin;
    // uuid -> (cmdName -> expiry time in ms)
    private Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();

    public DataManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public long getRemaining(UUID uuid, String cmd) {
        if (!cooldowns.containsKey(uuid)) {
            return 0;
        }
        Map<String, Long> map = cooldowns.get(uuid);
        if (!map.containsKey(cmd)) {
            return 0;
        }

        long left = map.get(cmd) - System.currentTimeMillis();
        if (left <= 0) {
            map.remove(cmd);
            return 0;
        }

        return (long) Math.ceil(left / 1000.0);
    }

    public void setCooldown(UUID uuid, String cmd, int seconds) {
        if (seconds <= 0) return;

        Map<String, Long> map = cooldowns.get(uuid);
        if (map == null) {
            map = new HashMap<>();
            cooldowns.put(uuid, map);
        }
        map.put(cmd, System.currentTimeMillis() + (seconds * 1000L));
    }

    public void saveSpawn(Location loc) {
        FileConfiguration cfg = plugin.getConfig();
        cfg.set("spawn.world", loc.getWorld().getName());
        cfg.set("spawn.x", loc.getX());
        cfg.set("spawn.y", loc.getY());
        cfg.set("spawn.z", loc.getZ());
        cfg.set("spawn.yaw", loc.getYaw());
        cfg.set("spawn.pitch", loc.getPitch());
        plugin.saveConfig();
    }

    public boolean hasSpawn() {
        String w = plugin.getConfig().getString("spawn.world");
        return w != null && !w.isEmpty();
    }

    public Location getSpawn() {
        FileConfiguration cfg = plugin.getConfig();
        String worldName = cfg.getString("spawn.world", "");
        World world = Bukkit.getWorld(worldName);
        if (world == null) return null;

        double x = cfg.getDouble("spawn.x");
        double y = cfg.getDouble("spawn.y");
        double z = cfg.getDouble("spawn.z");
        float yaw = (float) cfg.getDouble("spawn.yaw");
        float pitch = (float) cfg.getDouble("spawn.pitch");

        return new Location(world, x, y, z, yaw, pitch);
    }
}