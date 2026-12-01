package com.sourcegames.core;

import com.sourcegames.SourceGamesPlugin;
import com.sourcegames.arena.Arena;
import com.sourcegames.reward.RewardService;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** Ciclo de eventos: selección, inscripción, cuenta regresiva, partida y siguiente evento. */
public final class EventManager {

    public enum Phase { IDLE, SIGNUP, COUNTDOWN, RUNNING }

    private final SourceGamesPlugin plugin;
    private final Random random = new Random();
    private final Set<UUID> signups = new LinkedHashSet<>();
    private final BossBar bar = BossBar.bossBar(Component.empty(), 0f, BossBar.Color.BLUE, BossBar.Overlay.PROGRESS);

    private Phase phase = Phase.IDLE;
    private Arena arena;
    private GameSession session;
    private int timer;
    private int total;
    private int nextIn;
    private BukkitTask task;

    public EventManager(SourceGamesPlugin plugin) {
        this.plugin = plugin;
        this.nextIn = rollInterval();
    }

    public void start() {
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public void shutdown() {
        if (task != null) task.cancel();
        GameSession current = session;
        if (current != null) current.cancel("shutdown");
        hideBar();
    }

    private void tick() {
        GameSession current = session;
        if (current != null) {
            try {
                current.tick();
            } catch (RuntimeException ex) {
                plugin.getLogger().severe("Error en el minijuego " + current.arena().gameId() + ": " + ex);
                current.cancel("error");
            }
        }
        switch (phase) {
            case IDLE -> {
                if (plugin.getConfig().getBoolean("events.enabled", true) && --nextIn <= 0) {
                    Arena picked = pickArena();
                    if (picked != null) beginSignup(picked);
                    else nextIn = 60;
                }
            }
            case SIGNUP -> {
                if (--timer <= 0) endSignup();
                else refreshBar();
            }
            case COUNTDOWN -> {
                if (--timer <= 0) startSession();
                else {
                    countdownTick();
                    refreshBar();
                }
            }
            case RUNNING -> refreshBar();
        }
    }

    private Arena pickArena() {
        List<String> ids = new ArrayList<>();
        for (String id : plugin.games().enabledIds()) {
            if (!plugin.arenas().availableFor(id).isEmpty()) ids.add(id);
        }
        if (ids.isEmpty()) return null;
        List<Arena> options = plugin.arenas().availableFor(ids.get(random.nextInt(ids.size())));
        return options.get(random.nextInt(options.size()));
    }

    /** Inicia una inscripción manual. Si arena es null, elige una al azar. */
    public boolean adminStart(Arena requested) {
        if (phase != Phase.IDLE) return false;
        Arena target = requested != null ? requested : pickArena();
        return target != null && beginSignup(target);
    }

    private boolean beginSignup(Arena a) {
        if (phase != Phase.IDLE || !a.isAvailable()) return false;
        arena = a;
        arena.setBusy(true);
        phase = Phase.SIGNUP;
        total = plugin.getConfig().getInt("events.signup-seconds", 45);
        timer = total;
        signups.clear();

        String name = plugin.games().plainName(a.gameId());
        plugin.messages().broadcast("announce.global", "game", name);
        for (Player p : Bukkit.getOnlinePlayers()) {
            plugin.messages().title(p, "announce.global-title", "announce.global-subtitle", "game", name);
            plugin.sounds().play(p, "announce");
        }
        showBar();
        refreshBar();
        return true;
    }

    private void endSignup() {
        if (signups.size() < minPlayers()) {
            notifySignups("signup.minimum-not-met");
            resetIdle();
            return;
        }
        phase = Phase.COUNTDOWN;
        timer = plugin.getConfig().getInt("events.countdown-seconds", 5);
        refreshBar();
    }

    private void countdownTick() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!signups.contains(p.getUniqueId())) continue;
            p.sendActionBar(plugin.messages().get("countdown.action-bar", "seconds", timer));
            plugin.sounds().play(p, "countdown");
        }
    }

    private void startSession() {
        List<Player> players = new ArrayList<>();
        for (UUID id : signups) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && players.size() < arena.maxPlayers()) players.add(p);
        }
        if (players.size() < minPlayers()) {
            notifySignups("signup.minimum-not-met");
            resetIdle();
            return;
        }
        signups.clear();
        phase = Phase.RUNNING;
        try {
            session = new GameSession(plugin, arena);
            session.start(players);
        } catch (RuntimeException ex) {
            plugin.getLogger().severe("No se pudo iniciar el evento: " + ex);
            if (session != null) session.cancel("error");
            else resetIdle();
            return;
        }

        String name = plugin.games().plainName(arena.gameId());
        for (Player p : players) {
            plugin.messages().send(p, "start.message", "game", name);
            plugin.messages().title(p, "start.title", "start.subtitle", "game", name);
            plugin.sounds().play(p, "start");
        }
        refreshBar();
    }

    public void join(Player p) {
        if (sessionOf(p) != null || signups.contains(p.getUniqueId())) {
            plugin.messages().send(p, "signup.already");
            return;
        }
        if (phase != Phase.SIGNUP) {
            plugin.messages().send(p, "signup.closed");
            return;
        }
        if (signups.size() >= arena.maxPlayers()) {
            plugin.messages().send(p, "signup.full");
            return;
        }
        signups.add(p.getUniqueId());
        plugin.messages().send(p, "signup.joined", "game", plainGameName(),
                "count", signups.size(), "max", arena.maxPlayers());
        plugin.sounds().play(p, "signup");
        refreshBar();
    }

    public void leave(Player p) {
        if (signups.remove(p.getUniqueId())) {
            plugin.messages().send(p, "signup.left");
            refreshBar();
            return;
        }
        GameSession s = sessionOf(p);
        if (s != null) {
            s.eliminate(p);
            return;
        }
        plugin.messages().send(p, "signup.not-enrolled");
    }

    public boolean adminCancel() {
        if (session != null) {
            session.cancel("admin");
            return true;
        }
        if (phase == Phase.SIGNUP || phase == Phase.COUNTDOWN) {
            notifySignups("end.cancelled");
            resetIdle();
            return true;
        }
        return false;
    }

    public void onQuit(Player p) {
        signups.remove(p.getUniqueId());
        GameSession s = sessionOf(p);
        if (s != null) s.eliminate(p);
    }

    public void onJoin(Player p) {
        GameSession s = session;
        if (s != null && s.isParticipant(p.getUniqueId())) {
            p.setGameMode(GameMode.SPECTATOR);
            p.teleport(s.arena().lobby() != null ? s.arena().lobby() : s.arena().spawn(0));
            plugin.messages().send(p, "eliminated", "game", s.game().plainName());
            return;
        }
        PlayerSnapshot snap = plugin.pending().take(p.getUniqueId());
        if (snap != null) snap.restore(p);
    }

    public GameSession sessionOf(Player p) {
        GameSession s = session;
        return s != null && s.isParticipant(p.getUniqueId()) ? s : null;
    }

    /** Llamado por GameSession al cerrar una partida (ya restaurada). */
    public void onSessionClosed(MatchResult r) {
        session = null;
        resetIdle();

        for (UUID id : r.participants()) {
            Player p = Bukkit.getPlayer(id);
            boolean won = r.winners().contains(id);
            int position = won ? r.winners().indexOf(id) + 1 : 0;
            boolean rewardable = !r.cancelled() && plugin.games().config(r.gameId()).getBoolean("rewards-enabled", true);

            RewardService.Reward reward = rewardable ? plugin.rewards().grant(id, nameOf(id), position) : null;
            if (!r.cancelled()) {
                plugin.stats().recordMatch(id, nameOf(id), r.gameId(), won,
                        r.scores().getOrDefault(id, 0), reward == null ? 0 : reward.points());
            }
            if (p == null) continue;

            if (r.cancelled()) {
                plugin.messages().send(p, "timeout".equals(r.reason()) ? "end.timeout" : "end.cancelled",
                        "game", r.gameName());
                continue;
            }

            int points = reward == null ? 0 : reward.points();
            if (won) plugin.messages().title(p, "end.winner-title", "end.winner-subtitle", "points", points);
            else plugin.messages().title(p, "end.loser-title", "end.loser-subtitle");
            plugin.sounds().play(p, won ? "victory" : "defeat");

            if (reward != null && (reward.money() > 0 || reward.points() > 0)) {
                plugin.messages().send(p, "rewards.received",
                        "amount", Math.round(reward.money()), "points", reward.points());
                plugin.sounds().play(p, "reward");
            }
        }

        if (!r.cancelled() && !r.winners().isEmpty()) {
            plugin.messages().broadcast("end.winner-broadcast",
                    "winner", nameOf(r.winners().get(0)), "game", r.gameName());
        }
    }

    private void resetIdle() {
        if (arena != null && session == null) arena.setBusy(false);
        phase = Phase.IDLE;
        signups.clear();
        arena = null;
        nextIn = rollInterval();
        hideBar();
    }

    private void notifySignups(String key) {
        for (UUID id : new ArrayList<>(signups)) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) plugin.messages().send(p, key, "game", plainGameName());
        }
    }

    private int minPlayers() {
        return arena == null ? 2 : plugin.games().config(arena.gameId()).getInt("min-players", 2);
    }

    private int rollInterval() {
        int min = plugin.getConfig().getInt("events.interval-min-minutes", 15);
        int max = Math.max(min, plugin.getConfig().getInt("events.interval-max-minutes", 30));
        return (min + random.nextInt(max - min + 1)) * 60;
    }

    private static String nameOf(UUID id) {
        OfflinePlayer op = Bukkit.getOfflinePlayer(id);
        String name = op.getName();
        return name == null ? "?" : name;
    }

    // ---- Barra de progreso ----

    private boolean bossbarEnabled() {
        return plugin.getConfig().getBoolean("bossbar", true);
    }

    private void showBar() {
        if (!bossbarEnabled()) return;
        for (Player p : Bukkit.getOnlinePlayers()) p.showBossBar(bar);
    }

    private void hideBar() {
        for (Player p : Bukkit.getOnlinePlayers()) p.hideBossBar(bar);
    }

    private void refreshBar() {
        if (!bossbarEnabled() || phase == Phase.IDLE || arena == null) return;
        String name = plainGameName();
        String text;
        float progress;
        switch (phase) {
            case SIGNUP -> {
                text = "Inscripciones · " + name + " · " + signups.size() + "/" + arena.maxPlayers() + " · " + timer + "s";
                progress = total <= 0 ? 0f : (float) timer / total;
            }
            case COUNTDOWN -> {
                text = "Inicio de " + name + " en " + timer + "s";
                progress = 1f;
            }
            default -> {
                if (session == null) return;
                int max = Math.max(1, plugin.games().config(arena.gameId()).getInt("max-duration-seconds", 240));
                text = name + " · " + participantCount() + " jugando · " + session.elapsed() + "s";
                progress = 1f - (float) session.elapsed() / max;
            }
        }
        bar.name(Component.text(text));
        bar.progress(Math.max(0f, Math.min(1f, progress)));
    }

    // ---- Accesores para GUI y PlaceholderAPI ----

    public Phase phase() { return phase; }
    public int secondsLeft() { return timer; }
    public int signupCount() { return signups.size(); }
    public int maxPlayers() { return arena == null ? 0 : arena.maxPlayers(); }
    public int participantCount() { return session != null ? session.aliveCount() : signups.size(); }
    public String plainGameName() { return arena == null ? "-" : plugin.games().plainName(arena.gameId()); }
}
