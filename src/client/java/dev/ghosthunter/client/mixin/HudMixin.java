package dev.ghosthunter.client.mixin;

import dev.ghosthunter.client.GhostHunterClientClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces the vanilla crosshair only while LegitCrosshair is enabled. */
@SuppressWarnings({"UnusedMethod", "UnusedVariable"}) // Runtime Mixin callbacks use target signatures.
@Mixin(Hud.class)
abstract class HudMixin {
    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$crosshair(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        var mc = Minecraft.getInstance();
        var gh = GhostHunterClientClient.instance();
        if (gh == null || mc.player == null || mc.player.isSpectator() || mc.gui.screen() != null
                || !mc.options.getCameraType().isFirstPerson()) return;
        gh.modules.run("LegitCrosshair", mc, () -> {
            int x = g.guiWidth() / 2;
            int y = g.guiHeight() / 2;
            int color = mc.hitResult instanceof EntityHitResult ? gh.misc.crosshairColor.get() : 0xffffffff;
            g.fill(x - 3, y - 1, x + 4, y + 2, 0xff161616);
            g.fill(x - 1, y - 3, x + 2, y + 4, 0xff161616);
            g.fill(x - 2, y, x + 3, y + 1, color);
            g.fill(x, y - 2, x + 1, y + 3, color);
            ci.cancel();
        });
    }
}

