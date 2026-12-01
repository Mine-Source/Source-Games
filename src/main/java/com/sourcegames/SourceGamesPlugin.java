package com.sourcegames;

import com.sourcegames.arena.ArenaManager;
import com.sourcegames.command.GamesCommand;
import com.sourcegames.core.EventManager;
import com.sourcegames.core.MessageService;
import com.sourcegames.core.PendingStore;
import com.sourcegames.core.SoundService;
import com.sourcegames.games.GameRegistry;
import com.sourcegames.integration.PapiExpansion;
import com.sourcegames.listener.GameListener;
import com.sourcegames.menu.MenuService;
import com.sourcegames.reward.RewardService;
import com.sourcegames.stats.StatsDatabase;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class SourceGamesPlugin extends JavaPlugin {

    private MessageService messages;
    private SoundService sounds;
    private PendingStore pending;
    private StatsDatabase stats;
    private RewardService rewards;
    private ArenaManager arenas;
    private GameRegistry games;
    private MenuService menus;
    private EventManager events;

    @Override
    public void onEnable() {
        saveDefaults();
        messages = new MessageService(this);
        sounds = new SoundService(this);
        pending = new PendingStore(this);
        stats = new StatsDatabase(this);
        rewards = new RewardService(this);
        arenas = new ArenaManager(this);
        games = new GameRegistry(this);
        menus = new MenuService(this);
        events = new EventManager(this);

        getServer().getPluginManager().registerEvents(new GameListener(this), this);
        getServer().getPluginManager().registerEvents(menus, this);

        GamesCommand command = new GamesCommand(this);
        getCommand("games").setExecutor(command);
        getCommand("games").setTabCompleter(command);

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new PapiExpansion(this).register();
        }

        events.start();
        getLogger().info("SourceGames habilitado con " + games.enabledIds().size() + " minijuegos activos.");
    }

    @Override
    public void onDisable() {
        if (events != null) events.shutdown();
        if (stats != null) stats.close();
    }

    private void saveDefaults() {
        saveDefaultConfig();
        for (String file : new String[]{"messages.yml", "menu.yml", "sounds.yml", "cosmetics.yml", "rewards.yml", "arenas.yml"}) {
            if (!new File(getDataFolder(), file).exists()) saveResource(file, false);
        }
        for (String id : GameRegistry.IDS) {
            String path = "games/" + id + ".yml";
            if (!new File(getDataFolder(), path).exists()) saveResource(path, false);
        }
    }

    public void reloadAll() {
        reloadConfig();
        messages.reload();
        sounds.reload();
        rewards.reload();
        games.reload();
        menus.reload();
        arenas.load();
        events.reloadCosmetics();
    }

    public MessageService messages() { return messages; }
    public SoundService sounds() { return sounds; }
    public PendingStore pending() { return pending; }
    public StatsDatabase stats() { return stats; }
    public RewardService rewards() { return rewards; }
    public ArenaManager arenas() { return arenas; }
    public GameRegistry games() { return games; }
    public MenuService menus() { return menus; }
    public EventManager events() { return events; }
}
