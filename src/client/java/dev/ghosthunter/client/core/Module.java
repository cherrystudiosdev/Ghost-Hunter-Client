package dev.ghosthunter.client.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;

/** Metadata, settings and client-thread lifecycle for one toggleable feature. */
public final class Module {
    public final String name;
    public final Category category;
    public final String description;
    public final Setting.KeybindSetting bind = new Setting.KeybindSetting("Bind");
    private final List<Setting<?>> settings = new ArrayList<>();
    private boolean enabled;
    Consumer<Minecraft> tick;
    Consumer<Minecraft> cleanup;

    Module(Category category, String name, String description) {
        this.category = category;
        this.name = name;
        this.description = description;
    }

    public boolean enabled() { return enabled; }
    void setEnabled(boolean value) { enabled = value; }
    public List<Setting<?>> settings() { return List.copyOf(settings); }

    public <T extends Setting<?>> T setting(T setting) {
        settings.add(Objects.requireNonNull(setting));
        return setting;
    }

    public Module tick(Consumer<Minecraft> callback) {
        tick = callback;
        return this;
    }

    public Module cleanup(Consumer<Minecraft> callback) {
        cleanup = callback;
        return this;
    }
}
