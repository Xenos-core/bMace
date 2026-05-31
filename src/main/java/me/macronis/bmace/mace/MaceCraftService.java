package me.macronis.bmace.mace;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import me.macronis.bmace.config.BroadcastService;
import me.macronis.bmace.config.BMaceSettings;
import me.macronis.bmace.config.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class MaceCraftService {
    private final JavaPlugin plugin;
    private final BMaceSettings settings;
    private final MessageService messages;
    private final BroadcastService broadcastService;
    private final PendingMaceStore store;
    private final Map<UUID, PendingMace> pendingMaces = new HashMap<>();
    private final Map<UUID, CreatedMace> createdMaces = new HashMap<>();
    private BukkitTask countdownTask;

    public MaceCraftService(
            JavaPlugin plugin,
            BMaceSettings settings,
            MessageService messages,
            BroadcastService broadcastService,
            PendingMaceStore store) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
        this.broadcastService = broadcastService;
        this.store = store;
    }

    public void enable() {
        pendingMaces.clear();
        createdMaces.clear();
        pendingMaces.putAll(store.loadPending());
        createdMaces.putAll(store.loadCreated());
        pendingMaces.values().forEach(this::spawnDisplays);
        countdownTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, settings.taskPeriodTicks());
    }

    public void disable() {
        if (countdownTask != null) {
            countdownTask.cancel();
        }

        pendingMaces.values().forEach(this::removeDisplays);
        saveDatabase();
    }

    public void reloadDatabase() {
        pendingMaces.values().forEach(this::removeDisplays);
        pendingMaces.clear();
        createdMaces.clear();
        pendingMaces.putAll(store.loadPending());
        createdMaces.putAll(store.loadCreated());
        pendingMaces.values().forEach(this::spawnDisplays);
    }

    public int reservedMaceCount() {
        return createdMaces.size() + pendingMaces.size();
    }

    public int createdMaceCount() {
        return createdMaces.size();
    }

    public int pendingMaceCount() {
        return pendingMaces.size();
    }

    public boolean hasPlayerMace(String playerName) {
        return createdMaces.values().stream().anyMatch(mace -> mace.playerName().equalsIgnoreCase(playerName))
                || pendingMaces.values().stream().anyMatch(mace -> mace.playerName().equalsIgnoreCase(playerName));
    }

    public int removePlayerSlot(String playerName) {
        int removed = removeCreatedByPlayer(playerName) + removePendingByPlayer(playerName);
        if (removed > 0) {
            saveDatabase();
        }
        return removed;
    }

    public int clearSlots() {
        int removed = createdMaces.size() + pendingMaces.size();
        pendingMaces.values().forEach(this::removeDisplays);
        createdMaces.clear();
        pendingMaces.clear();
        saveDatabase();
        return removed;
    }

    public void start(Player player) {
        UUID id = UUID.randomUUID();
        Location location = player.getLocation().toCenterLocation().add(0.0, settings.itemDisplayOffsetY(), 0.0);
        PendingMace pendingMace = new PendingMace(
                id,
                player.getUniqueId(),
                player.getName(),
                location,
                System.currentTimeMillis() + settings.craftSeconds() * 1000L,
                null,
                null);

        pendingMaces.put(id, pendingMace);
        spawnDisplays(pendingMace);
        saveDatabase();

        messages.send(player, "mace-craft-started", placeholders(pendingMace));
        broadcastService.announceMaceCraft(placeholders(pendingMace));
    }

    public boolean consumeOneRecipe(CraftingInventory inventory) {
        ItemStack[] matrix = inventory.getMatrix();
        boolean consumedAny = false;

        for (int slot = 0; slot < matrix.length; slot++) {
            ItemStack item = matrix[slot];
            if (item == null || item.getType().isAir()) {
                continue;
            }

            int newAmount = item.getAmount() - 1;
            if (newAmount <= 0) {
                matrix[slot] = null;
            } else {
                item.setAmount(newAmount);
            }
            consumedAny = true;
        }

        inventory.setMatrix(matrix);
        inventory.setResult(null);
        return consumedAny;
    }

    private void tick() {
        long now = System.currentTimeMillis();
        Set<UUID> finished = new HashSet<>();

        for (PendingMace pendingMace : pendingMaces.values()) {
            if (now >= pendingMace.finishAt()) {
                finish(pendingMace);
                finished.add(pendingMace.id());
                continue;
            }

            updateHologram(pendingMace);
        }

        if (!finished.isEmpty()) {
            finished.forEach(pendingMaces::remove);
            saveDatabase();
        }
    }

    private void finish(PendingMace pendingMace) {
        removeDisplays(pendingMace);

        Location dropLocation = pendingMace.location();
        World world = dropLocation.getWorld();
        if (world == null) {
            plugin.getLogger().warning("Could not drop finished mace for " + pendingMace.playerName() + " because the world is missing.");
            return;
        }

        world.dropItemNaturally(dropLocation, new ItemStack(settings.maceMaterial()));
        CreatedMace createdMace = new CreatedMace(
                pendingMace.id(),
                pendingMace.playerId(),
                pendingMace.playerName(),
                dropLocation,
                System.currentTimeMillis());
        createdMaces.put(createdMace.id(), createdMace);

        Player player = Bukkit.getPlayer(pendingMace.playerId());
        if (player != null) {
            messages.send(player, "mace-craft-finished", placeholders(pendingMace));
        }
    }

    private void spawnDisplays(PendingMace pendingMace) {
        Location location = pendingMace.location();
        World world = location.getWorld();
        if (world == null) {
            return;
        }

        removeEntity(pendingMace.itemDisplayId());
        removeEntity(pendingMace.textDisplayId());

        ItemDisplay itemDisplay = world.spawn(location, ItemDisplay.class, display -> {
            display.setItemStack(new ItemStack(settings.maceMaterial()));
            display.setBillboard(Display.Billboard.CENTER);
        });

        TextDisplay textDisplay = world.spawn(location.clone().add(0.0, settings.hologramOffsetY() - settings.itemDisplayOffsetY(), 0.0), TextDisplay.class, display -> {
            display.setBillboard(Display.Billboard.CENTER);
            display.setSeeThrough(settings.hologramSeeThrough());
            display.text(messages.hologram(placeholders(pendingMace)));
        });

        pendingMace.setItemDisplayId(itemDisplay.getUniqueId());
        pendingMace.setTextDisplayId(textDisplay.getUniqueId());
        saveDatabase();
    }

    private void updateHologram(PendingMace pendingMace) {
        Entity entity = getEntity(pendingMace.textDisplayId());
        if (entity instanceof TextDisplay textDisplay) {
            textDisplay.text(messages.hologram(placeholders(pendingMace)));
        }
    }

    private Map<String, String> placeholders(PendingMace pendingMace) {
        long secondsLeft = Math.max(0L, (pendingMace.finishAt() - System.currentTimeMillis() + 999L) / 1000L);
        long minutes = secondsLeft / 60L;
        long seconds = secondsLeft % 60L;

        Location location = pendingMace.location();
        World world = location.getWorld();

        return Map.of(
                "player", pendingMace.playerName(),
                "limit", String.valueOf(settings.maceLimit()),
                "time", String.format("%02d:%02d", minutes, seconds),
                "seconds", String.valueOf(secondsLeft),
                "world", world == null ? "unknown" : world.getName(),
                "x", String.valueOf(location.getBlockX()),
                "y", String.valueOf(location.getBlockY()),
                "z", String.valueOf(location.getBlockZ()));
    }

    private void removeDisplays(PendingMace pendingMace) {
        removeEntity(pendingMace.itemDisplayId());
        removeEntity(pendingMace.textDisplayId());
        pendingMace.setItemDisplayId(null);
        pendingMace.setTextDisplayId(null);
    }

    private Entity getEntity(UUID entityId) {
        if (entityId == null) {
            return null;
        }

        for (World world : Bukkit.getWorlds()) {
            Entity entity = world.getEntity(entityId);
            if (entity != null) {
                return entity;
            }
        }

        return null;
    }

    private void removeEntity(UUID entityId) {
        Entity entity = getEntity(entityId);
        if (entity != null) {
            entity.remove();
        }
    }

    private int removeCreatedByPlayer(String playerName) {
        Set<UUID> removed = new HashSet<>();
        for (CreatedMace createdMace : createdMaces.values()) {
            if (createdMace.playerName().equalsIgnoreCase(playerName)) {
                removed.add(createdMace.id());
            }
        }

        removed.forEach(createdMaces::remove);
        return removed.size();
    }

    private int removePendingByPlayer(String playerName) {
        Set<UUID> removed = new HashSet<>();
        for (PendingMace pendingMace : pendingMaces.values()) {
            if (pendingMace.playerName().equalsIgnoreCase(playerName)) {
                removeDisplays(pendingMace);
                removed.add(pendingMace.id());
            }
        }

        removed.forEach(pendingMaces::remove);
        return removed.size();
    }

    private void saveDatabase() {
        store.save(pendingMaces.values(), createdMaces.values());
    }
}
