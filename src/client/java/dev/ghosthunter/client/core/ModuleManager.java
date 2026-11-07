package dev.ghosthunter.client.core;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Runs feature callbacks on the client thread and quarantines failed modules. */
public final class ModuleManager {
    private static final Logger LOG = LoggerFactory.getLogger("Ghost Hunter");
    private final Map<String, Module> modules = new LinkedHashMap<>();
    private ClientLevel lastLevel;
    private net.minecraft.client.player.LocalPlayer lastPlayer;
    private int faults;

    public Module add(Category category, String name, String description) {
        Module module = new Module(category, name, description);
        if (modules.putIfAbsent(key(name), module) != null) throw new IllegalArgumentException(name);
        return module;
    }

    private static String key(String name) { return name.toLowerCase(Locale.ROOT); }
    public Module find(String name) { return modules.get(key(name)); }
    public List<Module> all() { return List.copyOf(modules.values()); }
    public boolean active(String name) {
        Module module = find(name);
        return module != null && module.enabled();
    }
    public int faults() { return faults; }

    public void toggle(Module module, Minecraft client) {
        set(module, !module.enabled(), client);
    }

    public void set(Module module, boolean enabled, Minecraft client) {
        if (module.enabled() == enabled) return;
        module.setEnabled(enabled);
        if (!enabled) cleanup(module, client);
    }

    @SuppressWarnings("ReferenceEquality") // Entity equality can reuse a network ID across respawn.
    public void tick(Minecraft client) {
        if (lastLevel != client.level || lastPlayer != client.player) {
            for (Module module : modules.values()) if (module.enabled()) cleanup(module, client);
            lastLevel = client.level;
            lastPlayer = client.player;
        }
        if (client.player == null || client.level == null || client.gameMode == null) return;
        for (Module module : modules.values()) {
            if (module.enabled() && module.tick != null) {
                run(module.name, client, () -> module.tick.accept(client));
            }
        }
    }

    public void run(String name, Minecraft client, Runnable handler) {
        call(name, client, () -> {
            handler.run();
            return true;
        }, false);
    }

    public <T> T call(String name, Minecraft client, Supplier<T> handler, T fallback) {
        return call(name, client, handler, fallback, false);
    }

    public <T> T callDeferred(String name, Minecraft client, Supplier<T> handler, T fallback) {
        return call(name, client, handler, fallback, true);
    }

    private <T> T call(String name, Minecraft client, Supplier<T> handler, T fallback, boolean deferred) {
        Module module = find(name);
        if (module == null || (!module.enabled() && !deferred)) return fallback;
        try {
            return handler.get();
        } catch (RuntimeException | LinkageError error) {
            module.setEnabled(false);
            fault(module, client, error);
            cleanup(module, client);
            return fallback;
        }
    }

    private void cleanup(Module module, Minecraft client) {
        if (module.cleanup == null) return;
        try {
            module.cleanup.accept(client);
        } catch (RuntimeException | LinkageError error) {
            module.setEnabled(false);
            fault(module, client, error);
        }
    }

    private void fault(Module module, Minecraft client, Throwable error) {
        faults++;
        LOG.error("Disabled {} after a feature failure", module.name, error);
        if (client != null && client.gui != null) {
            client.gui.hud.getChat().addClientSystemMessage(Component.literal("[Ghost Hunter] Disabled " + module.name));
        }
    }
}




