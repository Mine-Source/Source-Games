package com.sourcegames.games;

import com.sourcegames.SourceGamesPlugin;
import com.sourcegames.core.GameSession;
import org.bukkit.GameMode;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

import java.util.List;
import java.util.UUID;

/** Boxing: 1 contra 1, cada golpe suma un punto. Gana quien llegue primero a los golpes objetivo. */
public final class BoxingGame extends MiniGame {

    private final int hitsToWin;

    public BoxingGame(SourceGamesPlugin plugin, GameSession session, ConfigurationSection cfg) {
        super(plugin, session, cfg);
        this.hitsToWin = cfg.getInt("hits-to-win", 100);
    }

    @Override
    public String id() { return "boxing"; }

    @Override
    public void prepare(Player p) {
        p.setGameMode(GameMode.SURVIVAL);
        p.getInventory().clear();
        p.setFoodLevel(20);
        p.setSaturation(20f);
    }

    /** Boxing es 1 contra 1: siempre 2 jugadores, sin importar lo que diga la configuración. */
    @Override
    public int maxPlayers() { return 2; }

    @Override
    public void onAttack(Player attacker, Player victim, EntityDamageByEntityEvent e) {
        if (!session.isRunning() || !session.isAlive(attacker.getUniqueId()) || !session.isAlive(victim.getUniqueId())) return;
        int hits = session.addScore(attacker.getUniqueId(), 1);
        if (hits >= hitsToWin) {
            session.finishSoon(List.of(attacker.getUniqueId()));
        }
    }

    @Override
    public List<UUID> onTimeLimit() {
        return session.topScorers();
    }
}
