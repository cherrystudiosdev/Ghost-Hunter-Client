package dev.ghosthunter.client.mixin;

import dev.ghosthunter.client.GhostHunterClientClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Extends client-only targeting, inventory closing, and item-use movement. */
@SuppressWarnings({"UnusedMethod", "UnusedVariable"}) // Runtime Mixin callbacks use target signatures.
@Mixin(LocalPlayer.class)
abstract class LocalPlayerMixin {
    @Inject(method = "raycastHitResult", at = @At("RETURN"), cancellable = true)
    private void ghosthunter$target(float partial, Entity camera, CallbackInfoReturnable<HitResult> cir) {
        Minecraft mc = Minecraft.getInstance();
        var gh = GhostHunterClientClient.instance();
        if (gh == null || mc.level == null || mc.player == null) return;
        HitResult hit = cir.getReturnValue();
        if (mc.options.keyAttack.isDown()) {
            var block = gh.modules.call("NoMiningTrace", mc,
                    () -> camera.pick(mc.player.blockInteractionRange(), partial, false), hit);
            if (block.getType() == HitResult.Type.BLOCK) {
                if (!block.equals(hit)) cir.setReturnValue(block);
                if (gh.modules.active("NoMiningTrace")) return;
            }
        }
        String module = gh.modules.active("Reach") ? "Reach"
                : gh.modules.active("Hitboxes") ? "Hitboxes" : "Misplace";
        HitResult adjusted = gh.modules.call(module, mc, () -> gh.combat.raycast(mc, camera, partial, hit), hit);
        if (!java.util.Objects.equals(adjusted, hit)) cir.setReturnValue(adjusted);
    }

    @Inject(method = "itemUseSpeedMultiplier", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$useSpeed(CallbackInfoReturnable<Float> cir) {
        var gh = GhostHunterClientClient.instance();
        if (gh != null && gh.modules.active("NoSlowDown")) cir.setReturnValue(1f);
    }

    @Inject(method = "closeContainer", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$keepCrafting(CallbackInfo ci) {
        var mc = Minecraft.getInstance();
        var gh = GhostHunterClientClient.instance();
        var player = (LocalPlayer) (Object) this;
        if (gh != null && gh.modules.active("XCarry") && mc.gui.screen() instanceof InventoryScreen
                && player.inventoryMenu.equals(player.containerMenu) && player.inventoryMenu.getCarried().isEmpty()) {
            gh.player.keepCrafting(player);
            ci.cancel();
        }
    }

    @Redirect(method = "handlePortalTransitionEffect", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;isAllowedInPortal()Z"))
    private boolean ghosthunter$keepScreen(Screen screen) {
        var gh = GhostHunterClientClient.instance();
        return (gh != null && gh.modules.active("PortalFix")) || screen.isAllowedInPortal();
    }
}



