package dev.ghosthunter.client.mixin;

import dev.ghosthunter.client.GhostHunterClientClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies lighting adjustments to the extracted frame state. */
@SuppressWarnings({"UnusedMethod", "UnusedVariable"}) // Runtime Mixin callbacks use target signatures.
@Mixin(LightmapRenderStateExtractor.class)
abstract class LightmapMixin {
    @Inject(method = "extract", at = @At("RETURN"))
    private void ghosthunter$light(LightmapRenderState state, float partial, CallbackInfo ci) {
        var gh = GhostHunterClientClient.instance();
        var mc = Minecraft.getInstance();
        if (gh == null || mc.player == null) return;
        gh.modules.run("NoBadEffects", mc, () -> state.darknessEffectScale = 0);
        gh.modules.run("Brightness", mc, () -> {
            state.brightness = 1;
            state.nightVisionEffectIntensity = 1;
        });
    }
}

