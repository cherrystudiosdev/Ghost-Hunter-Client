package dev.ghosthunter.client.mixin;

import dev.ghosthunter.client.GhostHunterClientClient;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Filters incoming collision impulses, regardless of which entity initiated the collision. */
@SuppressWarnings("UnusedMethod")
@Mixin(Entity.class)
abstract class EntityPushMixin {
    @Redirect(method = "push(Lnet/minecraft/world/entity/Entity;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;push(DDD)V"))
    private void ghosthunter$collisionPush(Entity recipient, double x, double y, double z) {
        var gh = GhostHunterClientClient.instance();
        if (!(recipient instanceof LocalPlayer) || gh == null || !gh.modules.active("NoPush")) {
            recipient.push(x, y, z);
        }
    }
}
