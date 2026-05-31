package me.macronis.bmace;

import me.macronis.bmace.command.BMaceCommand;
import me.macronis.bmace.config.BMaceSettings;
import me.macronis.bmace.config.BroadcastService;
import me.macronis.bmace.config.MessageService;
import me.macronis.bmace.listener.BMaceListener;
import me.macronis.bmace.listener.MaceItemProtector;
import me.macronis.bmace.mace.MaceCraftService;
import me.macronis.bmace.mace.MaceCounter;
import me.macronis.bmace.mace.PendingMaceStore;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class BMacePlugin extends JavaPlugin {
    private BMaceSettings settings;
    private MessageService messages;
    private MaceCraftService maceCraftService;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        settings = new BMaceSettings(this);
        messages = new MessageService(settings);
        BroadcastService broadcastService = new BroadcastService(settings, messages);
        PendingMaceStore store = new PendingMaceStore(this, settings);
        MaceCounter counter = new MaceCounter(settings);
        MaceItemProtector itemProtector = new MaceItemProtector(settings);

        maceCraftService = new MaceCraftService(this, settings, messages, broadcastService, store);
        maceCraftService.enable();
        itemProtector.protectLoadedMaces();

        Bukkit.getPluginManager().registerEvents(
                new BMaceListener(settings, messages, maceCraftService, counter),
                this);
        Bukkit.getPluginManager().registerEvents(itemProtector, this);
        registerCommand();

        getLogger().info("bMace 1.0.3 enabled.");
    }

    @Override
    public void onDisable() {
        if (maceCraftService != null) {
            maceCraftService.disable();
        }
    }

    public void reloadPlugin() {
        reloadConfig();
        if (maceCraftService != null) {
            maceCraftService.reloadDatabase();
        }
    }

    private void registerCommand() {
        PluginCommand command = getCommand("bmace");
        if (command == null) {
            getLogger().warning("Command /bmace is missing from plugin.yml.");
            return;
        }

        BMaceCommand executor = new BMaceCommand(this, messages, maceCraftService);
        command.setExecutor(executor);
        command.setTabCompleter(executor);
    }
}
