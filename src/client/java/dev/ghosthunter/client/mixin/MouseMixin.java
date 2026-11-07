package dev.ghosthunter.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ghosthunter.client.GhostHunterClientClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets modules consume a world mouse click and routes mouse look to Freecam. */
@SuppressWarnings({"UnusedMethod", "UnusedVariable"}) // Runtime Mixin callbacks use target signatures.
@Mixin(MouseHandler.class)
abstract class MouseMixin {
    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$mouse(long handle, MouseButtonInfo info, int action, CallbackInfo ci) {
        var mc = Minecraft.getInstance();
        var gh = GhostHunterClientClient.instance();
        if (gh == null || mc.player == null || mc.gui.screen() != null || handle != mc.getWindow().handle()
                || action != InputConstants.PRESS) return;
        if (info.button() == InputConstants.MOUSE_BUTTON_MIDDLE
                && gh.modules.call("MiddleClickFriend", mc, () -> gh.misc.toggleFriend(mc), false)) {
            ci.cancel();
            return;
        }
        gh.moduleKey(mc, InputConstants.Type.MOUSE.getOrCreate(info.button()));
    }

    @Redirect(method = "turnPlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void ghosthunter$look(LocalPlayer player, double x, double y) {
        var mc = Minecraft.getInstance();
        var gh = GhostHunterClientClient.instance();
        if (gh == null || !gh.modules.call("Freecam", mc, () -> gh.player.turnCamera(x, y), false)) {
            player.turn(x, y);
        }
    }
}

