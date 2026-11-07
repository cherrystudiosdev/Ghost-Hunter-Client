package dev.ghosthunter.client.mixin;

import dev.ghosthunter.client.GhostHunterClientClient;
import dev.ghosthunter.client.util.GameActions;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Bridges vanilla attack, use, picking and simulation-rate paths. */
@SuppressWarnings({"UnusedMethod", "UnusedVariable"}) // Runtime Mixin callbacks use target signatures.
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Shadow private int rightClickDelay;
    @Shadow private void pick(float partialTick) { throw new AssertionError(); }

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$attack(CallbackInfoReturnable<Boolean> cir) {
        Minecraft mc = (Minecraft) (Object) this;
        var gh = GhostHunterClientClient.instance();
        if (gh == null || mc.player == null || mc.level == null) return;
        if (gh.modules.active("Freecam") && !GameActions.sameEntity(mc.getCameraEntity(), mc.player)) {
            cir.setReturnValue(false);
            return;
        }
        gh.modules.run("ClickAimAssist", mc, () -> {
            gh.combat.clickAim(mc);
            pick(1);
        });
        if (gh.modules.call("AntiMisclick", mc, () -> gh.combat.shouldCancelAttack(mc), false)
                || gh.modules.call("NoFriendDamage", mc,
                        () -> mc.hitResult instanceof EntityHitResult hit && gh.friend(hit.getEntity()), false)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$holdAttack(boolean held, CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        var gh = GhostHunterClientClient.instance();
        if (gh != null && held && (gh.modules.active("Nuker")
                || (gh.modules.active("Freecam") && !GameActions.sameEntity(mc.getCameraEntity(), mc.player)))) ci.cancel();
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$use(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        var gh = GhostHunterClientClient.instance();
        if (gh == null || mc.player == null || mc.level == null) return;
        if (gh.modules.active("Freecam") && !GameActions.sameEntity(mc.getCameraEntity(), mc.player)) {
            ci.cancel();
            return;
        }
        gh.modules.run("GhostHand", mc, () -> {
            if (!(mc.hitResult instanceof EntityHitResult hit)
                    || hit.getEntity() instanceof net.minecraft.world.entity.vehicle.VehicleEntity
                    || hit.getEntity() instanceof net.minecraft.world.entity.npc.villager.AbstractVillager) return;
            HitResult block = mc.player.pick(mc.player.blockInteractionRange(), 1, false);
            if (block.getType() == HitResult.Type.BLOCK) mc.hitResult = block;
        });
    }

    @Inject(method = "startUseItem", at = @At("RETURN"))
    private void ghosthunter$placementDelay(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        var gh = GhostHunterClientClient.instance();
        if (gh != null) gh.modules.run("FastPlace", mc, () -> {
            if (gh.world.fastPlace(mc)) rightClickDelay = Math.min(rightClickDelay, gh.world.placementDelay.get().intValue());
        });
    }

    @Inject(method = "getTickTargetMillis", at = @At("RETURN"), cancellable = true)
    private void ghosthunter$timer(float defaultMillis, CallbackInfoReturnable<Float> cir) {
        Minecraft mc = (Minecraft) (Object) this;
        var gh = GhostHunterClientClient.instance();
        if (gh != null && mc.level != null && mc.player != null) gh.modules.run("Timer", mc, () -> {
            double multiplier = GameActions.finite(gh.player.timerSpeed.get(), 1, 0.5, 1.5);
            cir.setReturnValue((float) (cir.getReturnValueF() / multiplier));
        });
    }
}





