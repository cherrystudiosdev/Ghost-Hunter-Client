package dev.ghosthunter.client.modules;

import static dev.ghosthunter.client.core.Category.MISC;
import static dev.ghosthunter.client.util.GameActions.*;

import dev.ghosthunter.client.GhostHunterClientClient;
import dev.ghosthunter.client.core.Setting.ColorSetting;
import dev.ghosthunter.client.core.Setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

public final class MiscModules {
    private final GhostHunterClientClient gh;
    public final ColorSetting crosshairColor;
    private final NumberSetting latency;
    private volatile int pingDelayMillis;

    public MiscModules(GhostHunterClientClient gh) {
        this.gh = gh;
        var modules = gh.modules;
        modules.add(MISC, "MiddleClickFriend", "Middle-click a player to add or remove them as a friend.");
        modules.add(MISC, "NoFriendDamage", "Blocks direct attacks on players in your friend list.");
        modules.add(MISC, "NoChangeHotbar", "Prevents server-forced hotbar selection changes.");
        crosshairColor = modules.add(MISC, "LegitCrosshair", "Uses a small static crosshair with an optional target color.")
                .setting(new ColorSetting("Target color", 0x62ec8f));
        modules.add(MISC, "KeybindPearl", "Throws one ender pearl when enabled, then switches itself off.")
                .tick(this::pearl);
        modules.add(MISC, "StaticFOV", "Keeps camera FOV at the configured vanilla value.");
        var ping = modules.add(MISC, "PingSpoof", "Adds a bounded delay to vanilla keep-alive replies.");
        latency = ping.setting(new NumberSetting("Delay ms", 150, 0, 750, 25));
        ping.tick(mc -> pingDelayMillis = latency.get().intValue()).cleanup(mc -> pingDelayMillis = 0);
        modules.add(MISC, "PortalFix", "Keeps inventory and other screens open inside portals.");
    }

    public int pingDelayMillis() { return pingDelayMillis; }

    public boolean toggleFriend(Minecraft mc) {
        if (!(mc.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof Player target)) return false;
        String name = target.getGameProfile().name();
        boolean removed = gh.config.friends.remove(name);
        if (!removed && !gh.config.friends.add(name)) return false;
        mc.player.sendOverlayMessage(Component.literal((removed ? "Removed friend " : "Added friend ") + name));
        gh.save();
        return true;
    }

    private void pearl(Minecraft mc) {
        if (!playing(mc)) return;
        gh.modules.set(gh.modules.find("KeybindPearl"), false, mc);
        var player = mc.player;
        if (player.getOffhandItem().is(Items.ENDER_PEARL)) {
            mc.gameMode.useItem(player, InteractionHand.OFF_HAND);
            return;
        }
        int old = player.getInventory().getSelectedSlot();
        int slot = find(player, Items.ENDER_PEARL, 9);
        if (slot < 0) {
            player.sendOverlayMessage(Component.literal("Place an ender pearl in your hotbar or offhand"));
            return;
        }
        player.getInventory().setSelectedSlot(slot);
        try {
            mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
        } finally {
            player.getInventory().setSelectedSlot(old);
        }
    }
}
