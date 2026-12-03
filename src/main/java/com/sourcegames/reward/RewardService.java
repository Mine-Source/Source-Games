package com.sourcegames.reward;

import com.sourcegames.SourceGamesPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Recompensas desde rewards.yml. Vault se usa por reflexión para no ser una dependencia obligatoria. */
public final class RewardService {

    public record Reward(double money, int points) {}

    private final SourceGamesPlugin plugin;
    private YamlConfiguration yaml;
    private Object economy;
    private Method depositMethod;
    private final File pendingFile;
    private final YamlConfiguration pending;

    public RewardService(SourceGamesPlugin plugin) {
        this.plugin = plugin;
        this.pendingFile = new File(plugin.getDataFolder(), "data/pending-rewards.yml");
        this.pending = YamlConfiguration.loadConfiguration(pendingFile);
        reload();
        hookVault();
    }

    public void reload() {
        yaml = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "rewards.yml"));
    }

    private void hookVault() {
        if (!Bukkit.getPluginManager().isPluginEnabled("Vault")) return;
        try {
            Class<?> type = Class.forName("net.milkbowl.vault.economy.Economy");
            RegisteredServiceProvider<?> rsp = Bukkit.getServicesManager().getRegistration(type);
            if (rsp == null) return;
            economy = rsp.getProvider();
            depositMethod = type.getMethod("depositPlayer", OfflinePlayer.class, double.class);
        } catch (ReflectiveOperationException ex) {
            plugin.getLogger().warning("Vault detectado, pero no se pudo usar la economía: " + ex.getMessage());
        }
    }

    /** Entrega premios. position 1..3 para posiciones; 0 para participación. */
    public Reward grant(UUID id, String name, int position) {
        double multiplier = plugin.getConfig().getDouble("rewards.multiplier", 1.0);
        double money = yaml.getDouble("participation.money", 0);
        int points = yaml.getInt("participation.points", 0);

        ConfigurationSection pos = position > 0 ? yaml.getConfigurationSection("positions." + position) : null;
        if (pos != null) {
            money = pos.getDouble("money", 0);
            points = pos.getInt("points", 0);
        }
        money *= multiplier;
        points = (int) Math.round(points * multiplier);

        pay(id, money);
        if (pos != null) {
            giveItems(id, pos.getMapList("items"));
            runCommands(pos.getStringList("commands"), name);
        }
        if (yaml.getBoolean("random-bonus.enabled", false)
                && Math.random() < yaml.getDouble("random-bonus.chance", 0.1)) {
            runCommands(yaml.getStringList("random-bonus.commands"), name);
        }
        return new Reward(money, points);
    }

    private void pay(UUID id, double amount) {
        if (amount <= 0 || economy == null || depositMethod == null) return;
        try {
            depositMethod.invoke(economy, Bukkit.getOfflinePlayer(id), amount);
        } catch (ReflectiveOperationException ex) {
            plugin.getLogger().warning("No se pudo depositar dinero: " + ex.getMessage());
        }
    }

    /** Si el jugador está desconectado, los objetos se guardan y se entregan al volver a entrar. */
    private void giveItems(UUID id, List<Map<?, ?>> items) {
        if (items.isEmpty()) return;
        Player p = Bukkit.getPlayer(id);
        if (p == null) {
            storePending(id, items);
            return;
        }
        for (Map<?, ?> entry : items) {
            ItemStack stack = toStack(entry);
            if (stack == null) continue;
            p.getInventory().addItem(stack).values()
                    .forEach(left -> p.getWorld().dropItemNaturally(p.getLocation(), left));
        }
    }

    private ItemStack toStack(Map<?, ?> entry) {
        Material material = Material.matchMaterial(String.valueOf(entry.get("material")));
        if (material == null) return null;
        int amount = entry.get("amount") instanceof Number n ? n.intValue() : 1;
        return new ItemStack(material, Math.max(1, amount));
    }

    private synchronized void storePending(UUID id, List<Map<?, ?>> items) {
        List<Map<?, ?>> current = new ArrayList<>(pending.getMapList(id + ".items"));
        current.addAll(items);
        pending.set(id + ".items", current);
        savePending();
    }

    /** Entrega los objetos que quedaron pendientes mientras el jugador estaba desconectado. */
    public synchronized void deliverPending(Player p) {
        List<Map<?, ?>> items = pending.getMapList(p.getUniqueId() + ".items");
        if (items.isEmpty()) return;
        for (Map<?, ?> entry : items) {
            ItemStack stack = toStack(entry);
            if (stack == null) continue;
            p.getInventory().addItem(stack).values()
                    .forEach(left -> p.getWorld().dropItemNaturally(p.getLocation(), left));
        }
        pending.set(p.getUniqueId().toString(), null);
        savePending();
        plugin.messages().send(p, "rewards.delivered");
    }

    private void savePending() {
        try {
            pendingFile.getParentFile().mkdirs();
            pending.save(pendingFile);
        } catch (IOException ex) {
            plugin.getLogger().warning("No se pudieron guardar las recompensas pendientes: " + ex.getMessage());
        }
    }

    private void runCommands(List<String> commands, String name) {
        for (String command : commands) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("{player}", name));
        }
    }
}
