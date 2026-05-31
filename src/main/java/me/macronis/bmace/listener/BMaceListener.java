package me.macronis.bmace.listener;

import java.util.Map;
import me.macronis.bmace.config.BMaceSettings;
import me.macronis.bmace.config.MessageService;
import me.macronis.bmace.mace.MaceCounter;
import me.macronis.bmace.mace.MaceCraftService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.ItemStack;

public final class BMaceListener implements Listener {
    private final BMaceSettings settings;
    private final MessageService messages;
    private final MaceCraftService maceCraftService;
    private final MaceCounter counter;

    public BMaceListener(
            BMaceSettings settings,
            MessageService messages,
            MaceCraftService maceCraftService,
            MaceCounter counter) {
        this.settings = settings;
        this.messages = messages;
        this.maceCraftService = maceCraftService;
        this.counter = counter;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        ItemStack result = event.getInventory().getResult();
        if (result == null) {
            return;
        }

        if (settings.disableCrafter() && result.getType() == Material.CRAFTER) {
            event.getInventory().setResult(null);
            return;
        }

        if (counter.isMace(result) && maceCraftService.reservedMaceCount() >= settings.maceLimit()) {
            event.getInventory().setResult(null);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        ItemStack result = event.getRecipe().getResult();
        if (settings.disableCrafter() && result.getType() == Material.CRAFTER) {
            event.setCancelled(true);
            messages.send(event.getWhoClicked(), "crafter-disabled", Map.of());
            return;
        }

        if (!counter.isMace(result)) {
            return;
        }

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (maceCraftService.reservedMaceCount() >= settings.maceLimit()) {
            messages.send(player, "mace-limit-reached", limitPlaceholder());
            return;
        }

        if (maceCraftService.hasPlayerMace(player.getName())) {
            messages.send(player, "player-mace-limit-reached", Map.of("player", player.getName()));
            return;
        }

        if (!(event.getInventory() instanceof CraftingInventory craftingInventory)) {
            return;
        }

        if (!maceCraftService.consumeOneRecipe(craftingInventory)) {
            messages.send(player, "recipe-missing", Map.of());
            return;
        }

        player.updateInventory();
        maceCraftService.start(player);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHeavyCorePickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        if (event.getItem().getItemStack().getType() != Material.HEAVY_CORE) {
            return;
        }

        messages.broadcast("heavy-core-obtained", Map.of("player", player.getName()));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCrafterPlace(BlockPlaceEvent event) {
        if (!settings.disableCrafter() || event.getBlockPlaced().getType() != Material.CRAFTER) {
            return;
        }

        event.setCancelled(true);
        messages.send(event.getPlayer(), "crafter-disabled", Map.of());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCrafterInteract(PlayerInteractEvent event) {
        if (!settings.disableCrafter()
                || event.getClickedBlock() == null
                || event.getClickedBlock().getType() != Material.CRAFTER) {
            return;
        }

        event.setCancelled(true);
        messages.send(event.getPlayer(), "crafter-disabled", Map.of());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCrafterCraft(CrafterCraftEvent event) {
        if (settings.disableCrafter()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryMove(InventoryClickEvent event) {
        int incomingMaces = counter.countMaces(event.getCursor()) + counter.countMaces(event.getCurrentItem());
        if (incomingMaces == 0 || maceCraftService.reservedMaceCount() <= settings.maceLimit()) {
            return;
        }

        event.setCancelled(true);
        messages.send(event.getWhoClicked(), "mace-limit-reached", limitPlaceholder());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCreativeMaceCreate(InventoryCreativeEvent event) {
        ItemStack cursor = event.getCursor();
        if (!counter.isMace(cursor)) {
            return;
        }

        if (maceCraftService.reservedMaceCount() + counter.countMaces(cursor) > settings.maceLimit()) {
            event.setCancelled(true);
            messages.send(event.getWhoClicked(), "mace-limit-reached", limitPlaceholder());
        }
    }

    private Map<String, String> limitPlaceholder() {
        return Map.of("limit", String.valueOf(settings.maceLimit()));
    }
}
