package com.sourcegames.listener;

import com.sourcegames.SourceGamesPlugin;
import com.sourcegames.core.GameSession;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

/** Reenvía eventos de Bukkit a la partida activa del jugador y protege las arenas. */
public final class GameListener implements Listener {

    private final SourceGamesPlugin plugin;

    public GameListener(SourceGamesPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        GameSession s = plugin.events().sessionOf(e.getPlayer());
        if (s == null || !s.isAlive(e.getPlayer().getUniqueId())) return;
        s.game().onMove(e.getPlayer(), e);
    }

    @EventHandler
    public void onAttack(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player victim)) return;
        Player attacker = attackerOf(e);
        GameSession victimSession = plugin.events().sessionOf(victim);
        GameSession attackerSession = attacker == null ? null : plugin.events().sessionOf(attacker);
        if (victimSession == null && attackerSession == null) return;

        boolean sameMatch = victimSession != null && victimSession == attackerSession;
        if (!sameMatch
                || !victimSession.isAlive(victim.getUniqueId())
                || !victimSession.isAlive(attacker.getUniqueId())) {
            e.setCancelled(true);
            return;
        }
        victimSession.game().onAttack(attacker, victim, e);
    }

    @EventHandler
    public void onEnvironmentDamage(EntityDamageEvent e) {
        if (e instanceof EntityDamageByEntityEvent) return;
        if (!(e.getEntity() instanceof Player p)) return;
        GameSession s = plugin.events().sessionOf(p);
        if (s == null) return;
        if (!s.isAlive(p.getUniqueId())) {
            e.setCancelled(true);
            return;
        }
        s.game().onEnvironmentDamage(p, e);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        GameSession s = plugin.events().sessionOf(e.getEntity());
        if (s == null) return;
        s.game().onDeath(e.getEntity(), e);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        GameSession s = plugin.events().sessionOf(e.getPlayer());
        if (s == null) return;
        s.game().onRespawn(e.getPlayer(), e);
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        if (isAdminBuilder(p)) return;
        GameSession s = plugin.events().sessionOf(p);
        if (s == null) {
            if (plugin.arenas().anyContaining(e.getBlock().getLocation()) != null) e.setCancelled(true);
            return;
        }
        if (!s.isAlive(p.getUniqueId()) || !s.arena().contains(e.getBlock().getLocation())) {
            e.setCancelled(true);
            return;
        }
        s.game().onBlockBreak(p, e);
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        Player p = e.getPlayer();
        if (isAdminBuilder(p)) return;
        GameSession s = plugin.events().sessionOf(p);
        if (s == null) {
            if (plugin.arenas().anyContaining(e.getBlock().getLocation()) != null) e.setCancelled(true);
            return;
        }
        if (!s.isAlive(p.getUniqueId()) || !s.arena().contains(e.getBlock().getLocation())) {
            e.setCancelled(true);
            return;
        }
        s.game().onBlockPlace(p, e);
    }

    @EventHandler
    public void onFood(FoodLevelChangeEvent e) {
        if (e.getEntity() instanceof Player p && plugin.events().sessionOf(p) != null) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        if (plugin.events().sessionOf(e.getPlayer()) != null) e.setCancelled(true);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        plugin.stats().warm(e.getPlayer().getUniqueId());
        plugin.events().onJoin(e.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        plugin.events().onQuit(e.getPlayer());
    }

    /** El admin puede construir libremente cuando no está jugando (para armar suelos y arenas). */
    private boolean isAdminBuilder(Player p) {
        return p.hasPermission("sourcegames.admin") && plugin.events().sessionOf(p) == null;
    }

    private static Player attackerOf(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof Player p) return p;
        if (e.getDamager() instanceof Projectile proj && proj.getShooter() instanceof Player p) return p;
        return null;
    }
}
