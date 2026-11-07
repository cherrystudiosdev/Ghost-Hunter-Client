package dev.ghosthunter.client.mixin;

import dev.ghosthunter.client.GhostHunterClientClient;
import net.minecraft.client.renderer.fog.environment.MobEffectFogEnvironment;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Skips blindness and darkness fog without editing synchronized potion effects. */
@SuppressWarnings({"UnusedMethod", "UnusedVariable"}) // Runtime Mixin callbacks use target signatures.
@Mixin(MobEffectFogEnvironment.class)
abstract class EffectFogMixin {
    @Inject(method = "isApplicable", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$effectFog(FogType fog, Entity entity, CallbackInfoReturnable<Boolean> cir) {
        var gh = GhostHunterClientClient.instance();
        if (gh != null && gh.modules.active("NoBadEffects")) cir.setReturnValue(false);
    }
}

