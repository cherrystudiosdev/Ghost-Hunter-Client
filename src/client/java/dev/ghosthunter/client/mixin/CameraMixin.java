package dev.ghosthunter.client.mixin;

import dev.ghosthunter.client.GhostHunterClientClient;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives StaticFOV the base FOV before sprint, death, and fluid adjustments. */
@SuppressWarnings({"UnusedMethod", "UnusedVariable"}) // Runtime Mixin callbacks use target signatures.
@Mixin(Camera.class)
abstract class CameraMixin {
    @Inject(method = "calculateFov", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$staticFov(float delta, CallbackInfoReturnable<Float> cir) {
        var mc = Minecraft.getInstance();
        var gh = GhostHunterClientClient.instance();
        if (gh != null && mc.level != null) gh.modules.run("StaticFOV", mc,
                () -> cir.setReturnValue(mc.options.fov().get().floatValue()));
    }
}

