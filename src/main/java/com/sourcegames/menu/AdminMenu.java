package com.sourcegames.menu;

import com.sourcegames.SourceGamesPlugin;
import com.sourcegames.arena.Arena;
import com.sourcegames.core.EventManager;
import com.sourcegames.games.GameRegistry;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** Administración completa con clics: eventos, arenas y minijuegos. No hace falta escribir comandos. */
public final class AdminMenu {

    private static final Map<String, Material> ICONS = Map.of(
            "sumo", Material.SLIME_BLOCK,
            "knockback", Material.BLAZE_ROD,
            "boxing", Material.LEATHER_CHESTPLATE,
            "parkour", Material.FEATHER,
            "dropper", Material.ANVIL,
            "tntrun", Material.TNT,
            "spleef", Material.DIAMOND_SHOVEL,
            "blockparty", Material.WHITE_WOOL);

    private static final Map<String, String> DESCRIPTIONS = Map.of(
            "sumo", "Empuja a los rivales fuera de la plataforma.",
            "knockback", "Todos contra todos con cetros de retroceso.",
            "boxing", "1 contra 1: gana quien da más golpes.",
            "parkour", "Carrera de obstáculos hasta la meta.",
            "dropper", "Cae por los obstáculos hasta la zona de aterrizaje.",
            "tntrun", "El suelo desaparece bajo tus pies. Último en pie gana.",
            "spleef", "Rompe el suelo para que caigan los rivales.",
            "blockparty", "Busca el color antes de que desaparezca el suelo.");

    private final SourceGamesPlugin plugin;
    private final MenuService menus;
    private final Map<UUID, String> pendingDelete = new HashMap<>();

    AdminMenu(SourceGamesPlugin plugin, MenuService menus) {
        this.plugin = plugin;
        this.menus = menus;
    }

    private void say(Player p, String raw, Object... kv) {
        p.sendMessage(plugin.messages().parse("<prefix>" + raw, kv));
    }

    private Material iconOf(String gameId) {
        return ICONS.getOrDefault(gameId, Material.PAPER);
    }

    // ================= Inicio =================

    public void openHome(Player p) {
        MenuHolder h = menus.newMenu("<dark_red><bold>Administración</bold></dark_red>", 3);
        menus.button(h, 10, menus.item(Material.NETHER_STAR, "<aqua><bold>Eventos</bold></aqua>",
                List.of("<gray>Iniciar, cancelar y automáticos")), this::openEvents);
        menus.button(h, 12, menus.item(Material.MAP, "<green><bold>Arenas</bold></green>",
                List.of("<gray>Crear y configurar los mapas")), this::openArenas);
        menus.button(h, 14, menus.item(Material.COMMAND_BLOCK, "<gold><bold>Minijuegos</bold></gold>",
                List.of("<gray>Activar o desactivar modalidades")), this::openGames);
        menus.button(h, 16, menus.item(Material.WRITABLE_BOOK, "<yellow><bold>Recargar</bold></yellow>",
                List.of("<gray>Vuelve a leer los archivos de configuración")), pl -> {
            plugin.reloadAll();
            say(pl, "<green>Configuración recargada.");
            openHome(pl);
        });
        boolean hasLobby = plugin.globalLobby() != null;
        menus.button(h, 20, menus.item(Material.ENDER_PEARL, "<light_purple><bold>Lobby global</bold></light_purple>", List.of(
                "<gray>Lobby de espera de todo el servidor.",
                hasLobby ? "<green>✔ Puesto" : "<red>Sin poner",
                "<yellow>Clic izquierdo: ponerlo acá",
                "<red>Clic derecho: quitarlo"
        )), pl -> {
            plugin.setGlobalLobby(pl.getLocation());
            say(pl, "<green>Lobby global puesto acá.");
            openHome(pl);
        }, pl -> {
            plugin.clearGlobalLobby();
            say(pl, "<yellow>Lobby global quitado.");
            openHome(pl);
        });
        menus.button(h, 22, menus.item(Material.BARRIER, "<red>Cerrar</red>", List.of()),
                Player::closeInventory);
        menus.show(p, h);
    }

    // ================= Eventos =================

    public void openEvents(Player p) {
        EventManager ev = plugin.events();
        boolean auto = plugin.getConfig().getBoolean("events.enabled", true);
        MenuHolder h = menus.newMenu("<dark_red><bold>Eventos</bold></dark_red>", 3);

        menus.button(h, 4, menus.item(Material.BOOK, "<aqua><bold>Estado</bold></aqua>", List.of(
                "<gray>Fase: <white><phase>",
                "<gray>Minijuego: <white><game>",
                "<gray>Jugadores: <white><count>/<max>",
                "<gray>Segundos restantes: <white><seconds>"),
                "phase", phaseName(ev.phase()), "game", ev.plainGameName(),
                "count", ev.participantCount(), "max", ev.maxPlayers(), "seconds", ev.secondsLeft()),
                pl -> openEvents(pl));

        menus.button(h, 11, menus.item(Material.LIME_DYE, "<green><bold>Iniciar evento ahora</bold></green>", List.of(
                "<gray>Elige una arena lista al azar.",
                "<gray>Los jugadores se inscriben con el menú /games.")), pl -> {
            boolean ok = ev.adminStart(null);
            say(pl, ok ? "<green>Inscripciones abiertas."
                    : "<red>No se puede iniciar: hay un evento activo o no hay arenas listas.");
            openEvents(pl);
        });

        menus.button(h, 13, menus.item(Material.BARRIER, "<red><bold>Cancelar evento</bold></red>", List.of(
                "<gray>Detiene el evento actual o las inscripciones.")), pl -> {
            say(pl, ev.adminCancel() ? "<yellow>Evento cancelado." : "<gray>No hay evento activo.");
            openEvents(pl);
        });

        menus.button(h, 15, menus.item(Material.COMPARATOR, "<light_purple><bold>Eventos automáticos</bold></light_purple>",
                List.of(auto ? "<green>Estado: ACTIVADOS" : "<red>Estado: DESACTIVADOS",
                        "<yellow>Clic para cambiar")), pl -> {
            boolean now = !plugin.getConfig().getBoolean("events.enabled", true);
            plugin.getConfig().set("events.enabled", now);
            plugin.saveConfig();
            say(pl, now ? "<green>Eventos automáticos activados." : "<yellow>Eventos automáticos desactivados.");
            openEvents(pl);
        });

        menus.button(h, 22, menus.item(Material.ARROW, "<gray>Volver</gray>", List.of()), this::openHome);
        menus.show(p, h);
    }

    private String phaseName(EventManager.Phase phase) {
        return switch (phase) {
            case IDLE -> "Sin evento";
            case SIGNUP -> "Inscripciones abiertas";
            case COUNTDOWN -> "Cuenta regresiva";
            case RUNNING -> "En partida";
        };
    }

    // ================= Minijuegos =================

    public void openGames(Player p) {
        MenuHolder h = menus.newMenu("<dark_red><bold>Minijuegos</bold></dark_red>", 3);
        int slot = 10;
        for (String id : GameRegistry.IDS) {
            boolean on = plugin.games().isEnabled(id);
            String name = plugin.games().config(id).getString("name", id);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>" + DESCRIPTIONS.getOrDefault(id, ""));
            lore.add("");
            lore.add(on ? "<green>✔ Activo" : "<red>✖ Desactivado");
            lore.add("<yellow>Clic para " + (on ? "desactivar" : "activar"));
            menus.button(h, slot++, menus.item(iconOf(id), name, lore), pl -> {
                plugin.games().setEnabled(id, !on);
                say(pl, "<green>" + plugin.games().plainName(id) + (on ? " desactivado." : " activado."));
                openGames(pl);
            });
        }
        menus.button(h, 22, menus.item(Material.ARROW, "<gray>Volver</gray>", List.of()), this::openHome);
        menus.show(p, h);
    }

    // ================= Lista de arenas =================

    public void openArenas(Player p) {
        MenuHolder h = menus.newMenu("<dark_red><bold>Arenas</bold></dark_red>", 6);
        int slot = 0;
        for (Arena a : plugin.arenas().all()) {
            if (slot >= 45) break;
            List<String> problems = a.problems();
            String state = problems.isEmpty() ? "<green>✔ Lista" : "<red>✖ Faltan: " + String.join(", ", problems);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Minijuego: <white>" + plugin.games().plainName(a.gameId()));
            lore.add("<gray>Estado: " + state);
            lore.add(a.enabled() ? "<green>Activada" : "<red>Desactivada");
            lore.add(a.busy() ? "<yellow>En uso ahora" : "<gray>Libre");
            lore.add("<yellow>Clic para configurar");
            menus.button(h, slot++, menus.item(iconOf(a.gameId()), "<white><bold><arena></bold></white>", lore,
                    "arena", a.name()), pl -> openArenaDetail(pl, a.name()));
        }
        if (plugin.arenas().all().isEmpty()) {
            menus.button(h, 22, menus.item(Material.PAPER, "<gray>No hay arenas todavía", List.of(
                    "<gray>Usa el botón verde para crear una.")), pl -> { });
        }
        menus.button(h, 48, menus.item(Material.EMERALD_BLOCK, "<green><bold>+ Nueva arena</bold></green>", List.of(
                "<gray>Elige el minijuego y listo.")), pl -> openPicker(pl,
                "<dark_red><bold>Elegir minijuego</bold></dark_red>",
                gameId -> createArena(pl, gameId),
                () -> openArenas(pl)));
        menus.button(h, 49, menus.item(Material.ARROW, "<gray>Volver</gray>", List.of()), this::openHome);
        menus.show(p, h);
    }

    private void createArena(Player p, String gameId) {
        String name = nextName(gameId);
        plugin.arenas().create(name, gameId);
        say(p, "<green>Arena <arena> creada. Configurala desde esta pantalla.", "arena", name);
        openArenaDetail(p, name);
    }

    private String nextName(String gameId) {
        int i = 1;
        while (plugin.arenas().get(gameId + "-" + i) != null) i++;
        return gameId + "-" + i;
    }

    /** Selector de minijuego: al elegir uno llama onPick, y al volver llama back. */
    private void openPicker(Player p, String title, Consumer<String> onPick, Runnable back) {
        MenuHolder h = menus.newMenu(title, 3);
        int slot = 10;
        for (String id : GameRegistry.IDS) {
            String game = id;
            String name = plugin.games().config(id).getString("name", id);
            menus.button(h, slot++, menus.item(iconOf(id), name, List.of(
                    "<gray>" + DESCRIPTIONS.getOrDefault(id, ""),
                    "<yellow>Clic para elegir")), pl -> onPick.accept(game));
        }
        menus.button(h, 22, menus.item(Material.ARROW, "<gray>Volver</gray>", List.of()), pl -> back.run());
        menus.show(p, h);
    }

    // ================= Detalle de arena =================

    public void openArenaDetail(Player p, String name) {
        Arena a = plugin.arenas().get(name);
        if (a == null) {
            say(p, "<red>Esa arena ya no existe.");
            openArenas(p);
            return;
        }
        MenuHolder h = menus.newMenu("<dark_red><bold>Arena</bold></dark_red> <white><arena></white>", 5, "arena", name);
        List<String> problems = a.problems();
        String state = problems.isEmpty() ? "<green>✔ Lista para jugar"
                : "<red>✖ Faltan: " + String.join(", ", problems);

        menus.button(h, 4, menus.item(Material.BOOK, "<aqua><bold><arena></bold></aqua>", List.of(
                "<gray>Minijuego: <white>" + plugin.games().plainName(a.gameId()),
                "<gray>Estado: " + state,
                a.enabled() ? "<green>Activada" : "<red>Desactivada",
                a.busy() ? "<yellow>En uso ahora" : "<gray>Libre",
                "<gray>Consejo: parate en el lugar y hacé clic en cada botón."),
                "arena", name), pl -> openArenaDetail(pl, name));

        menus.button(h, 10, menus.item(Material.RED_BED, "<yellow><bold>Lobby</bold></yellow>", List.of(
                "<gray>Donde esperan los jugadores antes de empezar.",
                "<gray>Opcional.",
                a.lobby() != null ? "<green>✔ Puesto" : "<gray>Sin poner",
                "<yellow>Clic: ponerlo acá"
        )), pl -> edit(pl, name, x -> x.setLobby(pl.getLocation()), "<green>Lobby puesto acá."));

        menus.button(h, 11, menus.item(Material.ARMOR_STAND, "<aqua><bold>Spawns</bold></aqua>", List.of(
                "<gray>Dónde aparecen los jugadores. Mínimo 1 (ideal: uno por jugador).",
                "<gray>Cantidad: <white>" + a.spawns().size(),
                "<yellow>Clic izquierdo: agregar acá",
                "<red>Clic derecho: borrar todos"
        )), pl -> edit(pl, name, x -> x.addSpawn(pl.getLocation()), "<green>Spawn agregado acá."),
                pl -> edit(pl, name, Arena::clearSpawns, "<yellow>Spawns borrados."));

        menus.button(h, 12, menus.item(Material.TARGET, "<gold><bold>Meta / aterrizaje</bold></gold>", List.of(
                "<gray>Obligatoria en Parkour y Dropper.",
                a.exit() != null ? "<green>✔ Puesta" : "<red>Sin poner",
                "<yellow>Clic: ponerla acá"
        )), pl -> edit(pl, name, x -> x.setExit(pl.getLocation()), "<green>Meta puesta acá."));

        menus.button(h, 13, menus.item(Material.IRON_BARS, "<green><bold>Checkpoints</bold></green>", List.of(
                "<gray>Solo Parkour. Si te caés vuelves al último.",
                "<gray>Cantidad: <white>" + a.checkpoints().size(),
                "<yellow>Clic izquierdo: agregar acá",
                "<red>Clic derecho: borrar todos"
        )), pl -> edit(pl, name, x -> x.addCheckpoint(pl.getLocation()), "<green>Checkpoint agregado acá."),
                pl -> edit(pl, name, Arena::clearCheckpoints, "<yellow>Checkpoints borrados."));

        boolean p1 = plugin.arenas().pos1(p.getUniqueId()) != null;
        boolean p2 = plugin.arenas().pos2(p.getUniqueId()) != null;
        menus.button(h, 19, menus.item(Material.LIGHT_BLUE_WOOL, "<white><bold>Límite 1</bold></white>", List.of(
                "<gray>Parate en una esquina del área de juego.",
                "<gray>Guardada: " + (p1 ? "<green>sí" : "<red>no"),
                "<yellow>Clic: guardar mi posición"
        )), pl -> {
            plugin.arenas().setPos1(pl.getUniqueId(), pl.getLocation());
            say(pl, "<green>Límite 1 guardado. Ahora poné el Límite 2 en la esquina opuesta.");
            openArenaDetail(pl, name);
        });

        menus.button(h, 20, menus.item(Material.BLUE_WOOL, "<white><bold>Límite 2</bold></white>", List.of(
                "<gray>Parate en la esquina opuesta (arriba del juego).",
                "<gray>Guardada: " + (p2 ? "<green>sí" : "<red>no"),
                "<yellow>Clic: guardar mi posición"
        )), pl -> {
            plugin.arenas().setPos2(pl.getUniqueId(), pl.getLocation());
            say(pl, "<green>Límite 2 guardado. Ahora usá <yellow>Aplicar límites</yellow>.");
            openArenaDetail(pl, name);
        });

        menus.button(h, 21, menus.item(Material.MAP, "<green><bold>Aplicar límites</bold></green>", List.of(
                "<gray>Usa el Límite 1 y el Límite 2 que guardaste.",
                "<yellow>Clic para aplicar"
        )), pl -> {
            Location c1 = plugin.arenas().pos1(pl.getUniqueId());
            Location c2 = plugin.arenas().pos2(pl.getUniqueId());
            if (c1 == null || c2 == null) {
                say(pl, "<red>Guardá primero el Límite 1 y el Límite 2.");
                openArenaDetail(pl, name);
            } else if (c1.getWorld() == null || c2.getWorld() == null || !c1.getWorld().equals(c2.getWorld())) {
                say(pl, "<red>Los dos límites tienen que estar en el mismo mundo.");
                openArenaDetail(pl, name);
            } else {
                edit(pl, name, x -> x.setBounds(c1, c2), "<green>Límites aplicados.");
            }
        });

        menus.button(h, 23, menus.item(a.enabled() ? Material.LIME_DYE : Material.GRAY_DYE,
                a.enabled() ? "<green><bold>Activada</bold></green>" : "<gray><bold>Desactivada</bold></gray>",
                List.of("<gray>Las arenas desactivadas no se usan en eventos.", "<yellow>Clic para cambiar")), pl -> {
            Arena fresh = plugin.arenas().get(name);
            if (fresh != null) {
                fresh.setEnabled(!fresh.enabled());
                plugin.arenas().save();
                say(pl, fresh.enabled() ? "<green>Arena activada." : "<yellow>Arena desactivada.");
            }
            openArenaDetail(pl, name);
        });

        menus.button(h, 24, menus.item(Material.COMPASS, "<light_purple><bold>Cambiar minijuego</bold></light_purple>",
                List.of("<gray>Juego actual: <white>" + plugin.games().plainName(a.gameId()),
                        "<yellow>Clic para cambiar")), pl -> openPicker(pl,
                "<dark_red><bold>Nuevo minijuego</bold></dark_red>",
                id -> edit(pl, name, x -> x.setGameId(id), "<green>Minijuego cambiado."),
                () -> openArenaDetail(pl, name)));

        menus.button(h, 25, menus.item(Material.FIREWORK_ROCKET, "<gold><bold>Iniciar esta arena</bold></gold>", List.of(
                "<gray>Abre inscripciones en esta arena ahora.")), pl -> {
            Arena fresh = plugin.arenas().get(name);
            boolean ok = fresh != null && plugin.events().adminStart(fresh);
            say(pl, ok ? "<green>Inscripciones abiertas en <arena>."
                    : "<red>No se puede: la arena está incompleta, desactivada, en uso o hay un evento activo.",
                    "arena", name);
            openArenaDetail(pl, name);
        });

        boolean confirming = name.equals(pendingDelete.get(p.getUniqueId()));
        menus.button(h, 31, menus.item(Material.LAVA_BUCKET, confirming ? "<red><bold>¿Seguro? Clic de nuevo</bold></red>"
                : "<red><bold>Borrar arena</bold></red>", List.of(
                "<gray>Borra la arena (no borra lo que construiste).",
                confirming ? "<red>Clic otra vez para confirmar." : "<yellow>Clic dos veces para borrar")), pl -> {
            if (name.equals(pendingDelete.get(pl.getUniqueId()))) {
                Arena fresh = plugin.arenas().get(name);
                pendingDelete.remove(pl.getUniqueId());
                if (fresh != null && fresh.busy()) {
                    say(pl, "<red>No se puede borrar: la arena está en uso.");
                    openArenaDetail(pl, name);
                } else {
                    plugin.arenas().delete(name);
                    say(pl, "<yellow>Arena <arena> borrada.", "arena", name);
                    openArenas(pl);
                }
            } else {
                pendingDelete.put(pl.getUniqueId(), name);
                openArenaDetail(pl, name);
            }
        });

        menus.button(h, 40, menus.item(Material.ARROW, "<gray>Volver a la lista</gray>", List.of()), this::openArenas);
        menus.show(p, h);
    }

    /** Aplica un cambio a la arena (bloqueado si está en uso) y reabre el detalle. */
    private void edit(Player p, String name, Consumer<Arena> change, String ok) {
        Arena a = plugin.arenas().get(name);
        if (a == null) {
            say(p, "<red>Esa arena ya no existe.");
            openArenas(p);
            return;
        }
        if (a.busy()) {
            say(p, "<red>La arena está en uso. Esperá a que termine el evento.");
        } else {
            change.accept(a);
            plugin.arenas().save();
            say(p, ok);
        }
        openArenaDetail(p, name);
    }
}
