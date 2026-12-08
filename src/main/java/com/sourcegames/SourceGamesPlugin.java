package com.sourcegames;

import com.sourcegames.arena.Arena;
import com.sourcegames.arena.ArenaManager;
import com.sourcegames.command.GamesCommand;
import com.sourcegames.core.Alerts;
import com.sourcegames.core.AuditLog;
import com.sourcegames.core.Backups;
import com.sourcegames.core.BlockJournal;
import com.sourcegames.core.ChatInput;
import com.sourcegames.core.ConfigValidator;
import com.sourcegames.core.MapService;
import com.sourcegames.core.ConfigMigrator;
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
import java.util.List;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/** Punto de entrada: crea los servicios, registra eventos y comandos, y gestiona la carpeta del plugin. */
public final class SourceGamesPlugin extends JavaPlugin {

    private AuditLog audit;
    private MessageService messages;
    private SoundService sounds;
    private Alerts alerts;
    private ChatInput chat;
    private BlockJournal journal;
    private MapService maps;
    private boolean shuttingDown;
    private volatile boolean recoveryReady;
    private PendingStore pending;
    private StatsDatabase stats;
    private RewardService rewards;
    private ArenaManager arenas;
    private GameRegistry games;
    private MenuService menus;
    private EventManager events;
    private WorldControl worldControl;
    private HologramService holograms;
    private boolean papiRegistered;

    @Override
    public void onEnable() {
        saveDefaults();
        audit = new AuditLog(this);
        messages = new MessageService(this);
        sounds = new SoundService(this);
        alerts = new Alerts(this);
        chat = new ChatInput(this);
        journal = new BlockJournal(this);
        maps = new MapService(this);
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
        getServer().getPluginManager().registerEvents(chat, this);

        GamesCommand command = new GamesCommand(this);
        getCommand("games").setExecutor(command);
        getCommand("games").setTabCompleter(command);

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            papiRegistered = PapiHook.register(this);
        }

        for (Arena a : arenas.all()) {
            List<String> missing = arenas.problems(a);
            if (!missing.isEmpty()) {
                getLogger().warning("Arena '" + a.name() + "' no se usará: " + String.join(", ", missing));
            }
        }
        for (String id : GameRegistry.IDS) {
            for (String error : games.validate(id)) {
                getLogger().warning("Juego '" + id + "' con configuración inválida: " + error);
            }
        }
        for (String error : new ConfigValidator(this).validate()) {
            getLogger().warning("config.yml: " + error);
        }
        if (globalLobby() == null) {
            getLogger().warning("No hay lobby general puesto: pónlo en Administración -> Lobby general.");
        }
        // No permitir eventos ni regenerar mapas hasta recuperar primero el journal de bloques.
        // Ambos respaldos pueden cubrir la misma región; el orden evita que una recuperación
        // antigua sobrescriba el mapa base recién restaurado.
        journal.startRecovery(() -> {
            markRecoveryReady();
            for (Arena a : arenas.all()) {
                var gameConfig = games.config(a.gameId());
                if (a.dirty() && gameConfig != null && gameConfig.getBoolean("reset-map", false)) {
                    getLogger().warning("Regenerando el mapa de '" + a.name() + "' tras un cierre inesperado.");
                    maps.restore(a, false, null);
                }
            }
        });
        events.start();
        worldControl.start();
        holograms.start();
        getLogger().info("SourceGames " + getDescription().getVersion() + " habilitado: "
                + games.enabledIds().size() + " minijuegos activos, idioma " + messages.languageCode() + ".");
    }

    @Override
    public void onDisable() {
        shuttingDown = true;
        if (papiRegistered) {
            PapiHook.unregister();
            papiRegistered = false;
        }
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
        if (!new File(getDataFolder(), "menus.yml").exists()) saveResource("menus.yml", false);
        for (String lang : new String[]{"es", "en"}) saveIfMissing("lang/" + lang + ".yml");
        for (String id : GameRegistry.IDS) saveIfMissing("games/" + id + ".yml");
        new File(getDataFolder(), "data").mkdirs();
        new File(getDataFolder(), "logs").mkdirs();
        new File(getDataFolder(), "backups").mkdirs();

        // Actualiza claves de cada archivo sin tocar los valores del usuario
        ConfigMigrator migrator = new ConfigMigrator(this);
        migrator.migrate("config.yml");
        reloadConfig();
        migrator.migrate("menus.yml");
        for (String lang : new String[]{"es", "en"}) migrator.migrate("lang/" + lang + ".yml");
        for (String id : GameRegistry.IDS) migrator.migrate("games/" + id + ".yml");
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
        for (String error : new ConfigValidator(this).validate()) {
            getLogger().warning("config.yml: " + error);
        }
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

    /** Lobby general si la posición está dentro de su radio. Null si no está cerca. */
    public Location lobbyAt(Location loc) {
        Location global = globalLobby();
        if (global == null || loc.getWorld() == null || !loc.getWorld().equals(global.getWorld())) return null;
        int r = Math.max(1, getConfig().getInt("lobby.radius", 25));
        return global.distanceSquared(loc) <= (double) r * r ? global : null;
    }

    /** True si hay que proteger bloques en esa posición (lobby.protect). */
    public boolean inProtectedLobby(Location loc) {
        return getConfig().getBoolean("lobby.protect", true) && lobbyAt(loc) != null;
    }

    /** Lobby al que van los jugadores antes y después de una partida: el lobby general. */
    public Location lobbyFor(Arena arena) {
        return globalLobby();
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
    public com.sourcegames.core.ConfigMigrator migrator() { return new com.sourcegames.core.ConfigMigrator(this); }
    public MessageService messages() { return messages; }
    public SoundService sounds() { return sounds; }
    public Alerts alerts() { return alerts; }
    public ChatInput chat() { return chat; }
    public BlockJournal journal() { return journal; }
    public MapService maps() { return maps; }
    public boolean isShuttingDown() { return shuttingDown; }
    public boolean isRecoveryReady() { return recoveryReady; }
    public void blockRecovery(String reason) {
        recoveryReady = false;
        getLogger().severe("Persistencia de recuperación no segura; se bloquean nuevos eventos: " + reason);
    }
    public void markRecoveryReady() {
        recoveryReady = (pending == null || pending.isHealthy())
                && (rewards == null || rewards.isHealthy());
    }
    public PendingStore pending() { return pending; }
    public StatsDatabase stats() { return stats; }
    public RewardService rewards() { return rewards; }
    public ArenaManager arenas() { return arenas; }
    public GameRegistry games() { return games; }
    public MenuService menus() { return menus; }
    public EventManager events() { return events; }
    public HologramService holograms() { return holograms; }
}
