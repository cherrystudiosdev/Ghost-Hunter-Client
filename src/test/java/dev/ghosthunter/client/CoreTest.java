package dev.ghosthunter.client;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.platform.InputConstants;
import dev.ghosthunter.client.config.ConfigStore;
import dev.ghosthunter.client.config.ConfigStore.Placement;
import dev.ghosthunter.client.config.Friends;
import dev.ghosthunter.client.core.Category;
import dev.ghosthunter.client.core.ModuleManager;
import dev.ghosthunter.client.core.Setting.BooleanSetting;
import dev.ghosthunter.client.core.Setting.ColorSetting;
import dev.ghosthunter.client.core.Setting.EnumSetting;
import dev.ghosthunter.client.core.Setting.KeybindSetting;
import dev.ghosthunter.client.core.Setting.NumberSetting;
import dev.ghosthunter.client.util.CommandLine;
import dev.ghosthunter.client.util.GameActions;
import dev.ghosthunter.client.util.Keys;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class CoreTest {
    @TempDir Path directory;

    @Test void numericBoundsAndStepping() {
        var number = new NumberSetting("Reach", 3.5, 3, 6, 0.1);
        number.set(3.64);
        assertEquals(3.6, number.get(), 1e-9);
        number.set(100.0);
        assertEquals(6.0, number.get());
        number.set(-100.0);
        assertEquals(3.0, number.get());
        number.set(Double.NaN);
        assertEquals(3.5, number.get());
        number.set(null);
        assertEquals(3.5, number.get());
    }

    @Test void enumWrapsAndRejectsUnknownValues() {
        var setting = new EnumSetting("Weather", "Clear", "Clear", "Rain", "Thunder");
        setting.cycle(-1);
        assertEquals("Thunder", setting.get());
        setting.cycle(1);
        assertEquals("Clear", setting.get());
        setting.set("Anything");
        assertEquals("Clear", setting.get());
    }

    @Test void strictSettingTypesAndColorRoundTrip() {
        var color = new ColorSetting("Color", 0x123456);
        color.set(0x789abc);
        var encoded = color.encode();
        color.reset();
        color.read(encoded);
        assertEquals(0xff789abc, color.get());
        var toggle = new BooleanSetting("Flag", false);
        toggle.read(new JsonPrimitive("true"));
        assertFalse(toggle.get());
    }

    @Test void profileRoundTrip() {
        var modules = new ModuleManager();
        var module = modules.add(Category.RENDER, "Fixture", "Test fixture");
        var setting = module.setting(new BooleanSetting("Flag", false));
        var store = new ConfigStore(directory, modules);
        store.friends.add("PlayerA");
        store.placements.put("RENDER", new Placement(28, 90, true));
        modules.set(module, true, null);
        module.bind.set("key.keyboard.k");
        setting.set(true);
        assertTrue(store.save("Practice"));
        assertTrue(Files.isRegularFile(directory.resolve("practice.json")));
        modules.set(module, false, null);
        setting.reset();
        module.bind.reset();
        store.friends.clear();
        store.placements.clear();
        assertTrue(store.load("PRACTICE", null));
        assertTrue(setting.get());
        assertTrue(module.enabled());
        assertEquals("key.keyboard.k", module.bind.get());
        assertTrue(store.friends.contains("PLAYERA"));
        assertEquals(new Placement(28, 90, true), store.placements.get("RENDER"));
    }

    @Test void corruptProfileResetsAndMissingProfilePreservesCurrentState() throws Exception {
        var modules = new ModuleManager();
        var module = modules.add(Category.RENDER, "Fixture", "Test fixture");
        var store = new ConfigStore(directory, modules);
        modules.set(module, true, null);
        assertFalse(store.load("missing", null));
        assertTrue(module.enabled());
        Files.writeString(directory.resolve("broken.json"), "{\"schema\":1,\"friends\":[");
        assertFalse(store.load("broken", null));
        assertFalse(module.enabled());
        assertFalse(store.save("../outside"));
    }

    @Test void friendsAreCanonicalAndValidated() {
        var friends = new Friends();
        assertTrue(friends.add("Example_42"));
        assertFalse(friends.add("EXAMPLE_42"));
        assertFalse(friends.add("../example"));
        assertFalse(friends.add("🦉"));
        assertTrue(friends.remove("EXAMPLE_42"));
        assertTrue(friends.names().isEmpty());
    }

    @Test void profileNamesRejectDeviceNamesAndTraversal() {
        assertTrue(ConfigStore.validProfile("Mine-42"));
        for (String invalid : List.of("", "../outside", "CON", "COM3", "lpt9", "my.profile", "x".repeat(33))) {
            assertFalse(ConfigStore.validProfile(invalid));
        }
    }

    @Test void commandParserValidatesPrefixControlsAndArityBudget() {
        assertEquals(new CommandLine("bind", List.of("Hud", "k")), CommandLine.parse(".BiNd  Hud k"));
        assertNull(CommandLine.parse("hello"));
        assertNull(CommandLine.parse(".bind Hud\tK"));
        assertNull(CommandLine.parse(".help " + "x".repeat(257)));
        assertNull(CommandLine.parse(".help a b c d e"));
    }

    @Test void keyResolutionUses26_3PhysicalKeys() {
        assertEquals(InputConstants.KEY_RSHIFT, Keys.resolve("right.shift").getValue());
        assertEquals(InputConstants.KEY_K, Keys.resolve("K").getValue());
        assertEquals(InputConstants.MOUSE_BUTTON_MIDDLE, Keys.resolve("key.mouse.middle").getValue());
        assertEquals(InputConstants.UNKNOWN, Keys.resolve("key.keyboard.2147483647"));
        assertEquals(InputConstants.UNKNOWN, Keys.resolve("key.keyboardx4"));
        assertEquals(InputConstants.UNKNOWN, Keys.resolve(null));
        var key = new KeybindSetting("Bind");
        key.set("key.keyboard.k");
        key.set(null);
        assertEquals(KeybindSetting.UNBOUND, key.get());
    }

    @Test void cardinalRotationsAndRayBoxIntersection() {
        assertArrayEquals(new float[]{0, 0}, GameActions.angles(Vec3.ZERO, new Vec3(0, 0, 1)), 0.001f);
        assertArrayEquals(new float[]{-90, 0}, GameActions.angles(Vec3.ZERO, new Vec3(1, 0, 0)), 0.001f);
        AABB box = new AABB(-0.5, -0.5, 2, 0.5, 0.5, 3);
        assertEquals(new Vec3(0, 0, 2), GameActions.intersection(box, Vec3.ZERO, new Vec3(0, 0, 4)).orElseThrow());
        assertTrue(GameActions.intersection(box, Vec3.ZERO, new Vec3(0, 0, 1)).isEmpty());
        assertTrue(GameActions.intersection(box, Vec3.ZERO, new Vec3(Double.NaN, 0, 4)).isEmpty());
    }

    @Test void malformedUtf8AndDeepJsonReject() {
        assertNull(ConfigStore.parse(new byte[]{(byte) 0xc0, (byte) 0xaf}));
        assertNull(ConfigStore.parse(("{\"schema\":1,\"nested\":" + "[".repeat(10_000)
                + "0" + "]".repeat(10_000) + "}").getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        assertNull(ConfigStore.parse(new byte[ConfigStore.MAX_BYTES + 1]));
        assertNull(ConfigStore.parse("{\"schema\":1} []".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }

    @Test void faultDisablesOnlyTheFailingModuleAndRunsCleanup() {
        var modules = new ModuleManager();
        var cleanup = new java.util.concurrent.atomic.AtomicBoolean();
        var faulty = modules.add(Category.WORLD, "Faulty", "Test fixture").cleanup(client -> cleanup.set(true));
        var other = modules.add(Category.WORLD, "Other", "Test fixture");
        modules.set(faulty, true, null);
        modules.set(other, true, null);
        assertEquals(-1, modules.call("Faulty", null, () -> {
            throw new IllegalStateException("deliberate test fault");
        }, -1));
        assertFalse(faulty.enabled());
        assertTrue(other.enabled());
        assertTrue(cleanup.get());
        assertEquals(1, modules.faults());
    }
}
