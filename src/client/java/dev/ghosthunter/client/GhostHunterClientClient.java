package dev.ghosthunter.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ghosthunter.client.config.ConfigStore;
import dev.ghosthunter.client.core.ModuleManager;
import dev.ghosthunter.client.gui.ClickGui;
import dev.ghosthunter.client.gui.Terminal;
import dev.ghosthunter.client.modules.CombatModules;
import dev.ghosthunter.client.modules.MiscModules;
import dev.ghosthunter.client.modules.MovementModules;
import dev.ghosthunter.client.modules.PlayerModules;
import dev.ghosthunter.client.modules.WorldModules;
import dev.ghosthunter.client.render.Hud;
import dev.ghosthunter.client.render.WorldOverlays;
import dev.ghosthunter.client.util.Keys;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Fabric entrypoint and shared client-thread services. */
public final class GhostHunterClientClient implements ClientModInitializer {
    private static volatile GhostHunterClientClient instance;
    public final ModuleManager modules = new ModuleManager();
    public final ConfigStore config = new ConfigStore(FabricLoader.getInstance().getConfigDir().resolve("ghosthunter"), modules);
    public final PlayerModules player = new PlayerModules(this);
    private final WorldOverlays overlays = new WorldOverlays(this);
    public final Hud hud = new Hud(this);
    public final CombatModules combat = new CombatModules(this);
    public final MovementModules movement = new MovementModules(this);
    public final MiscModules misc = new MiscModules(this);
    public final WorldModules world = new WorldModules(this);
    private KeyMapping guiKey;
    private KeyMapping terminalKey;
    private boolean guiPressed;
    private boolean terminalPressed;

    public static GhostHunterClientClient instance() { return instance; }
    public boolean matchesGuiKey(net.minecraft.client.input.KeyEvent event) { return guiKey.matches(event); }
    public boolean matchesGuiMouse(net.minecraft.client.input.MouseButtonEvent event) { return guiKey.matchesMouse(event); }
    public int accentColor() { return overlays.accentColor(); }
    public void save() { config.save("default"); }

    @Override public void onInitializeClient() {
        var controls = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("ghosthunter", "controls"));
        guiKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.ghosthunter.clickgui",
                InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT, controls));
        terminalKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.ghosthunter.terminal",
                InputConstants.Type.KEYBOARD, InputConstants.KEY_GRAVE, controls));

        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> config.load("default", mc));
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> save());
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            if (!message.startsWith(".") || !modules.active("Terminal")) return true;
            Minecraft mc = Minecraft.getInstance();
            modules.run("Terminal", mc, () -> mc.gui.hud.getChat().addClientSystemMessage(Component.literal(Terminal.execute(message, mc))));
            return false;
        });
        HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR,
                Identifier.fromNamespaceAndPath("ghosthunter", "overlay"), (graphics, delta) -> {
                    Minecraft mc = Minecraft.getInstance();
                    int width = graphics.guiWidth();
                    int height = graphics.guiHeight();
                    overlays.draw(graphics, mc, width, height, delta.getGameTimeDeltaPartialTick(false));
                    if (!(mc.gui.screen() instanceof ClickGui)) {
                        modules.run("Hud", mc, () -> hud.draw(graphics, mc, width, height, false));
                    }
                });
        publish(this);
    }

    private static void publish(GhostHunterClientClient client) {
        instance = client;
    }

    private void tick(Minecraft mc) {
        boolean guiClick = guiKey.consumeClick();
        while (guiKey.consumeClick()) { /* Coalesce repeat events. */ }
        boolean terminalClick = terminalKey.consumeClick();
        while (terminalKey.consumeClick()) { /* Coalesce repeat events. */ }
        if (!guiKey.isDown()) guiPressed = false;
        if (!terminalKey.isDown()) terminalPressed = false;
        if (mc.player != null && mc.level != null && mc.gui.screen() == null) {
            if (guiClick && !guiPressed) {
                guiPressed = true;
                mc.gui.setScreen(new ClickGui(this));
            } else if (terminalClick && !terminalPressed) {
                terminalPressed = true;
                modules.run("Terminal", mc, () -> mc.gui.setScreen(new Terminal()));
            }
        }
        modules.tick(mc);
    }

    public void moduleKey(Minecraft mc, InputConstants.Key key) {
        if (mc.player == null || mc.level == null || mc.gui.screen() != null
                || guiKey.matches(key) || terminalKey.matches(key)) return;
        boolean changed = false;
        for (var module : modules.all()) {
            var bind = Keys.resolve(module.bind.get());
            if (!bind.equals(InputConstants.UNKNOWN) && bind.equals(key)) {
                modules.toggle(module, mc);
                changed = true;
            }
        }
        if (changed) save();
    }

    public boolean friend(Entity entity) {
        return entity instanceof Player target && config.friends.contains(target.getGameProfile().name());
    }
}




