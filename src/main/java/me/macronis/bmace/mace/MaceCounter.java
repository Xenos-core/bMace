package me.macronis.bmace.mace;

import java.util.HashSet;
import java.util.Set;
import me.macronis.bmace.config.BMaceSettings;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public final class MaceCounter {
    private final BMaceSettings settings;

    public MaceCounter(BMaceSettings settings) {
        this.settings = settings;
    }

    public boolean isMace(ItemStack itemStack) {
        return itemStack != null && itemStack.getType() == settings.maceMaterial();
    }

    public int countExistingMaces() {
        int count = 0;

        for (Player player : Bukkit.getOnlinePlayers()) {
            count += countMaces(player.getInventory());
            count += countMaces(player.getEnderChest());
        }

        for (World world : Bukkit.getWorlds()) {
            count += countDroppedMaces(world);
            count += countContainerMaces(world);
        }

        return count;
    }

    public int countMaces(Inventory inventory) {
        int count = 0;
        for (ItemStack item : inventory.getContents()) {
            count += countMaces(item);
        }
        return count;
    }

    public int countMaces(ItemStack itemStack) {
        if (!isMace(itemStack)) {
            return 0;
        }
        return Math.max(1, itemStack.getAmount());
    }

    private int countDroppedMaces(World world) {
        int count = 0;
        for (org.bukkit.entity.Item item : world.getEntitiesByClass(org.bukkit.entity.Item.class)) {
            count += countMaces(item.getItemStack());
        }
        return count;
    }

    private int countContainerMaces(World world) {
        int count = 0;
        Set<Chunk> loadedChunks = new HashSet<>(Set.of(world.getLoadedChunks()));

        for (Chunk chunk : loadedChunks) {
            for (BlockState tileEntity : chunk.getTileEntities()) {
                if (tileEntity instanceof Container container) {
                    count += countMaces(container.getInventory());
                }
            }
        }

        return count;
    }
}
