package com.sourcegames.listener;

import com.sourcegames.SourceGamesPlugin;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockSpreadEvent;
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
        if (inArena(e.getLocation())) e.setCancelled(true);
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
    public void onBurn(BlockBurnEvent e) {
        if (inArena(e.getBlock().getLocation())) e.setCancelled(true);
    }

    @EventHandler
    public void onSpread(BlockSpreadEvent e) {
        if (inArena(e.getBlock().getLocation())) e.setCancelled(true);
    }

    @EventHandler
    public void onFade(BlockFadeEvent e) {
        if (inArena(e.getBlock().getLocation())) e.setCancelled(true);
    }

    @EventHandler
    public void onGrow(BlockGrowEvent e) {
        if (inArena(e.getBlock().getLocation())) e.setCancelled(true);
    }

    @EventHandler
    public void onFlow(BlockFromToEvent e) {
        if (inArena(e.getBlock().getLocation()) || inArena(e.getToBlock().getLocation())) e.setCancelled(true);
    }

    @EventHandler
    public void onPistonExtend(BlockPistonExtendEvent e) {
        if (inArena(e.getBlock().getLocation())
                || e.getBlocks().stream().anyMatch(b -> inArena(b.getLocation()))) e.setCancelled(true);
    }

    @EventHandler
    public void onPistonRetract(BlockPistonRetractEvent e) {
        if (inArena(e.getBlock().getLocation())
                || e.getBlocks().stream().anyMatch(b -> inArena(b.getLocation()))) e.setCancelled(true);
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
