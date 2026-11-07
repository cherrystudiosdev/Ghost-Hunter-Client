package dev.ghosthunter.client.gametest;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Supplies a valid 26.3 anisotropy default in Fabric's disposable test fixture. */
@SuppressWarnings({"UnusedMethod", "UnusedVariable"})
@Mixin(targets = "net.fabricmc.fabric.impl.client.gametest.context.ClientGameTestContextImpl", remap = false)
abstract class OptionsFixtureMixin {
    @ModifyArg(method = "initGameOptions", index = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/OptionInstance;set(Ljava/lang/Object;)V", ordinal = 1))
    private static Object ghosthunter$validAnisotropy(Object ignored) {
        return 1;
    }
}
