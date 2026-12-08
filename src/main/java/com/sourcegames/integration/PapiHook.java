package com.sourcegames.integration;

import com.sourcegames.SourceGamesPlugin;

/** PlaceholderAPI lifecycle bridge; loaded only when the optional provider is enabled. */
public final class PapiHook {
    private static PapiExpansion expansion;

    private PapiHook() { }

    public static boolean register(SourceGamesPlugin plugin) {
        if (expansion != null) return true;
        try {
            PapiExpansion candidate = new PapiExpansion(plugin);
            if (!candidate.register()) {
                plugin.getLogger().warning("PlaceholderAPI está instalado, pero no se pudo registrar %sourcegames_*%.");
                return false;
            }
            expansion = candidate;
            return true;
        } catch (RuntimeException | LinkageError ex) {
            plugin.getLogger().warning("La integración de PlaceholderAPI falló de forma aislada: " + ex.getClass().getSimpleName());
            return false;
        }
    }

    public static void unregister() {
        PapiExpansion current = expansion;
        expansion = null;
        if (current != null) {
            try {
                current.unregister();
            } catch (RuntimeException | LinkageError ignored) {
                // PlaceholderAPI may already be shutting down.
            }
        }
    }
}
