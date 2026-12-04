package com.sourcegames.arena;

import com.sourcegames.SourceGamesPlugin;
import com.sourcegames.core.Backups;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Administra las arenas. Los datos viven en data/arenas.yml (copia de seguridad antes de cada guardado). */
public final class ArenaManager {

    private final SourceGamesPlugin plugin;
    private final File file;
    private final Map<String, Arena> arenas = new LinkedHashMap<>();
    private final Map<UUID, Location> pos1 = new HashMap<>();
    private final Map<UUID, Location> pos2 = new HashMap<>();

    public ArenaManager(SourceGamesPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data/arenas.yml");
        load();
    }

    public void load() {
        arenas.clear();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("arenas");
        if (root == null) return;
        for (String key : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(key);
            if (s != null) arenas.put(key, Arena.load(key, s));
        }
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        ConfigurationSection root = yaml.createSection("arenas");
        for (Arena a : arenas.values()) {
            a.save(root.createSection(a.name()));
        }
        try {
            if (plugin.getConfig().getBoolean("backups.enabled", true)) {
                Backups.snapshot(file, new File(plugin.getDataFolder(), "backups"),
                        plugin.getConfig().getInt("backups.keep", 10));
            }
            file.getParentFile().mkdirs();
            // Escritura segura: temporal -> verificar que se lee -> reemplazar el original
            File tmp = new File(file.getParentFile(), file.getName() + ".tmp");
            yaml.save(tmp);
            YamlConfiguration check = YamlConfiguration.loadConfiguration(tmp);
            if (!arenas.isEmpty() && check.getConfigurationSection("arenas") == null) {
                throw new IOException("el archivo temporal no es válido");
            }
            try {
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            plugin.getLogger().severe("NO se guardaron las arenas (el archivo anterior se conserva): " + ex.getMessage());
        }
    }

    /** Lo que impide abrir la arena: datos incompletos, mínimo de jugadores mayor que la capacidad, juego desactivado. */
    public List<String> problems(Arena a) {
        List<String> out = new ArrayList<>(a.problems());
        YamlConfiguration game = plugin.games().config(a.gameId());
        if (game.getInt("min-players", 2) > a.maxPlayers()) out.add("players");
        if (!game.getBoolean("enabled", true)) out.add("game");
        return out;
    }

    public Arena get(String name) { return arenas.get(name); }
    public Collection<Arena> all() { return arenas.values(); }

    public boolean create(String name, String gameId) {
        if (arenas.containsKey(name)) return false;
        arenas.put(name, new Arena(name, gameId));
        save();
        return true;
    }

    /** Duplica una arena (límites, spawns, meta, lobby, teletransportes y bloques peligrosos). */
    public boolean copy(String source, String target) {
        Arena src = arenas.get(source);
        if (src == null || arenas.containsKey(target)) return false;
        YamlConfiguration tmp = new YamlConfiguration();
        ConfigurationSection section = tmp.createSection("copy");
        src.save(section);
        Arena copy = Arena.load(target, section);
        copy.setBusy(false);
        arenas.put(target, copy);
        save();
        return true;
    }

    public boolean delete(String name) {
        Arena removed = arenas.remove(name);
        if (removed == null) return false;
        save();
        return true;
    }

    public List<Arena> availableFor(String gameId) {
        List<Arena> out = new ArrayList<>();
        for (Arena a : arenas.values()) {
            if (a.gameId().equals(gameId) && a.isAvailable() && problems(a).isEmpty()) out.add(a);
        }
        return out;
    }

    public Arena anyContaining(Location loc) {
        for (Arena a : arenas.values()) {
            if (a.contains(loc)) return a;
        }
        return null;
    }

    public void setPos1(UUID id, Location loc) { pos1.put(id, loc.clone()); }
    public void setPos2(UUID id, Location loc) { pos2.put(id, loc.clone()); }
    public Location pos1(UUID id) { return pos1.get(id); }
    public Location pos2(UUID id) { return pos2.get(id); }
}
