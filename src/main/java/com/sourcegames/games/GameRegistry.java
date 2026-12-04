package com.sourcegames.games;

import com.sourcegames.SourceGamesPlugin;
import com.sourcegames.core.GameSession;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Catálogo de minijuegos disponibles y su configuración en games/*.yml. */
public final class GameRegistry {

    public static final List<String> IDS = List.of(
            "sumo", "knockback", "boxing", "parkour", "dropper", "tntrun", "spleef", "blockparty");

    private final SourceGamesPlugin plugin;
    private final Map<String, YamlConfiguration> configs = new HashMap<>();

    public GameRegistry(SourceGamesPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        configs.clear();
        for (String id : IDS) {
            File file = new File(plugin.getDataFolder(), "games/" + id + ".yml");
            configs.put(id, YamlConfiguration.loadConfiguration(file));
        }
    }

    public boolean exists(String id) { return configs.containsKey(id); }

    /** Configuración del juego; si el id no existe, una configuración vacía (evita errores). */
    public YamlConfiguration config(String id) { return configs.getOrDefault(id, new YamlConfiguration()); }

    public boolean isEnabled(String id) {
        return exists(id) && config(id).getBoolean("enabled", true);
    }

    public List<String> enabledIds() {
        return IDS.stream().filter(this::isEnabled).toList();
    }

    public String plainName(String id) {
        return plugin.messages().plain(config(id).getString("name", id));
    }

    public void setEnabled(String id, boolean value) {
        YamlConfiguration cfg = config(id);
        cfg.set("enabled", value);
        try {
            cfg.save(new File(plugin.getDataFolder(), "games/" + id + ".yml"));
        } catch (IOException ex) {
            plugin.getLogger().warning("No se pudo guardar games/" + id + ".yml: " + ex.getMessage());
        }
    }

    /** Crea una instancia nueva del minijuego para una sesión. */
    public MiniGame create(String id, GameSession session) {
        ConfigurationSection cfg = config(id);
        if (cfg == null) throw new IllegalArgumentException("Minijuego desconocido: " + id);
        return switch (id) {
            case "sumo" -> new SumoGame(plugin, session, cfg);
            case "knockback" -> new KnockbackGame(plugin, session, cfg);
            case "boxing" -> new BoxingGame(plugin, session, cfg);
            case "parkour" -> new ParkourGame(plugin, session, cfg);
            case "dropper" -> new DropperGame(plugin, session, cfg);
            case "tntrun" -> new TntRunGame(plugin, session, cfg);
            case "spleef" -> new SpleefGame(plugin, session, cfg);
            case "blockparty" -> new BlockPartyGame(plugin, session, cfg);
            default -> throw new IllegalArgumentException("Minijuego sin implementar: " + id);
        };
    }
}
