package com.sourcegames.core;

import com.sourcegames.SourceGamesPlugin;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;

/** Sonidos centralizados configurados en sounds.yml. */
public final class SoundService {

    private final SourceGamesPlugin plugin;
    private YamlConfiguration yaml;

    public SoundService(SourceGamesPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        yaml = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "sounds.yml"));
    }

    public void play(Player player, String key) {
        Sound sound = resolve(key);
        if (sound != null) player.playSound(sound);
    }

    public void playAll(Iterable<? extends Player> players, String key) {
        Sound sound = resolve(key);
        if (sound == null) return;
        for (Player p : players) p.playSound(sound);
    }

    private Sound resolve(String key) {
        ConfigurationSection s = yaml.getConfigurationSection("sounds." + key);
        if (s == null || !s.getBoolean("enabled", true)) return null;
        try {
            Key id = Key.key(s.getString("sound", "minecraft:ui.button.click"));
            return Sound.sound(id, Sound.Source.MASTER,
                    (float) s.getDouble("volume", 1.0), (float) s.getDouble("pitch", 1.0));
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().warning("Sonido inválido en sounds.yml (" + key + "): " + ex.getMessage());
            return null;
        }
    }
}
