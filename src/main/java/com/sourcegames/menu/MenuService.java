package com.sourcegames.menu;

import com.sourcegames.SourceGamesPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Menús GUI desde menu.yml: /games (jugador) y /games admin. */
public final class MenuService implements Listener {

    private final SourceGamesPlugin plugin;
    private YamlConfiguration yaml;

    public MenuService(SourceGamesPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        yaml = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "menu.yml"));
    }

    public void openMain(Player p) { open(p, "main"); }

    public void openAdmin(Player p) { open(p, "admin"); }

    private void open(Player p, String menu) {
        ConfigurationSection root = yaml.getConfigurationSection(menu);
        if (root == null) return;
        int rows = root.getInt("rows", 3);
        Holder holder = new Holder(menu);
        Component title = plugin.messages().parse(root.getString("title", "SourceGames"));
        Inventory inv = Bukkit.createInventory(holder, rows * 9, title);
        holder.inventory = inv;

        Object[] kv = stateKeys(p);
        ConfigurationSection items = root.getConfigurationSection("items");
        if (items != null) {
            for (String key : items.getKeys(false)) {
                ConfigurationSection it = items.getConfigurationSection(key);
                if (it == null) continue;
                int slot = it.getInt("slot", -1);
                if (slot < 0 || slot >= rows * 9) continue;
                inv.setItem(slot, build(p, it, kv));
                holder.actions.put(slot, key);
            }
        }

        ConfigurationSection filler = yaml.getConfigurationSection("filler");
        if (filler != null) {
            ItemStack pane = build(p, filler, kv);
            for (int i = 0; i < inv.getSize(); i++) {
                if (inv.getItem(i) == null) inv.setItem(i, pane);
            }
        }
        p.openInventory(inv);
    }

    private Object[] stateKeys(Player p) {
        var events = plugin.events();
        return new Object[]{
                "player", p.getName(),
                "game", events.plainGameName(),
                "state", events.phase().name(),
                "count", events.participantCount(),
                "max", events.maxPlayers(),
                "seconds", events.secondsLeft()
        };
    }

    private ItemStack build(Player viewer, ConfigurationSection s, Object[] kv) {
        String headOwner = s.getString("head");
        Material material = headOwner != null ? Material.PLAYER_HEAD
                : Material.matchMaterial(s.getString("icon", "STONE"));
        ItemStack item = new ItemStack(material == null ? Material.STONE : material);
        ItemMeta meta = item.getItemMeta();

        if (meta instanceof SkullMeta skull) skull.setOwningPlayer(viewer);
        meta.displayName(plugin.messages().parse("<!italic>" + s.getString("name", " "), kv));

        List<Component> lore = new ArrayList<>();
        for (String line : s.getStringList("lore")) {
            lore.add(plugin.messages().parse("<!italic>" + line, kv).decoration(TextDecoration.ITALIC, false));
        }
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Holder h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != e.getView().getTopInventory()) return;
        String action = h.actions.get(e.getSlot());
        if (action != null) handle(p, h.menu, action);
    }

    private void handle(Player p, String menu, String action) {
        if (menu.equals("main")) {
            switch (action) {
                case "join" -> plugin.events().join(p);
                case "leave" -> plugin.events().leave(p);
                case "top" -> p.performCommand("games top");
                case "profile" -> p.performCommand("games profile");
                default -> { }
            }
            return;
        }
        switch (action) {
            case "start" -> p.performCommand("games admin start");
            case "cancel" -> p.performCommand("games admin cancel");
            case "arenas" -> p.performCommand("games admin arena list");
            case "minigames" -> p.performCommand("games admin toggle");
            case "stats" -> p.performCommand("games top");
            case "rewards", "sounds", "visuals" ->
                    p.sendMessage(plugin.messages().parse("<gray>Edita el archivo correspondiente y usa <yellow>/games admin reload</yellow>."));
            default -> { }
        }
    }

    private static final class Holder implements InventoryHolder {
        private final String menu;
        private final Map<Integer, String> actions = new HashMap<>();
        private Inventory inventory;

        Holder(String menu) {
            this.menu = menu;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
