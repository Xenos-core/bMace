package me.macronis.bmace.listener;

import me.macronis.bmace.config.BMaceSettings;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ItemDespawnEvent;
import org.bukkit.event.entity.ItemSpawnEvent;

public final class MaceItemProtector implements Listener {
    private final BMaceSettings settings;

    public MaceItemProtector(BMaceSettings settings) {
        this.settings = settings;
    }

    public void protectLoadedMaces() {
        for (World world : Bukkit.getWorlds()) {
            for (Item item : world.getEntitiesByClass(Item.class)) {
                protect(item);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItemSpawn(ItemSpawnEvent event) {
        protect(event.getEntity());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onItemDespawn(ItemDespawnEvent event) {
        if (isMace(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Item item && isMace(item)) {
            event.setCancelled(true);
            protect(item);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityCombust(EntityCombustEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof Item item && isMace(item)) {
            event.setCancelled(true);
            protect(item);
        }
    }

    private void protect(Item item) {
        if (!isMace(item)) {
            return;
        }

        item.setGlowing(true);
        item.setInvulnerable(true);
        item.setFireTicks(0);
        item.setTicksLived(1);
    }

    private boolean isMace(Item item) {
        return item.getItemStack().getType() == settings.maceMaterial();
    }
}
