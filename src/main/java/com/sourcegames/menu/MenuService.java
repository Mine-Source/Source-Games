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
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import org.bukkit.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Motor de menús: menú del jugador (menu.yml) y entrada a la administración. */
public final class MenuService implements Listener {

    private final SourceGamesPlugin plugin;
    private final AdminMenu admin;
    private YamlConfiguration yaml;
    private YamlConfiguration cosmetics;

    public MenuService(SourceGamesPlugin plugin) {
        this.plugin = plugin;
        this.admin = new AdminMenu(plugin, this);
        reload();
    }

    public void reload() {
        yaml = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "menu.yml"));
        cosmetics = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "cosmetics.yml"));
    }

    public void openMain(Player p) {
        ConfigurationSection root = yaml.getConfigurationSection("main");
        if (root == null) return;
        MenuHolder holder = newMenu(root.getString("title", "SourceGames"), root.getInt("rows", 3));
        ConfigurationSection items = root.getConfigurationSection("items");
        if (items != null) {
            for (String key : items.getKeys(false)) {
                ConfigurationSection it = items.getConfigurationSection(key);
                if (it == null) continue;
                int slot = it.getInt("slot", -1);
                if (slot < 0 || slot >= holder.getInventory().getSize()) continue;
                holder.getInventory().setItem(slot, buildYamlItem(p, it));
                Consumer<Player> action = mainAction(key);
                if (action != null) holder.on(slot, action);
            }
        }
        p.openInventory(holder.getInventory());
    }

    private Consumer<Player> mainAction(String key) {
        return switch (key) {
            case "join" -> pl -> plugin.events().join(pl);
            case "leave" -> pl -> plugin.events().leave(pl);
            case "top" -> pl -> pl.performCommand("games top");
            case "profile" -> pl -> pl.performCommand("games profile");
            default -> null;
        };
    }

    public void openAdmin(Player p) {
        if (!p.hasPermission("sourcegames.admin")) {
            plugin.messages().send(p, "no-permission");
            return;
        }
        admin.openHome(p);
    }

    /** Crea un menú vacío con el fondo de relleno. */
    public MenuHolder newMenu(String title, int rows, Object... kv) {
        MenuHolder holder = new MenuHolder();
        Inventory inv = Bukkit.createInventory(holder, rows * 9, plugin.messages().parse(title, kv));
        holder.setInventory(inv);
        ItemStack pane = item(Material.GRAY_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, pane);
        return holder;
    }

    public void show(Player p, MenuHolder holder) {
        p.openInventory(holder.getInventory());
    }

    public void button(MenuHolder h, int slot, ItemStack item, Consumer<Player> action) {
        h.getInventory().setItem(slot, item);
        h.on(slot, action);
    }

    public void button(MenuHolder h, int slot, ItemStack item, Consumer<Player> left, Consumer<Player> right) {
        h.getInventory().setItem(slot, item);
        h.on(slot, left, right);
    }

    /** Crea un ítem con nombre y lore en MiniMessage, sin cursiva. kv son placeholders de texto plano. */
    public ItemStack item(Material material, String name, List<String> lore, Object... kv) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(plugin.messages().parse("<!italic>" + name, kv));
        List<Component> lines = new ArrayList<>();
        for (String line : lore) {
            lines.add(plugin.messages().parse("<!italic>" + line, kv).decoration(TextDecoration.ITALIC, false));
        }
        meta.lore(lines);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack buildYamlItem(Player viewer, ConfigurationSection s) {
        String headOwner = s.getString("head");
        Material material = headOwner != null ? Material.PLAYER_HEAD
                : Material.matchMaterial(s.getString("icon", "STONE"));
        ItemStack item = new ItemStack(material == null ? Material.STONE : material);
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof SkullMeta skull) {
            String texture = cosmetics.getString("heads.custom-texture", "");
            if (texture != null && !texture.isBlank()) {
                PlayerProfile profile = Bukkit.createProfile(
                        UUID.nameUUIDFromBytes(texture.getBytes(StandardCharsets.UTF_8)), "SourceGames");
                profile.setProperty(new ProfileProperty("textures", texture));
                skull.setPlayerProfile(profile);
            } else {
                skull.setOwningPlayer(viewer);
            }
        }
        Object[] kv = stateKeys(viewer);
        meta.displayName(plugin.messages().parse("<!italic>" + s.getString("name", " "), kv));
        List<Component> lore = new ArrayList<>();
        for (String line : s.getStringList("lore")) {
            lore.add(plugin.messages().parse("<!italic>" + line, kv).decoration(TextDecoration.ITALIC, false));
        }
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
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

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof MenuHolder h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != e.getView().getTopInventory()) return;
        MenuHolder.Click click = h.at(e.getSlot());
        if (click == null) return;
        Consumer<Player> action = e.isRightClick() ? click.right() : click.left();
        if (action != null) action.accept(p);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof MenuHolder) e.setCancelled(true);
    }
}
