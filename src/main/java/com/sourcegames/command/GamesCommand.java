package com.sourcegames.command;

import com.sourcegames.SourceGamesPlugin;
import com.sourcegames.arena.Arena;
import com.sourcegames.arena.ArenaManager;
import com.sourcegames.stats.StatsDatabase;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Comando /games y sus subcomandos de jugador y administración. */
public final class GamesCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBS = List.of("join", "leave", "lobby", "profile", "top", "admin", "help");
    private static final List<String> ADMIN_SUBS = List.of("start", "cancel", "toggle", "arena", "reload", "help");
    private static final List<String> ARENA_SUBS = List.of("create", "delete", "list", "setgame", "setlobby",
            "setexit", "addspawn", "clearspawns", "addcheckpoint", "pos1", "pos2", "setbounds", "enable", "disable");
    private static final List<String> METRICS = List.of("wins", "score", "points", "played");

    private final SourceGamesPlugin plugin;

    public GamesCommand(SourceGamesPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player p) plugin.menus().openMain(p);
            else plugin.messages().send(sender, "player-only");
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "join" -> asPlayer(sender, p -> plugin.events().join(p));
            case "leave" -> asPlayer(sender, p -> plugin.events().leave(p));
            case "profile" -> asPlayer(sender, this::profile);
            case "lobby" -> asPlayer(sender, pl -> {
                if (!plugin.sendToGlobalLobby(pl)) plugin.messages().send(pl, "no-global-lobby");
            });
            case "top" -> top(sender, args);
            case "admin" -> admin(sender, args);
            default -> help(sender);
        }
        return true;
    }

    private void asPlayer(CommandSender sender, Consumer<Player> action) {
        if (!(sender instanceof Player p)) {
            plugin.messages().send(sender, "player-only");
            return;
        }
        if (!p.hasPermission("sourcegames.use")) {
            plugin.messages().send(p, "no-permission");
            return;
        }
        action.accept(p);
    }

    private void profile(Player p) {
        plugin.stats().profile(p.getUniqueId()).thenAccept(pr -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (!p.isOnline()) return;
            plugin.messages().send(p, "stats.header");
            plugin.messages().send(p, "stats.line", "label", "Partidas", "value", pr.played());
            plugin.messages().send(p, "stats.line", "label", "Victorias", "value", pr.wins());
            plugin.messages().send(p, "stats.line", "label", "Derrotas", "value", pr.losses());
            plugin.messages().send(p, "stats.line", "label", "Puntuación", "value", pr.score());
            plugin.messages().send(p, "stats.line", "label", "GamePoints", "value", pr.gamePoints());
            plugin.messages().send(p, "stats.line", "label", "Racha actual", "value", pr.streak());
            plugin.messages().send(p, "stats.line", "label", "Mejor racha", "value", pr.bestStreak());
        }));
    }

    private void top(CommandSender sender, String[] args) {
        String metric = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "wins";
        String gameId = args.length > 2 ? args[2].toLowerCase(Locale.ROOT) : null;
        if (!METRICS.contains(metric)) {
            say(sender, "<gray>Uso: /games top <wins|score|points|played> [minijuego]");
            return;
        }
        if (gameId != null && !plugin.games().exists(gameId)) {
            say(sender, "<red>Minijuego desconocido.");
            return;
        }
        plugin.stats().top(gameId, metric, 10).thenAccept(list -> Bukkit.getScheduler().runTask(plugin, () -> {
            plugin.messages().send(sender, "stats.header");
            if (list.isEmpty()) {
                say(sender, "<gray>Aún no hay datos.");
                return;
            }
            int i = 1;
            for (StatsDatabase.TopEntry entry : list) {
                plugin.messages().send(sender, "stats.line",
                        "label", "#" + i++ + " " + entry.name(), "value", entry.value());
            }
        }));
    }

    private void admin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("sourcegames.admin")) {
            plugin.messages().send(sender, "no-permission");
            return;
        }
        if (args.length == 1) {
            if (sender instanceof Player p) plugin.menus().openAdmin(p);
            else help(sender);
            return;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "start" -> adminStart(sender, args);
            case "cancel" -> say(sender, plugin.events().adminCancel()
                    ? "<green>Evento cancelado." : "<gray>No hay evento activo.");
            case "toggle" -> toggle(sender, args);
            case "arena" -> arena(sender, args);
            case "reload" -> {
                plugin.reloadAll();
                say(sender, "<green>Configuración recargada.");
            }
            default -> help(sender);
        }
    }

    private void adminStart(CommandSender sender, String[] args) {
        Arena target = null;
        if (args.length > 2) {
            target = plugin.arenas().get(args[2]);
            if (target == null) {
                say(sender, "<red>Arena no encontrada.");
                return;
            }
        }
        boolean ok = plugin.events().adminStart(target);
        say(sender, ok ? "<green>Inscripciones abiertas." : "<red>No se puede iniciar ahora (evento activo o sin arenas listas).");
    }

    private void toggle(CommandSender sender, String[] args) {
        if (args.length < 3 || !plugin.games().exists(args[2].toLowerCase(Locale.ROOT))) {
            say(sender, "<gray>Uso: /games admin toggle <minijuego> <on|off>");
            return;
        }
        String id = args[2].toLowerCase(Locale.ROOT);
        if (args.length < 4) {
            say(sender, "<gray>" + id + " está " + (plugin.games().isEnabled(id) ? "<green>activo" : "<red>inactivo"));
            return;
        }
        boolean value = args[3].equalsIgnoreCase("on");
        plugin.games().setEnabled(id, value);
        say(sender, "<green>" + id + " " + (value ? "activado." : "desactivado."));
    }

    private void arena(CommandSender sender, String[] args) {
        if (args.length < 3) {
            say(sender, "<gray>Uso: /games admin arena <" + String.join("|", ARENA_SUBS) + "> [nombre] [valor]");
            return;
        }
        String op = args[2].toLowerCase(Locale.ROOT);
        ArenaManager am = plugin.arenas();

        if (op.equals("list")) {
            if (am.all().isEmpty()) say(sender, "<gray>No hay arenas creadas.");
            for (Arena a : am.all()) {
                say(sender, "<gray>- <white><name></white> <dark_gray>(<game>)</dark_gray> "
                                + (a.isReady() ? "<green>lista" : "<red>incompleta")
                                + (a.enabled() ? "" : " <red>[desactivada]"),
                        "name", a.name(), "game", a.gameId());
            }
            return;
        }
        if (args.length < 4) {
            say(sender, "<red>Falta el nombre de la arena.");
            return;
        }
        String name = args[3];

        if (op.equals("create")) {
            String game = args.length > 4 ? args[4].toLowerCase(Locale.ROOT) : "sumo";
            if (!plugin.games().exists(game)) {
                say(sender, "<red>Minijuego desconocido.");
                return;
            }
            say(sender, am.create(name, game) ? "<green>Arena creada." : "<red>Ya existe una arena con ese nombre.");
            return;
        }
        if (op.equals("delete")) {
            say(sender, am.delete(name) ? "<green>Arena eliminada." : "<red>Arena no encontrada.");
            return;
        }

        Arena a = am.get(name);
        if (a == null) {
            say(sender, "<red>Arena no encontrada.");
            return;
        }
        switch (op) {
            case "setgame" -> {
                if (args.length > 4 && plugin.games().exists(args[4].toLowerCase(Locale.ROOT))) {
                    a.setGameId(args[4].toLowerCase(Locale.ROOT));
                    am.save();
                    say(sender, "<green>Minijuego asignado.");
                } else {
                    say(sender, "<red>Minijuego desconocido.");
                }
            }
            case "enable" -> { a.setEnabled(true); am.save(); say(sender, "<green>Arena activada."); }
            case "disable" -> { a.setEnabled(false); am.save(); say(sender, "<yellow>Arena desactivada."); }
            case "clearspawns" -> { a.clearSpawns(); am.save(); say(sender, "<green>Spawns eliminados."); }
            default -> locationOp(sender, a, op);
        }
    }

    private void locationOp(CommandSender sender, Arena a, String op) {
        if (!(sender instanceof Player p)) {
            say(sender, "<red>Este comando requiere un jugador.");
            return;
        }
        ArenaManager am = plugin.arenas();
        Location here = p.getLocation();
        switch (op) {
            case "setlobby" -> { a.setLobby(here); am.save(); say(p, "<green>Lobby establecido."); }
            case "setexit" -> { a.setExit(here); am.save(); say(p, "<green>Salida/meta establecida."); }
            case "addspawn" -> { a.addSpawn(here); am.save(); say(p, "<green>Spawn añadido (" + a.spawns().size() + ")."); }
            case "addcheckpoint" -> { a.addCheckpoint(here); am.save(); say(p, "<green>Checkpoint añadido."); }
            case "pos1" -> { am.setPos1(p.getUniqueId(), here); say(p, "<green>Posición 1 guardada."); }
            case "pos2" -> { am.setPos2(p.getUniqueId(), here); say(p, "<green>Posición 2 guardada."); }
            case "setbounds" -> {
                Location p1 = am.pos1(p.getUniqueId());
                Location p2 = am.pos2(p.getUniqueId());
                if (p1 == null || p2 == null) {
                    say(p, "<red>Primero usa pos1 y pos2.");
                    return;
                }
                a.setBounds(p1, p2);
                am.save();
                say(p, "<green>Límites establecidos.");
            }
            default -> say(p, "<red>Operación desconocida.");
        }
    }

    private void help(CommandSender sender) {
        for (String line : plugin.messages().list("help")) {
            sender.sendMessage(plugin.messages().parse(line));
        }
    }

    private void say(CommandSender to, String raw, Object... kv) {
        to.sendMessage(plugin.messages().parse(raw, kv));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return filter(SUBS, args[0]);
        String first = args[0].toLowerCase(Locale.ROOT);
        if (first.equals("top") && args.length == 2) return filter(METRICS, args[1]);
        if (first.equals("top") && args.length == 3) return filter(plugin.games().enabledIds(), args[2]);
        if (first.equals("admin")) {
            if (args.length == 2) return filter(ADMIN_SUBS, args[1]);
            String sub = args[1].toLowerCase(Locale.ROOT);
            if (sub.equals("start") && args.length == 3) return filter(names(plugin.arenas().all()), args[2]);
            if (sub.equals("toggle") && args.length == 3) return filter(plugin.games().enabledIds(), args[2]);
            if (sub.equals("toggle") && args.length == 4) return filter(List.of("on", "off"), args[3]);
            if (sub.equals("arena") && args.length == 3) return filter(ARENA_SUBS, args[2]);
            if (sub.equals("arena") && args.length == 4) return filter(names(plugin.arenas().all()), args[3]);
        }
        return List.of();
    }

    private static List<String> names(Collection<Arena> arenas) {
        List<String> out = new ArrayList<>();
        for (Arena a : arenas) out.add(a.name());
        return out;
    }

    private static List<String> filter(Collection<String> options, String prefix) {
        String p = prefix.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String o : options) {
            if (o.toLowerCase(Locale.ROOT).startsWith(p)) out.add(o);
        }
        return out;
    }
}
