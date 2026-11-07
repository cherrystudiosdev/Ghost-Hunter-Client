package dev.ghosthunter.client.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Reuses vanilla's sequence allocation for mining packets. */
@Mixin(MultiPlayerGameMode.class)
public interface GameModeAccess {
    @Invoker("startPrediction")
    void ghosthunter$sendPrediction(ClientLevel level, PredictiveAction action);
}
