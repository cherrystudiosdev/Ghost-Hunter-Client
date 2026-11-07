package dev.ghosthunter.client.mixin;

import dev.ghosthunter.client.GhostHunterClientClient;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Uses vanilla's deferred queue for latency and caps the optional movement queue. */
@SuppressWarnings({"UnusedMethod", "UnusedVariable"}) // Runtime Mixin callbacks use target signatures.
@Mixin(ClientCommonPacketListenerImpl.class)
abstract class CommonPacketMixin {
    @ModifyArg(method = "handleKeepAlive", index = 1, at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/multiplayer/ClientCommonPacketListenerImpl;sendWhen(Lnet/minecraft/network/protocol/Packet;Ljava/util/function/BooleanSupplier;Ljava/time/Duration;)V"))
    private BooleanSupplier ghosthunter$delayKeepAlive(BooleanSupplier ready) {
        var gh = GhostHunterClientClient.instance();
        int millis = gh == null || !((Object) this instanceof ClientPacketListener) ? 0 : gh.misc.pingDelayMillis();
        if (millis == 0) return ready;
        long start = System.nanoTime();
        return () -> (gh.misc.pingDelayMillis() == 0 || System.nanoTime() - start >= millis * 1_000_000L)
                && ready.getAsBoolean();
    }

    @Inject(method = "send", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$buffer(Packet<?> packet, CallbackInfo ci) {
        if (!((Object) this instanceof ClientPacketListener listener)) return;
        var mc = Minecraft.getInstance();
        var gh = GhostHunterClientClient.instance();
        if (mc == null || !mc.isSameThread() || mc.player == null || gh == null) return;
        if ((gh.modules.active("Blink") || gh.player.hasPendingBlinkRelease())
                && gh.modules.callDeferred("Blink", mc, () -> gh.player.buffer(mc, listener, packet), false)) {
            ci.cancel();
        }
    }
}


