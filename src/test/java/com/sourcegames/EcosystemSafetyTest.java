package com.sourcegames;

import com.sourcegames.core.GameSessionMarker;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EcosystemSafetyTest {
    @Test
    void worldControlIsOptInOnFreshInstall() throws Exception {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("config.yml")) {
            assertNotNull(input, "config.yml must be packaged");
            YamlConfiguration config = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(input, StandardCharsets.UTF_8));
            assertFalse(config.getBoolean("world-control.enabled", true),
                    "SourceGames must not take control of shared world time/weather by default");
        }
    }

    @Test
    void gameSessionMarkerIsStableAndDoesNotRequirePeerPluginApi() {
        assertEquals("sourcegames:active-session", GameSessionMarker.METADATA_KEY);
    }

    @Test
    void pluginDescriptorDeclaresNoSourcePluginDependencies() throws Exception {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("plugin.yml")) {
            assertNotNull(input, "plugin.yml must be packaged");
            YamlConfiguration descriptor = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(input, StandardCharsets.UTF_8));
            List<String> peers = List.of("SourceAdmin", "SourceChat", "SourceCore", "SourceEconomy", "SourceWarp");
            for (String peer : peers) {
                assertFalse(descriptor.getStringList("depend").stream().anyMatch(peer::equalsIgnoreCase),
                        "SourceGames must not require " + peer);
                assertFalse(descriptor.getStringList("softdepend").stream().anyMatch(peer::equalsIgnoreCase),
                        "SourceGames must not optionally depend on " + peer);
            }
        }
    }
}
