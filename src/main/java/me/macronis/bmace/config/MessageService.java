package me.macronis.bmace.config;

import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;

public final class MessageService {
    private final BMaceSettings settings;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public MessageService(BMaceSettings settings) {
        this.settings = settings;
    }

    public void send(CommandSender sender, String key, Map<String, String> placeholders) {
        String rawMessage = settings.message(key);
        if (rawMessage == null || rawMessage.isBlank()) {
            return;
        }

        sender.sendMessage(component(rawMessage, placeholders));
    }

    public void broadcast(String key, Map<String, String> placeholders) {
        String rawMessage = settings.message(key);
        if (rawMessage == null || rawMessage.isBlank()) {
            return;
        }

        Bukkit.broadcast(component(rawMessage, placeholders));
    }

    public Component hologram(Map<String, String> placeholders) {
        String rawMessage = String.join("\n", settings.hologramLines());
        return component(rawMessage, placeholders);
    }

    private Component component(String message, Map<String, String> placeholders) {
        String parsed = message.replace("<prefix>", settings.message("prefix"));
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            parsed = parsed.replace("<" + entry.getKey() + ">", entry.getValue());
        }
        return miniMessage.deserialize(parsed);
    }
}
