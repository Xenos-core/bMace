package me.macronis.bmace.mace;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import me.macronis.bmace.config.BMaceSettings;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class PendingMaceStore {
    private final JavaPlugin plugin;
    private final BMaceSettings settings;

    public PendingMaceStore(JavaPlugin plugin, BMaceSettings settings) {
        this.plugin = plugin;
        this.settings = settings;
    }

    public Map<UUID, PendingMace> load() {
        return loadPending();
    }

    public Map<UUID, PendingMace> loadPending() {
        Map<UUID, PendingMace> pendingMaces = new HashMap<>();
        YamlConfiguration database = YamlConfiguration.loadConfiguration(file());
        ConfigurationSection section = database.getConfigurationSection("pending");
        if (section == null) {
            return pendingMaces;
        }

        for (String key : section.getKeys(false)) {
            ConfigurationSection pendingSection = section.getConfigurationSection(key);
            if (pendingSection == null) {
                continue;
            }

            PendingMace pendingMace = readPendingMace(key, pendingSection);
            if (pendingMace != null) {
                pendingMaces.put(pendingMace.id(), pendingMace);
            }
        }

        return pendingMaces;
    }

    public Map<UUID, CreatedMace> loadCreated() {
        Map<UUID, CreatedMace> createdMaces = new HashMap<>();
        YamlConfiguration database = YamlConfiguration.loadConfiguration(file());
        ConfigurationSection section = database.getConfigurationSection("created");
        if (section == null) {
            return createdMaces;
        }

        for (String key : section.getKeys(false)) {
            ConfigurationSection createdSection = section.getConfigurationSection(key);
            if (createdSection == null) {
                continue;
            }

            CreatedMace createdMace = readCreatedMace(key, createdSection);
            if (createdMace != null) {
                createdMaces.put(createdMace.id(), createdMace);
            }
        }

        return createdMaces;
    }

    public void save(Collection<PendingMace> pendingMaces) {
        save(pendingMaces, loadCreated().values());
    }

    public void save(Collection<PendingMace> pendingMaces, Collection<CreatedMace> createdMaces) {
        YamlConfiguration database = new YamlConfiguration();

        for (PendingMace pendingMace : pendingMaces) {
            String path = "pending." + pendingMace.id();
            Location location = pendingMace.location();
            database.set(path + ".player-id", pendingMace.playerId().toString());
            database.set(path + ".player-name", pendingMace.playerName());
            database.set(path + ".world", location.getWorld() == null ? "" : location.getWorld().getName());
            database.set(path + ".x", location.getX());
            database.set(path + ".y", location.getY());
            database.set(path + ".z", location.getZ());
            database.set(path + ".yaw", location.getYaw());
            database.set(path + ".pitch", location.getPitch());
            database.set(path + ".finish-at", pendingMace.finishAt());
            database.set(path + ".item-display-id", uuidToString(pendingMace.itemDisplayId()));
            database.set(path + ".text-display-id", uuidToString(pendingMace.textDisplayId()));
        }

        for (CreatedMace createdMace : createdMaces) {
            String path = "created." + createdMace.id();
            database.set(path + ".player-id", createdMace.playerId().toString());
            database.set(path + ".player-name", createdMace.playerName());
            database.set(path + ".world", createdMace.worldName());
            database.set(path + ".x", createdMace.x());
            database.set(path + ".y", createdMace.y());
            database.set(path + ".z", createdMace.z());
            database.set(path + ".created-at", createdMace.createdAt());
        }

        try {
            File file = file();
            File parent = file.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                plugin.getLogger().warning("Could not create database folder.");
                return;
            }
            database.save(file);
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save mace database: " + exception.getMessage());
        }
    }

    private PendingMace readPendingMace(String key, ConfigurationSection section) {
        try {
            World world = Bukkit.getWorld(section.getString("world", ""));
            if (world == null) {
                plugin.getLogger().warning("Skipping pending mace " + key + " because its world is missing.");
                return null;
            }

            UUID id = UUID.fromString(key);
            return new PendingMace(
                    id,
                    UUID.fromString(section.getString("player-id")),
                    section.getString("player-name", "Unknown"),
                    new Location(
                            world,
                            section.getDouble("x"),
                            section.getDouble("y"),
                            section.getDouble("z"),
                            (float) section.getDouble("yaw"),
                            (float) section.getDouble("pitch")),
                    section.getLong("finish-at"),
                    readUuid(section, "item-display-id"),
                    readUuid(section, "text-display-id"));
        } catch (IllegalArgumentException exception) {
            plugin.getLogger().warning("Skipping invalid pending mace " + key + ": " + exception.getMessage());
            return null;
        }
    }

    private CreatedMace readCreatedMace(String key, ConfigurationSection section) {
        try {
            UUID id = UUID.fromString(key);
            return new CreatedMace(
                    id,
                    UUID.fromString(section.getString("player-id")),
                    section.getString("player-name", "Unknown"),
                    section.getString("world", "unknown"),
                    section.getInt("x"),
                    section.getInt("y"),
                    section.getInt("z"),
                    section.getLong("created-at"));
        } catch (IllegalArgumentException exception) {
            plugin.getLogger().warning("Skipping invalid created mace " + key + ": " + exception.getMessage());
            return null;
        }
    }

    private File file() {
        return new File(plugin.getDataFolder(), settings.databaseFileName());
    }

    private String uuidToString(UUID uuid) {
        return uuid == null ? null : uuid.toString();
    }

    private UUID readUuid(ConfigurationSection section, String key) {
        String value = section.getString(key);
        return value == null || value.isBlank() ? null : UUID.fromString(value);
    }
}
