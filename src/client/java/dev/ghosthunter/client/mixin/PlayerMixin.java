package dev.ghosthunter.client.mixin;

import dev.ghosthunter.client.GhostHunterClientClient;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Reuses vanilla's edge and fluid movement decisions for SafeWalk and NoPush. */
@SuppressWarnings({"UnusedMethod", "UnusedVariable"}) // Runtime Mixin callbacks use target signatures.
@Mixin(Player.class)
abstract class PlayerMixin {
    @Inject(method = "isStayingOnGroundSurface", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$safeWalk(CallbackInfoReturnable<Boolean> cir) {
        var gh = GhostHunterClientClient.instance();
        if ((Object) this instanceof LocalPlayer && gh != null && gh.modules.active("SafeWalk")) cir.setReturnValue(true);
    }

    @Inject(method = "isPushedByFluid", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$waterPush(CallbackInfoReturnable<Boolean> cir) {
        var gh = GhostHunterClientClient.instance();
        if ((Object) this instanceof LocalPlayer && gh != null && gh.modules.active("NoPush")) cir.setReturnValue(false);
    }
}

