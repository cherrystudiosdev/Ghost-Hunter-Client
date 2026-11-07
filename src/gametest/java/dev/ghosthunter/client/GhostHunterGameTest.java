package dev.ghosthunter.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ghosthunter.client.gui.ClickGui;
import dev.ghosthunter.client.util.GameActions;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

/** Executes physical SDL input, module lifecycle and recovery paths in a live local world. */
@SuppressWarnings("UnstableApiUsage")
public final class GhostHunterGameTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        var gh = GhostHunterClientClient.instance();
        check(gh.modules.all().size() == 74, "Expected 74 modules");
        net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave save;
        try (var world = context.worldBuilder().create()) {
            save = world.getWorldSave();
            world.getConnection().waitForChunksRender();
            context.waitFor(client -> client.player != null && client.gui.screen() == null);
            context.getInput().pressKey(InputConstants.KEY_RSHIFT);
            context.waitForScreen(ClickGui.class);
            context.waitTicks(6);
            context.runOnClient(client -> gh.modules.set(gh.modules.find("NoBadEffects"), true, client));
            context.waitTicks(2);
            Path screenshot = context.takeScreenshot("ghosthunter-clickgui");
            check(Files.isRegularFile(screenshot), "Missing ClickGUI screenshot");
            checkScreenshot(screenshot, context.computeOnClient(client -> client.getWindow().getGuiScale()));
            context.getInput().pressKey(InputConstants.KEY_RSHIFT);
            context.waitFor(client -> client.gui.screen() == null);
            context.getInput().pressKey(InputConstants.KEY_RSHIFT);
            context.waitForScreen(ClickGui.class);
            context.getInput().pressKey(InputConstants.KEY_ESCAPE);
            context.waitFor(client -> client.gui.screen() == null);

            for (var module : gh.modules.all()) {
                context.runOnClient(client -> {
                    gh.modules.set(module, true, client);
                    check(module.enabled(), "Could not enable " + module.name);
                });
                context.waitTick();
                context.runOnClient(client -> {
                    if (module.name.equals("Freecam")) {
                        check(!GameActions.sameEntity(client.getCameraEntity(), client.player), "Freecam did not detach");
                    }
                    gh.modules.set(module, false, client);
                    if (module.name.equals("Freecam")) {
                        check(GameActions.sameEntity(client.getCameraEntity(), client.player), "Freecam left its camera active");
                    }
                    check(!module.enabled(), "Could not disable " + module.name);
                });
            }
            check(gh.modules.faults() == 0, "A module failed during the sequence");

            var blink = gh.modules.find("Blink");
            context.runOnClient(client -> gh.modules.set(blink, true, client));
            context.getInput().holdKeyFor(InputConstants.KEY_W, 12);
            context.runOnClient(client -> gh.modules.set(blink, false, client));
            context.waitTicks(5);
            check(context.computeOnClient(client -> client.player != null && client.level != null),
                    "Blink release disconnected the player");

            var random = new Random(263);
            var modules = gh.modules.all();
            for (int i = 0; i < 300; i++) {
                var module = modules.get(random.nextInt(modules.size()));
                context.runOnClient(client -> gh.modules.toggle(module, client));
                if (i % 5 == 0) context.waitTick();
            }
            context.runOnClient(client -> modules.forEach(module -> gh.modules.set(module, false, client)));
            world.getServer().runCommand("execute in minecraft:the_nether run tp @a 0 90 0");
            context.waitFor(client -> client.level != null
                    && client.level.dimension().equals(net.minecraft.world.level.Level.NETHER));
            context.runOnClient(client -> gh.modules.set(gh.modules.find("AutoRespawn"), true, client));
            var beforeDeath = context.computeOnClient(client -> client.player);
            world.getServer().runCommand("kill @a");
            context.waitFor(client -> client.player != null && !GameActions.sameEntity(client.player, beforeDeath) && client.player.isAlive());
            context.runOnClient(client -> gh.modules.set(gh.modules.find("AutoRespawn"), false, client));
            context.runOnClient(client -> {
                Path directory = FabricLoader.getInstance().getConfigDir().resolve("ghosthunter");
                Path file = directory.resolve("broken.json");
                Files.createDirectories(directory);
                Files.writeString(file, "{\"schema\":1,\"modules\":");
                gh.modules.set(gh.modules.find("Hud"), true, client);
                check(!gh.config.load("broken", client) && !gh.modules.active("Hud"), "Corrupt profile did not reset");
            });
        } catch (java.io.IOException failure) {
            throw new java.io.UncheckedIOException(failure);
        }
        try (var world = save.open()) {
            world.getConnection().waitForChunksDownload();
            context.waitFor(client -> client.player != null);
            check(gh.modules.faults() == 0, "A module failed during the soak");
        }
        LoggerFactory.getLogger("Ghost Hunter QA").info(
                "PASS: 74/74 enabled and disabled, 300 seeded toggles, Blink release, Right Shift and Escape, dimension change, death/respawn, corrupt config, world rejoin, screenshot");
    }

    private static void checkScreenshot(Path file, int scale) throws java.io.IOException {
        var image = java.util.Objects.requireNonNull(ImageIO.read(file.toFile()), "Unreadable GUI screenshot");
        check(scale > 0, "Invalid GUI scale");
        int width = (image.getWidth() + scale - 1) / scale;
        int panelWidth = Math.min(118, Math.max(1, (width - 24) / 5));
        int renderLeft = 4 + panelWidth + 4;
        int pixel = image.getRGB((renderLeft + 2) * scale, 24 * scale);
        check((pixel & 0xffffff) == 0x3d4dff, "Render panel active row color or position differs");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}



