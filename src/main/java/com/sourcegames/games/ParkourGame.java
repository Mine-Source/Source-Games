package com.sourcegames.games;

import com.sourcegames.SourceGamesPlugin;
import com.sourcegames.core.GameSession;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Parkour Race: el primero en llegar a la meta (arena.exit) gana. Caer devuelve al último checkpoint. */
public final class ParkourGame extends MiniGame {

    private final Map<UUID, Location> checkpoints = new HashMap<>();

    public ParkourGame(SourceGamesPlugin plugin, GameSession session, ConfigurationSection cfg) {
        super(plugin, session, cfg);
    }

    @Override
    public String id() { return "parkour"; }

    @Override
    public boolean endsWhenOneLeft() { return false; }

    @Override
    public void prepare(Player p) {
        p.setGameMode(GameMode.SURVIVAL);
        p.getInventory().clear();
        p.setAllowFlight(false);
        p.setFlying(false);
        checkpoints.put(p.getUniqueId(), p.getLocation().clone());
    }

    @Override
    public void onMove(Player p, PlayerMoveEvent e) {
        Location to = e.getTo();
        if (to == null) return;

        for (Location cp : session.arena().checkpoints()) {
            if (sameWorld(cp, to) && cp.distanceSquared(to) <= 4) {
                checkpoints.put(p.getUniqueId(), cp.clone());
            }
        }

        Location exit = session.arena().exit();
        if (exit != null && sameWorld(exit, to) && exit.distanceSquared(to) <= 4 && session.isRunning()) {
            session.finishSoon(List.of(p.getUniqueId()));
        }
    }

    @Override
    public void onFall(Player p) {
        switch (cfg.getString("fall-action", "checkpoint")) {
            case "eliminate" -> session.eliminate(p);
            case "spawn" -> resetTo(p, session.arena().spawn(0));
            default -> resetTo(p, checkpoints.getOrDefault(p.getUniqueId(), session.arena().spawn(0)));
        }
    }

    @Override
    public List<UUID> onTimeLimit() {
        return List.of();
    }
}
