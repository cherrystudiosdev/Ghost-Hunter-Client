package dev.ghosthunter.client;

import static org.junit.jupiter.api.Assertions.*;

import dev.ghosthunter.client.config.ConfigStore;
import dev.ghosthunter.client.config.Friends;
import dev.ghosthunter.client.core.Setting.EnumSetting;
import dev.ghosthunter.client.core.Setting.KeybindSetting;
import dev.ghosthunter.client.core.Setting.NumberSetting;
import dev.ghosthunter.client.util.CommandLine;
import dev.ghosthunter.client.util.GameActions;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class FuzzTest {
    @Provide Arbitrary<String> text() {
        return Arbitraries.strings().all().ofMaxLength(2048).injectNull(0.04);
    }

    @Provide Arbitrary<Double> numbers() {
        return finiteOrSpecial().injectNull(0.05);
    }

    @Provide Arbitrary<Double> finiteOrSpecial() {
        return Arbitraries.oneOf(Arbitraries.doubles().between(-1e12, 1e12),
                Arbitraries.of(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY,
                        -Double.MAX_VALUE, Double.MAX_VALUE, Double.MIN_VALUE, 0.0));
    }

    @Property(tries = 1500) void corruptBytesNeverEscape(@ForAll byte @net.jqwik.api.constraints.Size(max = 2048) [] data) {
        assertDoesNotThrow(() -> ConfigStore.parse(data));
    }

    @Property(tries = 1500) void unicodeJsonAndCommandsAreBounded(@ForAll("text") String input) {
        assertDoesNotThrow(() -> ConfigStore.parse(input == null ? null : input.getBytes(StandardCharsets.UTF_8)));
        var command = CommandLine.parse(input);
        if (command != null) {
            assertTrue(command.args().size() <= 4);
            assertTrue(input.length() <= CommandLine.MAX_LENGTH);
            assertTrue(command.name().matches("[a-z]{1,24}"));
        }
    }

    @Property(tries = 1000) void numericSettingsAlwaysRemainInRange(@ForAll("numbers") Double input) {
        var reach = new NumberSetting("Reach", 3.5, 3, 6, 0.1);
        var hitbox = new NumberSetting("Padding", 0.15, 0, 0.6, 0.05);
        var timer = new NumberSetting("Timer", 1.1, 0.5, 1.5, 0.05);
        for (var setting : List.of(reach, hitbox, timer)) {
            setting.set(input);
            assertTrue(Double.isFinite(setting.get()) && setting.fraction() >= 0 && setting.fraction() <= 1);
            if (input != null) setting.setFraction(input);
            assertTrue(Double.isFinite(setting.get()) && setting.get() >= setting.min && setting.get() <= setting.max);
        }
    }

    @Property(tries = 1000) void enumAndBindSetAreSafe(@ForAll("text") String input) {
        var choice = new EnumSetting("Mode", "One", "One", "Two");
        choice.set(input);
        assertTrue(List.of("One", "Two").contains(choice.get()));
        var key = new KeybindSetting("Key");
        key.set(input);
        assertTrue(key.get().length() <= 80);
        assertDoesNotThrow(() -> dev.ghosthunter.client.util.Keys.resolve(key.get()));
    }

    @Property(tries = 1000) void rotationsRayAndTimerStayFinite(@ForAll("finiteOrSpecial") double x,
            @ForAll("finiteOrSpecial") double y, @ForAll("finiteOrSpecial") double z) {
        Vec3 point = new Vec3(x, y, z);
        float[] angles = GameActions.angles(Vec3.ZERO, point);
        assertTrue(Float.isFinite(angles[0]) && Math.abs(angles[0]) <= 180);
        assertTrue(Float.isFinite(angles[1]) && Math.abs(angles[1]) <= 90);
        GameActions.intersection(new AABB(-1, -1, -1, 1, 1, 1), point, Vec3.ZERO)
                .ifPresent(hit -> assertTrue(Double.isFinite(hit.lengthSqr())));
        assertTrue(Double.isFinite(50 / GameActions.finite(x, 1, 0.5, 1.5)));
    }

    @Property(tries = 1000) void friendAndProfileInputsCannotTraverse(@ForAll("text") String value) {
        var friends = new Friends();
        boolean accepted = friends.add(value);
        assertEquals(Friends.valid(value), accepted);
        if (accepted) {
            assertTrue(friends.contains(value));
            assertTrue(friends.remove(value));
        }
        if (ConfigStore.validProfile(value)) {
            assertTrue(value.matches("[A-Za-z0-9_-]{1,32}"));
            assertFalse(value.matches("(?i:con|prn|aux|nul|com[0-9]|lpt[0-9])"));
        }
    }
}

