package dev.ghosthunter.client.mixin;

import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads the synced bite state for AutoFish. */
@Mixin(FishingHook.class)
public interface FishingHookAccess {
    @Accessor("biting") boolean ghosthunter$isBiting();
}
