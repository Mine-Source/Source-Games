package com.sourcegames.core;

import com.sourcegames.SourceGamesPlugin;
import com.sourcegames.arena.Arena;
import com.sourcegames.games.MiniGame;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Una partida en curso: participantes, estado original, bloques modificados y puntuaciones. */
public final class GameSession {

    private final SourceGamesPlugin plugin;
    private final Arena arena;
    private final MiniGame game;
    private final Map<UUID, PlayerSnapshot> snapshots = new LinkedHashMap<>();
    private final Set<UUID> alive = new LinkedHashSet<>();
    private final Map<UUID, Integer> scores = new HashMap<>();
    private final Map<Location, BlockData> changes = new LinkedHashMap<>();
    private BukkitTask fallCheck;
    private int elapsed;
    private boolean running;

    public GameSession(SourceGamesPlugin plugin, Arena arena) {
        this.plugin = plugin;
        this.arena = arena;
        this.game = plugin.games().create(arena.gameId(), this);
    }

    public Arena arena() { return arena; }
    public MiniGame game() { return game; }
    public boolean isRunning() { return running; }
    public int elapsed() { return elapsed; }

    /** Inicia la partida. entries: jugador -> estado original (capturado al inscribirse). */
    public void start(Map<UUID, PlayerSnapshot> entries) {
        running = true;
        arena.setBusy(true);
        List<Player> players = new ArrayList<>();
        for (Map.Entry<UUID, PlayerSnapshot> e : entries.entrySet()) {
            Player p = Bukkit.getPlayer(e.getKey());
            if (p == null) continue;
            snapshots.put(e.getKey(), e.getValue());
            plugin.pending().save(e.getKey(), e.getValue());
            alive.add(e.getKey());
            players.add(p);
        }
        int index = 0;
        for (Player p : players) {
            p.teleport(arena.spawn(index++));
            game.prepare(p);
        }
        game.onStart();
        fallCheck = Bukkit.getScheduler().runTaskTimer(plugin, this::checkFalls, 5L, 5L);
    }

    /** Llamado cada segundo por EventManager. */
    public void tick() {
        if (!running) return;
        elapsed++;
        game.onSecond(elapsed);
        if (!running) return;
        if (alive.isEmpty()) {
            cancel("empty");
            return;
        }
        if (elapsed >= game.maxDurationSeconds()) {
            List<UUID> winners = game.onTimeLimit();
            if (winners.isEmpty()) cancel("timeout");
            else finish(winners);
        }
    }

    public void eliminate(Player p) {
        if (!running || !alive.remove(p.getUniqueId())) return;
        plugin.messages().send(p, "eliminated", "game", game.plainName());
        plugin.sounds().play(p, "eliminated");
        p.setGameMode(GameMode.SPECTATOR);
        Location back = plugin.lobbyFor(arena);
        p.teleport(back != null ? back : arena.spawn(0));
        if (game.endsWhenOneLeft() && alive.size() <= 1) {
            finishSoon(List.copyOf(alive));
        }
    }

    public void finish(List<UUID> winners) {
        close(winners, false, "finish");
    }

    public void finishSoon(List<UUID> winners) {
        List<UUID> copy = List.copyOf(winners);
        Bukkit.getScheduler().runTask(plugin, () -> finish(copy));
    }

    public void cancel(String reason) {
        close(List.of(), true, reason);
    }

    private void close(List<UUID> winners, boolean cancelled, String reason) {
        if (!running) return;
        running = false;
        if (fallCheck != null) fallCheck.cancel();
        game.onCleanup();
        List<UUID> participants = new ArrayList<>(snapshots.keySet());
        Map<UUID, Integer> finalScores = new HashMap<>(scores);
        restoreAll();
        plugin.events().onSessionClosed(new MatchResult(
                game.id(), game.plainName(), List.copyOf(winners), List.copyOf(participants),
                finalScores, cancelled, reason, elapsed));
    }

    private void restoreAll() {
        for (Map.Entry<Location, BlockData> entry : changes.entrySet()) {
            Location loc = entry.getKey();
            if (loc.getWorld() != null) loc.getBlock().setBlockData(entry.getValue(), false);
        }
        changes.clear();

        for (Map.Entry<UUID, PlayerSnapshot> entry : snapshots.entrySet()) {
            Player p = Bukkit.getPlayer(entry.getKey());
            if (p == null) continue; // se restaurará al volver a entrar (PendingStore)
            entry.getValue().restore(p);
            plugin.pending().remove(entry.getKey());
        }
        snapshots.clear();
        alive.clear();
        scores.clear();
        arena.setBusy(false);
    }

    public void recordBlock(Block block) {
        changes.putIfAbsent(block.getLocation(), block.getBlockData().clone());
    }

    public int addScore(UUID id, int delta) {
        return scores.merge(id, delta, Integer::sum);
    }

    public int score(UUID id) {
        return scores.getOrDefault(id, 0);
    }

    /** Devuelve al jugador con más puntos, o lista vacía si hay empate. */
    public List<UUID> topScorers() {
        int max = Integer.MIN_VALUE;
        for (UUID id : snapshots.keySet()) max = Math.max(max, score(id));
        List<UUID> top = new ArrayList<>();
        for (UUID id : snapshots.keySet()) {
            if (score(id) == max) top.add(id);
        }
        return top.size() == 1 ? top : List.of();
    }

    public boolean isAlive(UUID id) { return alive.contains(id); }
    public boolean isParticipant(UUID id) { return snapshots.containsKey(id); }
    public List<UUID> aliveIds() { return List.copyOf(alive); }
    public int aliveCount() { return alive.size(); }

    private void checkFalls() {
        if (!running) return;
        for (UUID id : new ArrayList<>(alive)) {
            Player p = Bukkit.getPlayer(id);
            if (p == null || !p.isOnline()) continue;
            if (p.getLocation().getY() < arena.floorY() - 1) {
                game.onFall(p);
            }
        }
    }

}
