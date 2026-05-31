package me.macronis.bmace.mace;

import java.util.UUID;
import org.bukkit.Location;

public final class PendingMace {
    private final UUID id;
    private final UUID playerId;
    private final String playerName;
    private final Location location;
    private final long finishAt;
    private UUID itemDisplayId;
    private UUID textDisplayId;

    public PendingMace(
            UUID id,
            UUID playerId,
            String playerName,
            Location location,
            long finishAt,
            UUID itemDisplayId,
            UUID textDisplayId) {
        this.id = id;
        this.playerId = playerId;
        this.playerName = playerName;
        this.location = location;
        this.finishAt = finishAt;
        this.itemDisplayId = itemDisplayId;
        this.textDisplayId = textDisplayId;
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

    public Location location() {
        return location;
    }

    public long finishAt() {
        return finishAt;
    }

    public UUID itemDisplayId() {
        return itemDisplayId;
    }

    public UUID textDisplayId() {
        return textDisplayId;
    }

    public void setItemDisplayId(UUID itemDisplayId) {
        this.itemDisplayId = itemDisplayId;
    }

    public void setTextDisplayId(UUID textDisplayId) {
        this.textDisplayId = textDisplayId;
    }
}
