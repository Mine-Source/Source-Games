package com.sourcegames.arena;

import com.sourcegames.SourceGamesPlugin;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Administra las arenas y su persistencia en arenas.yml. */
public final class ArenaManager {

    private final SourceGamesPlugin plugin;
    private final File file;
    private final Map<String, Arena> arenas = new LinkedHashMap<>();
    private final Map<UUID, Location> pos1 = new HashMap<>();
    private final Map<UUID, Location> pos2 = new HashMap<>();

    public ArenaManager(SourceGamesPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "arenas.yml");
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
            file.getParentFile().mkdirs();
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("No se pudo guardar arenas.yml: " + ex.getMessage());
        }
    }

    public Arena get(String name) { return arenas.get(name); }
    public Collection<Arena> all() { return arenas.values(); }

    public boolean create(String name, String gameId) {
        if (arenas.containsKey(name)) return false;
        arenas.put(name, new Arena(name, gameId));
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
            if (a.gameId().equals(gameId) && a.isAvailable()) out.add(a);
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
