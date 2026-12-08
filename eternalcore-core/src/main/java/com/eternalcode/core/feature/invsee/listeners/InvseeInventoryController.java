package com.eternalcode.core.feature.invsee.listeners;

import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
import com.eternalcode.commons.scheduler.Scheduler;
import com.eternalcode.core.feature.invsee.InvseeService;
import com.eternalcode.core.injector.annotations.Inject;
import com.eternalcode.core.injector.annotations.component.Controller;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemBreakEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;

/**
 * Event priorities:
 * <ul>
 *     <li>HIGHEST - events that can be cancelled when the inspected inventory is blocked. Runs after other plugins,
 *     so only actions that would really change the inventory are handled (together with ignoreCancelled).</li>
 *     <li>MONITOR - events that only observe a change that already happened and never modify the event.</li>
 *     <li>LOWEST - death, the inspection has to be closed and its changes applied to the drops
 *     before other plugins read or modify them.</li>
 * </ul>
 */
@Controller
public class InvseeInventoryController implements Listener {

    private final InvseeService invseeService;
    private final Scheduler scheduler;

    @Inject
    InvseeInventoryController(InvseeService invseeService, Scheduler scheduler) {
        this.invseeService = invseeService;
        this.scheduler = scheduler;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    void onDrop(PlayerDropItemEvent event) {
        this.handleChange(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player) {
            this.handleChange(player, event);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    void onClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            this.handleChange(player, event);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    void onDrag(InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            this.handleChange(player, event);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    void onConsume(PlayerItemConsumeEvent event) {
        this.handleChange(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    void onBlockPlace(BlockPlaceEvent event) {
        this.handleChange(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    void onSwapHands(PlayerSwapHandItemsEvent event) {
        this.handleChange(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    void onItemDamage(PlayerItemDamageEvent event) {
        this.handleChange(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    void onInteract(PlayerInteractEvent event) {
        this.handleChange(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    void onInteractEntity(PlayerInteractEntityEvent event) {
        this.handleChange(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onItemBreak(PlayerItemBreakEvent event) {
        this.scheduleRefresh(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onArmorChange(PlayerArmorChangeEvent event) {
        this.scheduleRefresh(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    void onDeath(PlayerDeathEvent event) {
        this.invseeService.closeInspectionsOnDeath(event);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onQuit(PlayerQuitEvent event) {
        this.invseeService.closeInspections(event.getPlayer().getUniqueId());
    }

    private void handleChange(Player target, Cancellable event) {
        if (this.invseeService.isInventoryBlocked(target.getUniqueId())) {
            event.setCancelled(true);
            return;
        }

        this.scheduleRefresh(target);
    }

    private void scheduleRefresh(Player target) {
        UUID targetUuid = target.getUniqueId();

        if (!this.invseeService.isBeingInspected(targetUuid)) {
            return;
        }

        this.scheduler.run(() -> this.invseeService.refreshInspection(targetUuid));
    }
}
