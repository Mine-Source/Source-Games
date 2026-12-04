package com.sourcegames.stats;

import com.sourcegames.SourceGamesPlugin;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** Estadísticas persistentes en SQLite. Todo el I/O corre en un hilo dedicado. */
public final class StatsDatabase {

    public record Profile(int played, int wins, int losses, int score, int gamePoints, int streak, int bestStreak) {
        public static final Profile EMPTY = new Profile(0, 0, 0, 0, 0, 0, 0);
    }

    public record TopEntry(String name, int value) {}

    private final SourceGamesPlugin plugin;
    private final ExecutorService executor;
    private final Map<UUID, Profile> cache = new ConcurrentHashMap<>();
    private Connection connection;

    public StatsDatabase(SourceGamesPlugin plugin) {
        this.plugin = plugin;
        this.executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "SourceGames-Stats");
            t.setDaemon(true);
            return t;
        });
        try {
            File file = new File(plugin.getDataFolder(), plugin.getConfig().getString("stats.database-file", "stats.db"));
            file.getParentFile().mkdirs();
            connection = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
            try (Statement st = connection.createStatement()) {
                st.executeUpdate("CREATE TABLE IF NOT EXISTS players (uuid TEXT PRIMARY KEY, name TEXT, "
                        + "played INTEGER DEFAULT 0, wins INTEGER DEFAULT 0, losses INTEGER DEFAULT 0, "
                        + "score INTEGER DEFAULT 0, game_points INTEGER DEFAULT 0, "
                        + "streak INTEGER DEFAULT 0, best_streak INTEGER DEFAULT 0)");
                st.executeUpdate("CREATE TABLE IF NOT EXISTS game_stats (uuid TEXT, game TEXT, "
                        + "played INTEGER DEFAULT 0, wins INTEGER DEFAULT 0, score INTEGER DEFAULT 0, "
                        + "PRIMARY KEY (uuid, game))");
            }
        } catch (SQLException ex) {
            plugin.getLogger().severe("No se pudo abrir la base de datos de estadísticas: " + ex.getMessage());
        }
    }

    /** Registra una partida para un participante (asíncrono). */
    public void recordMatch(UUID id, String name, String gameId, boolean won, int score, int points) {
        runDb(() -> {
            if (connection == null) return;
            try {
                Profile before = load(id);
                int streak = won ? before.streak() + 1 : 0;
                Profile after = new Profile(
                        before.played() + 1,
                        before.wins() + (won ? 1 : 0),
                        before.losses() + (won ? 0 : 1),
                        before.score() + score,
                        before.gamePoints() + points,
                        streak,
                        Math.max(before.bestStreak(), streak));

                try (PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO players (uuid, name, played, wins, losses, score, game_points, streak, best_streak) "
                                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) "
                                + "ON CONFLICT(uuid) DO UPDATE SET name = excluded.name, played = excluded.played, "
                                + "wins = excluded.wins, losses = excluded.losses, score = excluded.score, "
                                + "game_points = excluded.game_points, streak = excluded.streak, "
                                + "best_streak = excluded.best_streak")) {
                    ps.setString(1, id.toString());
                    ps.setString(2, name);
                    ps.setInt(3, after.played());
                    ps.setInt(4, after.wins());
                    ps.setInt(5, after.losses());
                    ps.setInt(6, after.score());
                    ps.setInt(7, after.gamePoints());
                    ps.setInt(8, after.streak());
                    ps.setInt(9, after.bestStreak());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO game_stats (uuid, game, played, wins, score) VALUES (?, ?, 1, ?, ?) "
                                + "ON CONFLICT(uuid, game) DO UPDATE SET played = played + 1, "
                                + "wins = wins + excluded.wins, score = score + excluded.score")) {
                    ps.setString(1, id.toString());
                    ps.setString(2, gameId);
                    ps.setInt(3, won ? 1 : 0);
                    ps.setInt(4, score);
                    ps.executeUpdate();
                }
                cache.put(id, after);
            } catch (SQLException ex) {
                plugin.getLogger().warning("Error guardando estadísticas: " + ex.getMessage());
            }
        });
    }

    private void runDb(Runnable task) {
        if (plugin.getConfig().getBoolean("stats.async", true)) executor.execute(task);
        else task.run();
    }

    public CompletableFuture<Profile> profile(UUID id) {
        return CompletableFuture.supplyAsync(() -> load(id), executor);
    }

    /** Precarga el perfil en memoria (para PlaceholderAPI). */
    public void warm(UUID id) {
        executor.execute(() -> cache.put(id, load(id)));
    }

    public Profile cached(UUID id) {
        return cache.getOrDefault(id, Profile.EMPTY);
    }

    /** Ranking. gameId null = global. metric: wins, score, points, played. */
    public CompletableFuture<List<TopEntry>> top(String gameId, String metric, int limit) {
        return CompletableFuture.supplyAsync(() -> queryTop(gameId, metric, limit), executor);
    }

    private Profile load(UUID id) {
        if (connection == null) return Profile.EMPTY;
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT played, wins, losses, score, game_points, streak, best_streak FROM players WHERE uuid = ?")) {
            ps.setString(1, id.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Profile.EMPTY;
                return new Profile(rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getInt(4),
                        rs.getInt(5), rs.getInt(6), rs.getInt(7));
            }
        } catch (SQLException ex) {
            plugin.getLogger().warning("Error leyendo estadísticas: " + ex.getMessage());
            return Profile.EMPTY;
        }
    }

    private List<TopEntry> queryTop(String gameId, String metric, int limit) {
        List<TopEntry> out = new ArrayList<>();
        if (connection == null) return out;
        String sql;
        if (gameId == null) {
            String column = switch (metric) {
                case "score" -> "score";
                case "played" -> "played";
                case "points" -> "game_points";
                default -> "wins";
            };
            sql = "SELECT name, " + column + " AS v FROM players ORDER BY v DESC, name ASC LIMIT ?";
        } else {
            String column = switch (metric) {
                case "score" -> "score";
                case "played" -> "played";
                default -> "wins";
            };
            sql = "SELECT p.name AS name, g." + column + " AS v FROM game_stats g "
                    + "JOIN players p ON p.uuid = g.uuid WHERE g.game = ? ORDER BY v DESC, name ASC LIMIT ?";
        }
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            if (gameId == null) {
                ps.setInt(1, limit);
            } else {
                ps.setString(1, gameId);
                ps.setInt(2, limit);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(new TopEntry(rs.getString("name"), rs.getInt("v")));
            }
        } catch (SQLException ex) {
            plugin.getLogger().warning("Error consultando ranking: " + ex.getMessage());
        }
        return out;
    }

    public void close() {
        executor.shutdown();
        try {
            executor.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
        try {
            if (connection != null) connection.close();
        } catch (SQLException ignored) {
            // cierre silencioso
        }
    }
}
