package com.sourcegames.games;

import com.sourcegames.SourceGamesPlugin;
import com.sourcegames.core.GameSession;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;

import java.util.HashSet;
import java.util.Set;

/** TNT Run: el suelo bajo los jugadores desaparece tras un breve retraso. Último en pie gana. */
public final class TntRunGame extends MiniGame {

    private final Set<Location> scheduled = new HashSet<>();
    private final long breakDelay;

    public TntRunGame(SourceGamesPlugin plugin, GameSession session, ConfigurationSection cfg) {
        super(plugin, session, cfg);
        this.breakDelay = cfg.getLong("break-delay-ticks", 10L);
    }

    @Override
    public String id() { return "tntrun"; }

    @Override
    public void prepare(Player p) {
        p.setGameMode(GameMode.SURVIVAL);
        p.getInventory().clear();
        p.setFoodLevel(20);
        p.setSaturation(20f);
    }

    @Override
    public void onMove(Player p, PlayerMoveEvent e) {
        if (!session.isAlive(p.getUniqueId())) return;
        Block below = p.getLocation().clone().subtract(0, 0.2, 0).getBlock();
        if (below.getType().isAir() || !session.arena().contains(below.getLocation())) return;

        Location key = below.getLocation().toBlockLocation();
        if (!scheduled.add(key)) return;

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            scheduled.remove(key);
            if (!session.isRunning()) return;
            Block target = key.getBlock();
            if (!target.getType().isAir()) {
                session.recordBlock(target);
                target.setType(Material.AIR, false);
            }
        }, breakDelay);
    }
}
