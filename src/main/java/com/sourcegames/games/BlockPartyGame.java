package com.sourcegames.games;

import com.sourcegames.SourceGamesPlugin;
import com.sourcegames.core.GameSession;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;

/**
 * Block Party: en cada ronda aparece un color objetivo. Al terminar la ronda, los bloques que no
 * son del color se eliminan y quien se quede sin suelo cae. Las rondas se acortan progresivamente.
 */
public final class BlockPartyGame extends MiniGame {

    private final List<Material> colors = new ArrayList<>();
    private final int baseRoundSeconds;
    private final int minRoundSeconds;
    private final Random random = new Random();

    private int round;
    private int roundLeft;
    private Material target;
    private boolean roundActive;

    public BlockPartyGame(SourceGamesPlugin plugin, GameSession session, ConfigurationSection cfg) {
        super(plugin, session, cfg);
        for (String name : cfg.getStringList("colors")) {
            Material m = Material.matchMaterial(name);
            if (m != null) colors.add(m);
        }
        if (colors.isEmpty()) colors.add(Material.WHITE_WOOL);
        this.baseRoundSeconds = cfg.getInt("round-seconds", 10);
        this.minRoundSeconds = cfg.getInt("rounds-min-seconds-floor", 3);
    }

    @Override
    public String id() { return "blockparty"; }

    @Override
    public void prepare(Player p) {
        p.setGameMode(GameMode.SURVIVAL);
        p.getInventory().clear();
    }

    @Override
    public void onStart() {
        startRound();
    }

    @Override
    public void onSecond(int elapsed) {
        if (!roundActive) return;
        roundLeft--;
        if (roundLeft <= 0) endRound();
    }

    private void startRound() {
        if (!session.isRunning()) return;
        round++;
        roundLeft = Math.max(minRoundSeconds, baseRoundSeconds - (round - 1));
        target = colors.get(random.nextInt(colors.size()));

        List<Block> solid = new ArrayList<>();
        for (Block b : session.arena().floorBlocks()) {
            if (b.getType().isAir()) continue;
            session.recordBlock(b);
            b.setType(colors.get(random.nextInt(colors.size())), false);
            solid.add(b);
        }
        if (solid.isEmpty()) {
            session.finishSoon(List.of());
            return;
        }
        solid.get(random.nextInt(solid.size())).setType(target, false);

        String name = target.name().replace("_WOOL", "").toLowerCase(Locale.ROOT);
        for (UUID id : session.aliveIds()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                p.sendActionBar(plugin.messages().parse(
                        "<gradient:#f9f586:#f5b400><bold>Busca: " + name + "</bold></gradient>"));
            }
        }
        roundActive = true;
    }

    private void endRound() {
        roundActive = false;
        int remaining = 0;
        for (Block b : session.arena().floorBlocks()) {
            if (b.getType().isAir()) continue;
            if (b.getType() == target) {
                remaining++;
            } else {
                session.recordBlock(b);
                b.setType(Material.AIR, false);
            }
        }
        if (remaining == 0) {
            // No queda ningún bloque del color: todos caen a la vez, así que es empate.
            session.finishSoon(List.of());
            return;
        }
        Bukkit.getScheduler().runTaskLater(plugin, this::startRound, 40L);
    }

    @Override
    public void onCleanup() {
        roundActive = false;
    }
}
