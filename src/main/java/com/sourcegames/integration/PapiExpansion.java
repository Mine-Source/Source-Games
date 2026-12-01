package com.sourcegames.integration;

import com.sourcegames.SourceGamesPlugin;
import com.sourcegames.stats.StatsDatabase;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

/** Placeholders %sourcegames_...% (sólo se registra si PlaceholderAPI está instalado). */
public final class PapiExpansion extends PlaceholderExpansion {

    private final SourceGamesPlugin plugin;

    public PapiExpansion(SourceGamesPlugin plugin) {
        this.plugin = plugin;
    }

    @Override public String getIdentifier() { return "sourcegames"; }
    @Override public String getAuthor() { return "SourceGames"; }
    @Override public String getVersion() { return plugin.getDescription().getVersion(); }
    @Override public boolean persist() { return true; }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        var events = plugin.events();
        switch (params.toLowerCase()) {
            case "event", "state" -> { return events.phase().name().toLowerCase(); }
            case "game" -> { return events.plainGameName(); }
            case "participants" -> { return String.valueOf(events.participantCount()); }
            case "max" -> { return String.valueOf(events.maxPlayers()); }
            case "timeleft" -> { return String.valueOf(events.secondsLeft()); }
            default -> { }
        }
        if (player == null) return "";
        StatsDatabase.Profile pr = plugin.stats().cached(player.getUniqueId());
        return switch (params.toLowerCase()) {
            case "played" -> String.valueOf(pr.played());
            case "wins" -> String.valueOf(pr.wins());
            case "losses" -> String.valueOf(pr.losses());
            case "score" -> String.valueOf(pr.score());
            case "points" -> String.valueOf(pr.gamePoints());
            case "streak" -> String.valueOf(pr.streak());
            case "rank" -> "-";
            default -> null;
        };
    }
}
