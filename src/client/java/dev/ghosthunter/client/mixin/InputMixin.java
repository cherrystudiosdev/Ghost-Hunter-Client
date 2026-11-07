package dev.ghosthunter.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ghosthunter.client.GhostHunterClientClient;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Observes physical key presses for per-module binds. */
@SuppressWarnings({"UnusedMethod", "UnusedVariable"}) // Runtime Mixin callbacks use target signatures.
@Mixin(KeyboardHandler.class)
abstract class InputMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$keys(long handle, int action, KeyEvent event, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        var gh = GhostHunterClientClient.instance();
        if (gh == null || handle != mc.getWindow().handle()) return;
        if (action == InputConstants.REPEAT && mc.gui.screen() instanceof dev.ghosthunter.client.gui.ClickGui
                && gh.matchesGuiKey(event)) {
            ci.cancel();
        } else if (action == InputConstants.PRESS) {
            gh.moduleKey(mc, InputConstants.getKey(event));
        }
    }
}



