package dev.ghosthunter.client.mixin;

import dev.ghosthunter.client.GhostHunterClientClient;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Suppresses damage-camera roll without changing player damage or animation state. */
@SuppressWarnings({"UnusedMethod", "UnusedVariable"}) // Runtime Mixin callbacks use target signatures.
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$hurtTilt(CallbackInfo ci) {
        var gh = GhostHunterClientClient.instance();
        if (gh != null && gh.modules.active("NoHurtCam")) ci.cancel();
    }
}

