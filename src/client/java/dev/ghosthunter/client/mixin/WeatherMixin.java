package dev.ghosthunter.client.mixin;

import dev.ghosthunter.client.GhostHunterClientClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Overrides the displayed client weather while preserving incoming weather state. */
@SuppressWarnings({"UnusedMethod", "UnusedVariable"}) // Runtime Mixin callbacks use target signatures.
@Mixin(Level.class)
abstract class WeatherMixin {
    @Inject(method = "getRainLevel", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$rain(float partial, CallbackInfoReturnable<Float> cir) {
        var gh = GhostHunterClientClient.instance();
        if ((Object) this instanceof ClientLevel && gh != null) gh.modules.run("Weather", Minecraft.getInstance(),
                () -> cir.setReturnValue(gh.world.weather.get().equals("Clear") ? 0f : 1f));
    }

    @Inject(method = "getThunderLevel", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$thunder(float partial, CallbackInfoReturnable<Float> cir) {
        var gh = GhostHunterClientClient.instance();
        if ((Object) this instanceof ClientLevel && gh != null) gh.modules.run("Weather", Minecraft.getInstance(),
                () -> cir.setReturnValue(gh.world.weather.get().equals("Thunder") ? 1f : 0f));
    }
}

