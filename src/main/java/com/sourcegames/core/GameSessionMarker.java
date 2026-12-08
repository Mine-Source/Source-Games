package com.sourcegames.core;

import com.sourcegames.SourceGamesPlugin;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;

/** Optional, dependency-free signal for administration plugins while a player snapshot is authoritative. */
public final class GameSessionMarker {
    public static final String METADATA_KEY = "sourcegames:active-session";

    private GameSessionMarker() { }

    public static void mark(SourceGamesPlugin plugin, Player player) {
        player.setMetadata(METADATA_KEY, new FixedMetadataValue(plugin, true));
    }

    public static void clear(SourceGamesPlugin plugin, Player player) {
        player.removeMetadata(METADATA_KEY, plugin);
    }
}
