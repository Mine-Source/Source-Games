package com.sourcegames;

import com.sourcegames.arena.ArenaManager;
import com.sourcegames.command.GamesCommand;
import com.sourcegames.core.EventManager;
import com.sourcegames.core.MessageService;
import com.sourcegames.core.PendingStore;
import com.sourcegames.core.SoundService;
import com.sourcegames.games.GameRegistry;
import com.sourcegames.integration.PapiExpansion;
import com.sourcegames.listener.GameListener;
import com.sourcegames.menu.MenuService;
import com.sourcegames.reward.RewardService;
import com.sourcegames.stats.StatsDatabase;
import com.sourcegames.arena.Arena;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class SourceGamesPlugin extends JavaPlugin {

    private MessageService messages;
    private SoundService sounds;
    private PendingStore pending;
    private StatsDatabase stats;
    private RewardService rewards;
    private ArenaManager arenas;
    private GameRegistry games;
    private MenuService menus;
    private com.sourcegames.core.WorldControl worldControl;
    private com.sourcegames.core.HologramService holograms;
    private EventManager events;

    @Override
    public void onEnable() {
        saveDefaults();
        messages = new MessageService(this);
        sounds = new SoundService(this);
        pending = new PendingStore(this);
        stats = new StatsDatabase(this);
        rewards = new RewardService(this);
        arenas = new ArenaManager(this);
        games = new GameRegistry(this);
        menus = new MenuService(this);
        events = new EventManager(this);
        worldControl = new com.sourcegames.core.WorldControl(this);
        holograms = new com.sourcegames.core.HologramService(this);

        getServer().getPluginManager().registerEvents(new GameListener(this), this);
        getServer().getPluginManager().registerEvents(new com.sourcegames.listener.ArenaGuardListener(this), this);
        getServer().getPluginManager().registerEvents(menus, this);

        GamesCommand command = new GamesCommand(this);
        getCommand("games").setExecutor(command);
        getCommand("games").setTabCompleter(command);

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new PapiExpansion(this).register();
        }

        events.start();
        worldControl.start();
        holograms.start();
        getLogger().info("SourceGames habilitado con " + games.enabledIds().size() + " minijuegos activos.");
    }

    @Override
    public void onDisable() {
        if (events != null) events.shutdown();
        if (holograms != null) holograms.stop();
        if (worldControl != null) worldControl.stop();
        if (stats != null) stats.close();
    }

    private void saveDefaults() {
        saveDefaultConfig();
        for (String file : new String[]{"menu.yml", "sounds.yml", "cosmetics.yml", "rewards.yml", "arenas.yml"}) {
            if (!new File(getDataFolder(), file).exists()) saveResource(file, false);
        }
        for (String lang : new String[]{"es", "en"}) {
            String path = "lang/" + lang + ".yml";
            if (!new File(getDataFolder(), path).exists()) saveResource(path, false);
        }
        for (String id : GameRegistry.IDS) {
            String path = "games/" + id + ".yml";
            if (!new File(getDataFolder(), path).exists()) saveResource(path, false);
        }
    }

    public void reloadAll() {
        reloadConfig();
        messages.reload();
        sounds.reload();
        rewards.reload();
        games.reload();
        menus.reload();
        // Recargar arenas reemplaza los objetos en uso: solo si no hay evento activo.
        if (events.phase() == EventManager.Phase.IDLE) arenas.load();
        events.reloadCosmetics();
        worldControl.start();
        holograms.start();
    }

    /** Lobby global del servidor (config.yml: global-lobby). Null si no está puesto. */
    public Location globalLobby() {
        Object o = getConfig().get("global-lobby");
        return o instanceof Location l ? l : null;
    }

    public void setGlobalLobby(Location loc) {
        getConfig().set("global-lobby", loc.clone());
        saveConfig();
    }

    public void clearGlobalLobby() {
        getConfig().set("global-lobby", null);
        saveConfig();
    }

    /** Lobby (general o de arena) cuyo radio contiene la posición. Null si no está en ninguno. */
    public Location lobbyAt(Location loc) {
        if (loc.getWorld() == null) return null;
        int r = Math.max(1, getConfig().getInt("lobby.radius", 25));
        double limit = (double) r * r;
        Location global = globalLobby();
        if (global != null && loc.getWorld().equals(global.getWorld()) && global.distanceSquared(loc) <= limit) {
            return global;
        }
        for (Arena a : arenas.all()) {
            Location l = a.lobby();
            if (l != null && loc.getWorld().equals(l.getWorld()) && l.distanceSquared(loc) <= limit) return l;
        }
        return null;
    }

    /** True si hay que proteger bloques en esa posición (lobby.protect). */
    public boolean inProtectedLobby(Location loc) {
        return getConfig().getBoolean("lobby.protect", true) && lobbyAt(loc) != null;
    }

    public com.sourcegames.core.HologramService holograms() { return holograms; }

    /** Lobby de una arena; si no tiene, el global. Null si no hay ninguno. */
    public Location lobbyFor(Arena arena) {
        return arena.lobby() != null ? arena.lobby() : globalLobby();
    }

    /** Envía al jugador al lobby global. Falso si no está puesto o si está en partida. */
    public boolean sendToGlobalLobby(Player p) {
        if (events.sessionOf(p) != null) return false;
        Location lobby = globalLobby();
        if (lobby == null) return false;
        p.teleport(lobby);
        return true;
    }

    public MessageService messages() { return messages; }
    public SoundService sounds() { return sounds; }
    public PendingStore pending() { return pending; }
    public StatsDatabase stats() { return stats; }
    public RewardService rewards() { return rewards; }
    public ArenaManager arenas() { return arenas; }
    public GameRegistry games() { return games; }
    public MenuService menus() { return menus; }
    public EventManager events() { return events; }
}
