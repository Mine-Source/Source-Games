package com.sourcegames;

import com.sourcegames.arena.Arena;
import com.sourcegames.arena.ArenaManager;
import com.sourcegames.command.GamesCommand;
import com.sourcegames.core.Alerts;
import com.sourcegames.core.AuditLog;
import com.sourcegames.core.Backups;
import com.sourcegames.core.EventManager;
import com.sourcegames.core.HologramService;
import com.sourcegames.core.MessageService;
import com.sourcegames.core.PendingStore;
import com.sourcegames.core.SoundService;
import com.sourcegames.core.WorldControl;
import com.sourcegames.games.GameRegistry;
import com.sourcegames.integration.PapiExpansion;
import com.sourcegames.listener.ArenaGuardListener;
import com.sourcegames.listener.GameListener;
import com.sourcegames.menu.MenuService;
import com.sourcegames.reward.RewardService;
import com.sourcegames.stats.StatsDatabase;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/** Punto de entrada: crea los servicios, registra eventos y comandos, y gestiona la carpeta del plugin. */
public final class SourceGamesPlugin extends JavaPlugin {

    private AuditLog audit;
    private MessageService messages;
    private SoundService sounds;
    private Alerts alerts;
    private PendingStore pending;
    private StatsDatabase stats;
    private RewardService rewards;
    private ArenaManager arenas;
    private GameRegistry games;
    private MenuService menus;
    private EventManager events;
    private WorldControl worldControl;
    private HologramService holograms;

    @Override
    public void onEnable() {
        saveDefaults();
        audit = new AuditLog(this);
        messages = new MessageService(this);
        sounds = new SoundService(this);
        alerts = new Alerts(this);
        pending = new PendingStore(this);
        stats = new StatsDatabase(this);
        rewards = new RewardService(this);
        arenas = new ArenaManager(this);
        games = new GameRegistry(this);
        menus = new MenuService(this);
        events = new EventManager(this);
        worldControl = new WorldControl(this);
        holograms = new HologramService(this);

        getServer().getPluginManager().registerEvents(new GameListener(this), this);
        getServer().getPluginManager().registerEvents(new ArenaGuardListener(this), this);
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
        getLogger().info("SourceGames " + getDescription().getVersion() + " habilitado: "
                + games.enabledIds().size() + " minijuegos activos, idioma " + messages.languageCode() + ".");
    }

    @Override
    public void onDisable() {
        if (events != null) events.shutdown();
        if (holograms != null) holograms.stop();
        if (worldControl != null) worldControl.stop();
        if (stats != null) stats.close();
    }

    /**
     * Crea la estructura de carpetas y los archivos por defecto. Mueve los archivos de versiones
     * anteriores a su nueva ubicación para que no se pierdan datos.
     */
    private void saveDefaults() {
        saveDefaultConfig();
        migrateLegacyFiles();
        mergeMissingKeys("config.yml");
        reloadConfig();
        for (String id : GameRegistry.IDS) mergeMissingKeys("games/" + id + ".yml");
        if (!new File(getDataFolder(), "menus.yml").exists()) saveResource("menus.yml", false);
        for (String lang : new String[]{"es", "en"}) {
            saveIfMissing("lang/" + lang + ".yml");
        }
        for (String id : GameRegistry.IDS) {
            saveIfMissing("games/" + id + ".yml");
        }
        new File(getDataFolder(), "data").mkdirs();
        new File(getDataFolder(), "logs").mkdirs();
        new File(getDataFolder(), "backups").mkdirs();
    }

    /**
     * Agrega al archivo del usuario las claves nuevas de la versión del plugin, sin cambiar los valores
     * que ya tiene. Antes de escribir guarda una copia en backups/.
     */
    private void mergeMissingKeys(String path) {
        File file = new File(getDataFolder(), path);
        if (!file.exists()) return;
        try (java.io.InputStream in = getResource(path)) {
            if (in == null) return;
            org.bukkit.configuration.file.YamlConfiguration user = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(file);
            org.bukkit.configuration.file.YamlConfiguration def = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(
                    new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            boolean changed = false;
            for (String key : def.getKeys(true)) {
                if (def.isConfigurationSection(key) || user.contains(key)) continue;
                user.set(key, def.get(key));
                changed = true;
                getLogger().info("Clave nueva en " + path + ": " + key);
            }
            if (!changed) return;
            Backups.snapshot(file, new File(getDataFolder(), "backups"), getConfig().getInt("backups.keep", 10));
            user.save(file);
        } catch (IOException ex) {
            getLogger().warning("No se pudo actualizar " + path + ": " + ex.getMessage());
        }
    }

    private void saveIfMissing(String path) {
        if (!new File(getDataFolder(), path).exists()) saveResource(path, false);
    }

    /** Versiones anteriores guardaban estos archivos en la raíz. Se mueven a data/. */
    private void migrateLegacyFiles() {
        File root = getDataFolder();
        moveIfExists(new File(root, "arenas.yml"), new File(root, "data/arenas.yml"));
        moveIfExists(new File(root, "stats.db"), new File(root, "data/stats.db"));
        moveIfExists(new File(root, "pending.yml"), new File(root, "data/pending.yml"));
        moveIfExists(new File(root, "pending-rewards.yml"), new File(root, "data/pending-rewards.yml"));
        for (String old : new String[]{"messages.yml", "sounds.yml", "cosmetics.yml", "menu.yml"}) {
            File f = new File(root, old);
            if (f.exists()) {
                getLogger().warning(old + " ya no se usa: sus valores están ahora en config.yml o menus.yml. Puedes borrarlo.");
            }
        }
        File rewardsOld = new File(root, "rewards.yml");
        if (rewardsOld.exists()) {
            getLogger().warning("rewards.yml ya no se usa: copia tus recompensas a la sección rewards de cada games/<juego>.yml.");
        }
    }

    private void moveIfExists(File from, File to) {
        if (!from.exists() || to.exists()) return;
        try {
            to.getParentFile().mkdirs();
            Files.move(from.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
            getLogger().info("Archivo movido a data/: " + to.getName());
        } catch (IOException ex) {
            getLogger().warning("No se pudo mover " + from.getName() + ": " + ex.getMessage());
        }
    }

    /** Recarga configuración, textos, menús y minijuegos. Las arenas solo se recargan sin evento activo. */
    public void reloadAll() {
        reloadConfig();
        messages.reload();
        menus.reload();
        games.reload();
        if (events.phase() == EventManager.Phase.IDLE) arenas.load();
        events.reloadCosmetics();
        worldControl.start();
        holograms.start();
    }

    /** Guarda config.yml después de crear una copia de seguridad. */
    public void persistConfig() {
        if (getConfig().getBoolean("backups.enabled", true)) {
            try {
                Backups.snapshot(new File(getDataFolder(), "config.yml"), new File(getDataFolder(), "backups"),
                        getConfig().getInt("backups.keep", 10));
            } catch (IOException ex) {
                getLogger().warning("No se pudo crear la copia de config.yml: " + ex.getMessage());
            }
        }
        saveConfig();
    }

    // ---------- Lobby general y zonas protegidas ----------

    /** Lobby general del servidor (clave global-lobby en config.yml). Null si no está puesto. */
    public Location globalLobby() {
        Object o = getConfig().get("global-lobby");
        return o instanceof Location l ? l : null;
    }

    public void setGlobalLobby(Location loc) {
        getConfig().set("global-lobby", loc.clone());
        persistConfig();
    }

    public void clearGlobalLobby() {
        getConfig().set("global-lobby", null);
        persistConfig();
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

    /** Lobby de una arena; si no tiene, el general. Null si no hay ninguno. */
    public Location lobbyFor(Arena arena) {
        return arena.lobby() != null ? arena.lobby() : globalLobby();
    }

    /** Envía al jugador al lobby general. Falso si no está puesto o si está en partida. */
    public boolean sendToGlobalLobby(Player p) {
        if (events.sessionOf(p) != null) return false;
        Location lobby = globalLobby();
        if (lobby == null) return false;
        p.teleport(lobby);
        return true;
    }

    // ---------- Acceso a los servicios ----------

    public AuditLog audit() { return audit; }
    public MessageService messages() { return messages; }
    public SoundService sounds() { return sounds; }
    public Alerts alerts() { return alerts; }
    public PendingStore pending() { return pending; }
    public StatsDatabase stats() { return stats; }
    public RewardService rewards() { return rewards; }
    public ArenaManager arenas() { return arenas; }
    public GameRegistry games() { return games; }
    public MenuService menus() { return menus; }
    public EventManager events() { return events; }
    public HologramService holograms() { return holograms; }
}
