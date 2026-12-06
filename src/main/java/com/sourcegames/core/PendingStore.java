package com.sourcegames.core;

import com.sourcegames.SourceGamesPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/** Snapshots de jugadores en partida, persistidos para recuperarlos tras un reinicio. */
public final class PendingStore {

    private final SourceGamesPlugin plugin;
    private final File file;
    private final YamlConfiguration yaml;

    public PendingStore(SourceGamesPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data/pending.yml");
        this.yaml = YamlConfiguration.loadConfiguration(file);
    }

    public synchronized void save(UUID id, PlayerSnapshot snapshot) {
        ConfigurationSection section = yaml.createSection(id.toString());
        snapshot.writeTo(section);
        flush();
    }

    public synchronized boolean has(UUID id) {
        return yaml.contains(id.toString());
    }

    public synchronized PlayerSnapshot take(UUID id) {
        ConfigurationSection section = yaml.getConfigurationSection(id.toString());
        if (section == null) return null;
        PlayerSnapshot snapshot = PlayerSnapshot.readFrom(section);
        yaml.set(id.toString(), null);
        flush();
        return snapshot;
    }

    public synchronized void remove(UUID id) {
        take(id);
    }

    private void flush() {
        try {
            file.getParentFile().mkdirs();
            File tmp = new File(file.getParentFile(), file.getName() + ".tmp");
            yaml.save(tmp);
            try {
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            plugin.getLogger().warning("No se pudo guardar pending.yml: " + ex.getMessage());
        }
    }
}
