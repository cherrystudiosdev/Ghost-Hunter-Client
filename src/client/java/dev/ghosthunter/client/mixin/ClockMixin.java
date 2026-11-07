package dev.ghosthunter.client.mixin;

import dev.ghosthunter.client.GhostHunterClientClient;
import net.minecraft.client.ClientClockManager;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Overrides the client clock readout without writing synchronized clock state. */
@SuppressWarnings({"UnusedMethod", "UnusedVariable"}) // Runtime Mixin callbacks use target signatures.
@Mixin(ClientClockManager.ClientClockInstance.class)
abstract class ClockMixin {
    @Inject(method = "totalTicks", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$time(CallbackInfoReturnable<Long> cir) {
        var gh = GhostHunterClientClient.instance();
        var mc = Minecraft.getInstance();
        if (gh != null && mc.level != null) gh.modules.run("WorldTime", mc,
                () -> cir.setReturnValue(gh.world.time.get().longValue()));
    }

    @Inject(method = "partialTick", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$partial(CallbackInfoReturnable<Float> cir) {
        var gh = GhostHunterClientClient.instance();
        if (gh != null && gh.modules.active("WorldTime")) cir.setReturnValue(0f);
    }
}

