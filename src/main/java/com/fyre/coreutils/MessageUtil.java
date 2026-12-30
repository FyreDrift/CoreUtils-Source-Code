package com.fyre.coreutils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;

public class MessageUtil {

    private static MiniMessage mm = MiniMessage.miniMessage();

    public static Component get(JavaPlugin plugin, String path) {
        String msg = plugin.getConfig().getString("messages." + path);
        if (msg == null) {
            return mm.deserialize("<red>Missing message: " + path);
        }
        return mm.deserialize(msg);
    }

    public static Component get(JavaPlugin plugin, String path, Map<String, String> placeholders) {
        String msg = plugin.getConfig().getString("messages." + path, "<red>Missing message: " + path);
        for (String key : placeholders.keySet()) {
            msg = msg.replace("%" + key + "%", placeholders.get(key));
        }
        return mm.deserialize(msg);
    }
}