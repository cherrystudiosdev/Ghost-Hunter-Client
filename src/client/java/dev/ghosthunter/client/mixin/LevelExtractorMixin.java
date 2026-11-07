package dev.ghosthunter.client.mixin;

import dev.ghosthunter.client.GhostHunterClientClient;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Clears extracted camera overlays before they reach the renderer. */
@SuppressWarnings({"UnusedMethod", "UnusedVariable"}) // Runtime Mixin callbacks use target signatures.
@Mixin(LevelExtractor.class)
abstract class LevelExtractorMixin {
    @Inject(method = "extractPlayerState", at = @At("RETURN"))
    private void ghosthunter$overlays(Camera camera, DeltaTracker tracker, float partial,
            PlayerRenderState state, CallbackInfo ci) {
        var gh = GhostHunterClientClient.instance();
        var mc = Minecraft.getInstance();
        if (gh == null) return;
        gh.modules.run("NoOverlay", mc, () -> {
            state.blockOverlay = null;
            state.waterOverlay = null;
            state.isOnFire = false;
        });
        gh.modules.run("NoBadEffects", mc, () -> {
            state.nauseaEffectIntensity = 0;
            state.portalEffectIntensity = 0;
            state.spinningEffectAngle = 0;
        });
    }
}

