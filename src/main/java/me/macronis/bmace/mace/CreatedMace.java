package me.macronis.bmace.mace;

import java.util.UUID;
import org.bukkit.Location;

public final class CreatedMace {
    private final UUID id;
    private final UUID playerId;
    private final String playerName;
    private final String worldName;
    private final int x;
    private final int y;
    private final int z;
    private final long createdAt;

    public CreatedMace(UUID id, UUID playerId, String playerName, Location location, long createdAt) {
        this(
                id,
                playerId,
                playerName,
                location.getWorld() == null ? "unknown" : location.getWorld().getName(),
                location.getBlockX(),
                location.getBlockY(),
                location.getBlockZ(),
                createdAt);
    }

    public CreatedMace(
            UUID id,
            UUID playerId,
            String playerName,
            String worldName,
            int x,
            int y,
            int z,
            long createdAt) {
        this.id = id;
        this.playerId = playerId;
        this.playerName = playerName;
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
        this.createdAt = createdAt;
    }

    public UUID id() {
        return id;
    }

    public UUID playerId() {
        return playerId;
    }

    public String playerName() {
        return playerName;
    }

    public String worldName() {
        return worldName;
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    public int z() {
        return z;
    }

    public long createdAt() {
        return createdAt;
    }
}
