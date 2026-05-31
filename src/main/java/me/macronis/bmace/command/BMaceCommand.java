package me.macronis.bmace.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import me.macronis.bmace.BMacePlugin;
import me.macronis.bmace.config.MessageService;
import me.macronis.bmace.mace.MaceCraftService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

public final class BMaceCommand implements CommandExecutor, TabCompleter {
    private final BMacePlugin plugin;
    private final MessageService messages;
    private final MaceCraftService maceCraftService;

    public BMaceCommand(BMacePlugin plugin, MessageService messages, MaceCraftService maceCraftService) {
        this.plugin = plugin;
        this.messages = messages;
        this.maceCraftService = maceCraftService;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("bmace.admin")) {
            messages.send(sender, "no-permission", Map.of());
            return true;
        }

        if (args.length == 0) {
            sendUsage(sender);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                plugin.reloadPlugin();
                messages.send(sender, "command-reload", Map.of());
            }
            case "status" -> messages.send(sender, "command-status", Map.of(
                    "created", String.valueOf(maceCraftService.createdMaceCount()),
                    "pending", String.valueOf(maceCraftService.pendingMaceCount()),
                    "total", String.valueOf(maceCraftService.reservedMaceCount())));
            case "remove" -> removePlayer(sender, args);
            case "clear" -> {
                int removed = maceCraftService.clearSlots();
                messages.send(sender, "command-clear", Map.of("removed", String.valueOf(removed)));
            }
            default -> sendUsage(sender);
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("bmace.admin")) {
            return List.of();
        }

        if (args.length == 1) {
            return filter(List.of("reload", "status", "remove", "clear"), args[0]);
        }

        return List.of();
    }

    private void removePlayer(CommandSender sender, String[] args) {
        if (args.length < 2) {
            messages.send(sender, "command-remove-usage", Map.of());
            return;
        }

        int removed = maceCraftService.removePlayerSlot(args[1]);
        if (removed == 0) {
            messages.send(sender, "command-remove-missing", Map.of("player", args[1]));
            return;
        }

        messages.send(sender, "command-remove", Map.of(
                "player", args[1],
                "removed", String.valueOf(removed)));
    }

    private void sendUsage(CommandSender sender) {
        messages.send(sender, "command-usage", Map.of());
    }

    private List<String> filter(List<String> options, String prefix) {
        List<String> matches = new ArrayList<>();
        String normalizedPrefix = prefix.toLowerCase(Locale.ROOT);
        for (String option : options) {
            if (option.startsWith(normalizedPrefix)) {
                matches.add(option);
            }
        }
        return matches;
    }
}
