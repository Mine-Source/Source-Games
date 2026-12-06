package com.sourcegames.core;

import com.sourcegames.SourceGamesPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registro en disco de los bloques que una partida cambió (data/pending-blocks.yml).
 * Si el servidor se cae a mitad de partida, al arrancar se restauran. Los bloques de mundos que
 * aún no están cargados se reintentan hasta que el mundo aparezca (o se agotan los intentos y queda
 * avisado en la consola).
 */
public final class BlockJournal {

    private static final int MAX_ATTEMPTS = 40;

    private final SourceGamesPlugin plugin;
    private final File file;
    private List<Map<?, ?>> leftover = new ArrayList<>();
    private Map<Location, BlockData> live;
    private long lastWrite;
    private BukkitTask pendingWrite;
    private BukkitTask recovery;
    private int attempts;

    public BlockJournal(SourceGamesPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data/pending-blocks.yml");
    }

    /** La partida avisa cada cambio. Escribe como mucho cada 2 segundos. */
    public synchronized void sessionChanged(Map<Location, BlockData> changes) {
        live = changes;
        if (System.currentTimeMillis() - lastWrite >= 2000L) {
            flushNow();
        } else if (pendingWrite == null) {
            pendingWrite = Bukkit.getScheduler().runTaskLater(plugin, () -> {
                pendingWrite = null;
                flushNow();
            }, 40L);
        }
    }

    /** Llamado al cerrar la partida, después de restaurar los bloques. */
    public synchronized void clearSession() {
        live = null;
        if (pendingWrite != null) {
            pendingWrite.cancel();
            pendingWrite = null;
        }
        save(List.of());
    }

    /** Al arrancar: carga lo que quedó de una partida interrumpida y lo restaura. */
    public void startRecovery() {
        if (!file.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        leftover = new ArrayList<>(yaml.getMapList("blocks"));
        if (leftover.isEmpty()) {
            delete();
            return;
        }
        plugin.getLogger().warning("Hay " + leftover.size() + " bloques de una partida interrumpida. Se restaurarán.");
        recovery = Bukkit.getScheduler().runTaskTimer(plugin, this::attempt, 20L * 3, 20L * 10);
    }

    private synchronized void flushNow() {
        lastWrite = System.currentTimeMillis();
        save(live == null ? List.of() : rowsOf(live));
    }

    /** Guarda de inmediato bloques que no se pudieron restaurar (su mundo no está cargado). */
    public synchronized void saveNow(Map<Location, BlockData> remaining) {
        live = null;
        leftover.addAll(rowsOf(remaining));
        save(List.of());
    }

    private static List<Map<?, ?>> rowsOf(Map<Location, BlockData> changes) {
        List<Map<?, ?>> rows = new ArrayList<>();
        for (Map.Entry<Location, BlockData> e : changes.entrySet()) {
            Location l = e.getKey();
            if (l.getWorld() == null) continue;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("world", l.getWorld().getName());
            row.put("x", l.getBlockX());
            row.put("y", l.getBlockY());
            row.put("z", l.getBlockZ());
            row.put("data", e.getValue().getAsString());
            rows.add(row);
        }
        return rows;
    }

    private synchronized void attempt() {
        attempts++;
        List<Map<?, ?>> remaining = new ArrayList<>();
        int restored = 0;
        for (Map<?, ?> row : leftover) {
            World w = Bukkit.getWorld(String.valueOf(row.get("world")));
            if (w == null) {
                remaining.add(row);
                continue;
            }
            try {
                BlockData data = Bukkit.createBlockData(String.valueOf(row.get("data")));
                w.getBlockAt(num(row, "x"), num(row, "y"), num(row, "z")).setBlockData(data, false);
                restored++;
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().severe("Bloque no restaurable, se descarta: " + row + " (" + ex.getMessage() + ")");
            }
        }
        leftover = remaining;
        if (restored > 0) plugin.getLogger().info("Restaurados " + restored + " bloques de una partida interrumpida.");

        if (leftover.isEmpty() || attempts >= MAX_ATTEMPTS) {
            if (!leftover.isEmpty()) {
                plugin.getLogger().severe(leftover.size() + " bloques no se pudieron restaurar (mundo sin cargar). "
                        + "Revisa data/pending-blocks.yml.");
            }
            if (recovery != null) recovery.cancel();
            save(List.of());
        }
    }

    /** Escribe la partida actual más lo pendiente de restaurar. Sin nada pendiente, borra el archivo. */
    private void save(List<Map<?, ?>> session) {
        List<Map<?, ?>> all = new ArrayList<>(session);
        all.addAll(leftover);
        if (all.isEmpty()) {
            delete();
            return;
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("blocks", all);
        try {
            file.getParentFile().mkdirs();
            File tmp = new File(file.getParentFile(), file.getName() + ".tmp");
            yaml.save(tmp);
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            plugin.getLogger().severe("No se pudo guardar data/pending-blocks.yml: " + ex.getMessage());
        }
    }

    private void delete() {
        if (file.exists() && !file.delete()) {
            plugin.getLogger().warning("No se pudo borrar data/pending-blocks.yml");
        }
    }

    private static int num(Map<?, ?> row, String key) {
        return row.get(key) instanceof Number n ? n.intValue() : 0;
    }
}
