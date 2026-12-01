package com.sourcegames.core;

import com.sourcegames.SourceGamesPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.time.Duration;
import java.util.List;

/** Mensajes MiniMessage centralizados desde messages.yml. */
public final class MessageService {

    private final SourceGamesPlugin plugin;
    private final MiniMessage mini = MiniMessage.miniMessage();
    private YamlConfiguration yaml;
    private String prefix = "";

    public MessageService(SourceGamesPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        yaml = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "messages.yml"));
        prefix = yaml.getString("prefix", "");
    }

    /** Parsea MiniMessage. Los pares clave/valor se insertan como texto plano (sin interpretar tags). */
    public Component parse(String raw, Object... kv) {
        TagResolver.Builder builder = TagResolver.builder();
        builder.resolver(Placeholder.parsed("prefix", prefix));
        for (int i = 0; i + 1 < kv.length; i += 2) {
            builder.resolver(Placeholder.unparsed(String.valueOf(kv[i]), String.valueOf(kv[i + 1])));
        }
        return mini.deserialize(raw, builder.build());
    }

    public Component get(String path, Object... kv) {
        return parse(yaml.getString(path, "<red>[" + path + "]"), kv);
    }

    public List<String> list(String path) { return yaml.getStringList(path); }

    public String plain(String raw) {
        return PlainTextComponentSerializer.plainText().serialize(mini.deserialize(raw));
    }

    public void send(CommandSender to, String path, Object... kv) {
        to.sendMessage(get(path, kv));
    }

    public void broadcast(String path, Object... kv) {
        Bukkit.broadcast(get(path, kv));
    }

    public void title(Player p, String titlePath, String subtitlePath, Object... kv) {
        p.showTitle(Title.title(get(titlePath, kv), get(subtitlePath, kv),
                Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(2), Duration.ofMillis(500))));
    }
}
