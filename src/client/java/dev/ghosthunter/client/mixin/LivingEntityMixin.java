package dev.ghosthunter.client.mixin;

import dev.ghosthunter.client.GhostHunterClientClient;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.SwingAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Limits movement and animation hooks to the local client player. */
@SuppressWarnings({"UnusedMethod", "UnusedVariable"}) // Runtime Mixin callbacks use target signatures.
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Shadow private int noJumpDelay;

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void ghosthunter$repeatJump(CallbackInfo ci) {
        var gh = GhostHunterClientClient.instance();
        if ((Object) this instanceof LocalPlayer && gh != null && gh.modules.active("NoJumpDelay")) noJumpDelay = 0;
    }

    @Inject(method = "swing", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$swing(InteractionHand hand, SwingAnimation animation, boolean send,
            CallbackInfoReturnable<Boolean> cir) {
        var gh = GhostHunterClientClient.instance();
        if ((Object) this instanceof LocalPlayer && gh != null && gh.modules.active("NoSwing")) cir.setReturnValue(false);
    }

    @Inject(method = "maxUpStep", at = @At("RETURN"), cancellable = true)
    private void ghosthunter$step(CallbackInfoReturnable<Float> cir) {
        var gh = GhostHunterClientClient.instance();
        if ((Object) this instanceof LocalPlayer && gh != null && gh.modules.active("Step")) {
            cir.setReturnValue(Math.max(cir.getReturnValueF(), gh.movement.stepHeight.get().floatValue()));
        }
    }
}


