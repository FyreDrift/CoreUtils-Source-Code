package com.fyre.coreutils;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CoreUtils extends JavaPlugin {

    private DataManager data;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        data = new DataManager(this);
        getLogger().info("CoreUtils loaded");
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        // use command.getName() instead of label so aliases share cooldowns/logic
        String name = command.getName().toLowerCase();

        if (name.equals("heal")) {
            if (args.length == 0) {
                if (!(sender instanceof Player)) {
                    sender.sendMessage(MessageUtil.get(this, "player-only"));
                    return true;
                }
                Player p = (Player) sender;
                if (onCooldown(p, "heal")) return true;

                AttributeInstance maxHp = p.getAttribute(Attribute.GENERIC_MAX_HEALTH);
                p.setHealth(maxHp != null ? maxHp.getValue() : 20.0);
                p.setFireTicks(0);
                p.sendMessage(MessageUtil.get(this, "heal-self"));
                return true;
            }

            if (!sender.hasPermission("coreutils.heal.others")) {
                sender.sendMessage(MessageUtil.get(this, "no-permission"));
                return true;
            }

            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                sender.sendMessage(MessageUtil.get(this, "player-not-found", Map.of("player", args[0])));
                return true;
            }

            if (sender instanceof Player && onCooldown((Player) sender, "heal")) {
                return true;
            }

            AttributeInstance maxHp = target.getAttribute(Attribute.GENERIC_MAX_HEALTH);
            target.setHealth(maxHp != null ? maxHp.getValue() : 20.0);
            target.setFireTicks(0);

            sender.sendMessage(MessageUtil.get(this, "heal-other-sender", Map.of("player", target.getName())));
            if (!sender.equals(target)) {
                target.sendMessage(MessageUtil.get(this, "heal-other-target", Map.of("sender", sender.getName())));
            }
            return true;
        }

        if (name.equals("feed")) {
            if (args.length == 0) {
                if (!(sender instanceof Player)) {
                    sender.sendMessage(MessageUtil.get(this, "player-only"));
                    return true;
                }
                Player p = (Player) sender;
                if (onCooldown(p, "feed")) return true;

                p.setFoodLevel(20);
                p.setSaturation(20f);
                p.sendMessage(MessageUtil.get(this, "feed-self"));
                return true;
            }

            if (!sender.hasPermission("coreutils.feed.others")) {
                sender.sendMessage(MessageUtil.get(this, "no-permission"));
                return true;
            }

            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                sender.sendMessage(MessageUtil.get(this, "player-not-found", Map.of("player", args[0])));
                return true;
            }

            if (sender instanceof Player && onCooldown((Player) sender, "feed")) {
                return true;
            }

            target.setFoodLevel(20);
            target.setSaturation(20f);

            sender.sendMessage(MessageUtil.get(this, "feed-other-sender", Map.of("player", target.getName())));
            if (!sender.equals(target)) {
                target.sendMessage(MessageUtil.get(this, "feed-other-target", Map.of("sender", sender.getName())));
            }
            return true;
        }

        if (name.equals("setspawn")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(MessageUtil.get(this, "player-only"));
                return true;
            }
            Player p = (Player) sender;
            data.saveSpawn(p.getLocation());
            p.sendMessage(MessageUtil.get(this, "spawn-set"));
            return true;
        }

        if (name.equals("spawn")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(MessageUtil.get(this, "player-only"));
                return true;
            }
            Player p = (Player) sender;

            if (!data.hasSpawn()) {
                p.sendMessage(MessageUtil.get(this, "spawn-not-set"));
                return true;
            }

            Location spawn = data.getSpawn();
            if (spawn == null) {
                p.sendMessage(MessageUtil.get(this, "spawn-world-missing"));
                return true;
            }

            if (onCooldown(p, "spawn")) return true;

            p.teleport(spawn);
            p.sendMessage(MessageUtil.get(this, "spawn-teleported"));
            return true;
        }

        if (name.equals("launch")) {
            if (args.length < 2) {
                sender.sendMessage(MessageUtil.get(this, "launch-usage", Map.of("label", label)));
                return true;
            }

            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                sender.sendMessage(MessageUtil.get(this, "player-not-found", Map.of("player", args[0])));
                return true;
            }

            int max = getConfig().getInt("launch.max-blocks", 100);
            int blocks;
            try {
                blocks = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                sender.sendMessage(MessageUtil.get(this, "launch-invalid-number", Map.of("max", String.valueOf(max))));
                return true;
            }

            if (blocks < 1 || blocks > max) {
                sender.sendMessage(MessageUtil.get(this, "launch-invalid-number", Map.of("max", String.valueOf(max))));
                return true;
            }

            if (sender instanceof Player && onCooldown((Player) sender, "launch")) {
                return true;
            }

            // rough formula for vertical height in mc, 0.19 accounts for drag a bit
            Vector vel = target.getVelocity();
            vel.setY(Math.sqrt(blocks * 0.19));
            target.setVelocity(vel);

            sender.sendMessage(MessageUtil.get(this, "launch-sender", Map.of(
                    "player", target.getName(),
                    "blocks", String.valueOf(blocks)
            )));
            if (!sender.equals(target)) {
                target.sendMessage(MessageUtil.get(this, "launch-target"));
            }
            return true;
        }

        return true;
    }

    // returns true if the player IS on cooldown and should be blocked
    private boolean onCooldown(Player p, String cmd) {
        if (p.hasPermission("coreutils.bypass.cooldown")) {
            return false;
        }
        long left = data.getRemaining(p.getUniqueId(), cmd);
        if (left > 0) {
            p.sendMessage(MessageUtil.get(this, "on-cooldown", Map.of("time", String.valueOf(left))));
            return true;
        }
        data.setCooldown(p.getUniqueId(), cmd, getConfig().getInt("cooldowns." + cmd, 0));
        return false;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        String name = command.getName().toLowerCase();
        List<String> list = new ArrayList<>();

        if (args.length == 1 && (name.equals("heal") || name.equals("feed") || name.equals("launch"))) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(args[0].toLowerCase())) {
                    list.add(p.getName());
                }
            }
        } else if (args.length == 2 && name.equals("launch")) {
            list.add("5");
            list.add("10");
            list.add("20");
            list.add("50");
        }

        return list;
    }
}