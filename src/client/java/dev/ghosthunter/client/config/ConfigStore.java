package dev.ghosthunter.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.Strictness;
import dev.ghosthunter.client.core.Module;
import dev.ghosthunter.client.core.ModuleManager;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Bounded versioned JSON with atomic replacement and validated profile paths. */
public final class ConfigStore {
    public record Placement(int x, int y, boolean collapsed) { }

    private static final int SCHEMA = 1;
    public static final int MAX_BYTES = 262_144;
    private static final Logger LOG = LoggerFactory.getLogger("Ghost Hunter");
    private static final Gson GSON = new GsonBuilder().setStrictness(Strictness.STRICT)
            .setPrettyPrinting().create();

    private final Path directory;
    private final ModuleManager modules;
    public final Friends friends = new Friends();
    public final Map<String, Placement> placements = new LinkedHashMap<>();

    public ConfigStore(Path directory, ModuleManager modules) {
        this.directory = directory;
        this.modules = modules;
    }

    public static boolean validProfile(String name) {
        if (name == null || !name.matches("[A-Za-z0-9_-]{1,32}")) return false;
        return !name.toLowerCase(Locale.ROOT).matches("con|prn|aux|nul|com[0-9]|lpt[0-9]");
    }

    private Path path(String profile) {
        if (!validProfile(profile)) throw new IllegalArgumentException("Invalid profile");
        return directory.resolve(profile.toLowerCase(Locale.ROOT) + ".json");
    }

    public boolean save(String profile) {
        if (!validProfile(profile)) return false;
        Path temporary = null;
        try {
            Files.createDirectories(directory);
            temporary = Files.createTempFile(directory, ".ghosthunter-", ".tmp");
            byte[] data = GSON.toJson(snapshot()).getBytes(StandardCharsets.UTF_8);
            if (data.length > MAX_BYTES) throw new IOException("Configuration is too large");
            Files.write(temporary, data);
            Files.move(temporary, path(profile), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException | RuntimeException failure) {
            LOG.warn("Could not save Ghost Hunter profile {}", profile, failure);
            return false;
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException failure) {
                    LOG.warn("Could not remove temporary profile file", failure);
                }
            }
        }
    }

    public boolean load(String profile, Minecraft client) {
        if (!validProfile(profile)) return false;
        Path file = path(profile);
        if (Files.notExists(file)) return false;
        JsonObject document;
        try (InputStream input = Files.newInputStream(file)) {
            document = parse(input.readNBytes(MAX_BYTES + 1));
        } catch (IOException | RuntimeException failure) {
            LOG.warn("Could not read Ghost Hunter profile {}", profile, failure);
            document = null;
        }
        apply(document == null ? new JsonObject() : document, client);
        if (document == null) LOG.warn("Restored defaults for invalid Ghost Hunter profile {}", profile);
        return document != null;
    }

    public static JsonObject parse(byte[] data) {
        if (data == null || data.length > MAX_BYTES) return null;
        try {
            String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(data)).toString();
            JsonObject object = GSON.fromJson(text, JsonObject.class);
            return object != null && object.get("schema") instanceof com.google.gson.JsonPrimitive schema
                    && schema.isNumber() && schema.getAsString().equals(Integer.toString(SCHEMA))
                    ? object : null;
        } catch (IOException | RuntimeException invalid) {
            return null;
        }
    }

    private JsonObject snapshot() {
        JsonObject root = new JsonObject();
        root.addProperty("schema", SCHEMA);
        JsonObject entries = new JsonObject();
        for (Module module : modules.all()) {
            JsonObject entry = new JsonObject();
            entry.addProperty("enabled", module.enabled());
            entry.add("bind", module.bind.encode());
            module.settings().forEach(setting -> entry.add(setting.name(), setting.encode()));
            entries.add(module.name, entry);
        }
        root.add("modules", entries);
        JsonArray friendList = new JsonArray();
        friends.names().forEach(friendList::add);
        root.add("friends", friendList);
        JsonObject layout = new JsonObject();
        placements.forEach((name, placement) -> {
            JsonObject point = new JsonObject();
            point.addProperty("x", placement.x());
            point.addProperty("y", placement.y());
            point.addProperty("collapsed", placement.collapsed());
            layout.add(name, point);
        });
        root.add("layout", layout);
        return root;
    }

    private void apply(JsonObject document, Minecraft client) {
        JsonObject entries = object(document.get("modules"));
        for (Module module : modules.all()) modules.set(module, false, client);
        for (Module module : modules.all()) {
            JsonObject entry = object(entries.get(module.name));
            module.bind.read(entry.get("bind"));
            module.settings().forEach(setting -> setting.read(entry.get(setting.name())));
            modules.set(module, flag(entry.get("enabled")), client);
        }
        friends.clear();
        if (document.get("friends") instanceof JsonArray array) {
            for (JsonElement friend : array) {
                if (friend.isJsonPrimitive() && friend.getAsJsonPrimitive().isString()) friends.add(friend.getAsString());
            }
        }
        placements.clear();
        object(document.get("layout")).entrySet().forEach(entry -> {
            if (entry.getKey().length() <= 32 && placements.size() < 64) {
                JsonObject point = object(entry.getValue());
                placements.put(entry.getKey(), new Placement(coordinate(point.get("x")),
                        coordinate(point.get("y")), flag(point.get("collapsed"))));
            }
        });
    }

    private static JsonObject object(JsonElement value) {
        return value instanceof JsonObject object ? object : new JsonObject();
    }

    private static boolean flag(JsonElement value) {
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean()
                && value.getAsBoolean();
    }

    private static int coordinate(JsonElement value) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) return 0;
        double coordinate = value.getAsDouble();
        return Double.isFinite(coordinate) ? (int) Math.clamp(coordinate, -8192, 8192) : 0;
    }
}
