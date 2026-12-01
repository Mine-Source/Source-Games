package com.sourcegames.reward;

import com.sourcegames.SourceGamesPlugin;
import org.bukkit.Bukkit;
import org.bukkit.ConsoleCommandSender;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.io.File;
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

    public RewardService(SourceGamesPlugin plugin) {
        this.plugin = plugin;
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

    private void giveItems(UUID id, List<Map<?, ?>> items) {
        Player p = Bukkit.getPlayer(id);
        if (p == null) return;
        for (Map<?, ?> entry : items) {
            Material material = Material.matchMaterial(String.valueOf(entry.get("material")));
            if (material == null) continue;
            int amount = entry.get("amount") instanceof Number n ? n.intValue() : 1;
            p.getInventory().addItem(new ItemStack(material, amount))
                    .values()
                    .forEach(left -> p.getWorld().dropItemNaturally(p.getLocation(), left));
        }
    }

    private void runCommands(List<String> commands, String name) {
        for (String command : commands) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("{player}", name));
        }
    }
}
