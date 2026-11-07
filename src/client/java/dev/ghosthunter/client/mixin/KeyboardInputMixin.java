package dev.ghosthunter.client.mixin;

import dev.ghosthunter.client.GhostHunterClientClient;
import dev.ghosthunter.client.modules.MovementModules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Alters the assembled movement input while preserving vanilla key mappings. */
@SuppressWarnings({"UnusedMethod", "UnusedVariable"}) // Runtime Mixin callbacks use target signatures.
@Mixin(KeyboardInput.class)
abstract class KeyboardInputMixin extends ClientInput {
    @Inject(method = "tick", at = @At("RETURN"))
    private void ghosthunter$movement(CallbackInfo ci) {
        var mc = Minecraft.getInstance();
        var gh = GhostHunterClientClient.instance();
        if (gh == null || mc.player == null || !java.util.Objects.equals(mc.player.input, this)) return;
        Input input = gh.modules.call("InventoryMove", mc, () -> gh.movement.inventoryInput(mc, keyPresses), keyPresses);
        if (gh.modules.active("Freecam") && !dev.ghosthunter.client.util.GameActions.sameEntity(mc.getCameraEntity(), mc.player)) input = Input.EMPTY;
        if (gh.modules.active("Sneak") && mc.gui.screen() == null && dev.ghosthunter.client.util.GameActions.sameEntity(mc.getCameraEntity(), mc.player)) {
            input = new Input(input.forward(), input.backward(), input.left(), input.right(), input.jump(), true, false);
        }
        if (!input.equals(keyPresses)) {
            keyPresses = input;
            moveVector = MovementModules.vector(input);
        }
    }
}



