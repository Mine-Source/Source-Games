package com.sourcegames.listener;

import com.sourcegames.SourceGamesPlugin;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.vehicle.VehicleCreateEvent;

/** Dentro de las arenas no aparecen mobs, no hay explosiones, fuego ni cambios de bloque por entidades. */
public final class ArenaGuardListener implements Listener {

    private final SourceGamesPlugin plugin;

    public ArenaGuardListener(SourceGamesPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean inArena(Location loc) {
        return loc != null && plugin.arenas().anyContaining(loc) != null;
    }

    @EventHandler
    public void onSpawn(CreatureSpawnEvent e) {
        if (e.getSpawnReason() != CreatureSpawnEvent.SpawnReason.CUSTOM && inArena(e.getLocation())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onExplode(EntityExplodeEvent e) {
        if (inArena(e.getLocation())) e.setCancelled(true);
    }

    @EventHandler
    public void onBlockExplode(BlockExplodeEvent e) {
        if (inArena(e.getBlock().getLocation())) e.setCancelled(true);
    }

    @EventHandler
    public void onIgnite(BlockIgniteEvent e) {
        if (inArena(e.getBlock().getLocation())) e.setCancelled(true);
    }

    @EventHandler
    public void onVehicle(VehicleCreateEvent e) {
        if (inArena(e.getVehicle().getLocation())) e.setCancelled(true);
    }

    @EventHandler
    public void onEntityBlock(EntityChangeBlockEvent e) {
        if (inArena(e.getBlock().getLocation())) e.setCancelled(true);
    }
}
