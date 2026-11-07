package dev.ghosthunter.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ghosthunter.client.GhostHunterClientClient;
import dev.ghosthunter.client.util.GameActions;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Adjusts local consequences of incoming packets after vanilla's thread handoff. */
@SuppressWarnings("UnusedMethod")
@Mixin(ClientPacketListener.class)
abstract class ClientPacketMixin {
    @Redirect(method = "handleSetEntityMotion", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;lerpMotion(Lnet/minecraft/world/phys/Vec3;)V"))
    private void ghosthunter$knockback(Entity entity, Vec3 velocity) {
        var mc = Minecraft.getInstance();
        var gh = GhostHunterClientClient.instance();
        Vec3 motion = GameActions.sameEntity(entity, mc.player) && gh != null
                ? gh.modules.call("Velocity", mc, () -> gh.combat.scaleVelocity(velocity), velocity) : velocity;
        entity.lerpMotion(motion);
    }

    @Redirect(method = "handleSetHeldSlot", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Inventory;setSelectedSlot(I)V"))
    private void ghosthunter$keepHotbar(Inventory inventory, int slot) {
        var gh = GhostHunterClientClient.instance();
        if (gh == null || !gh.modules.active("NoChangeHotbar")) inventory.setSelectedSlot(slot);
    }

    @WrapOperation(method = "handleMovePlayer", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/multiplayer/ClientPacketListener;setValuesFromPositionPacket(Lnet/minecraft/world/entity/PositionMoveRotation;Ljava/util/Set;Lnet/minecraft/world/entity/Entity;Z)Z"))
    private boolean ghosthunter$keepView(PositionMoveRotation change, Set<Relative> relatives,
            Entity entity, boolean lerp, Operation<Boolean> original) {
        var gh = GhostHunterClientClient.instance();
        if (gh == null || !gh.modules.active("NoRotate")) return original.call(change, relatives, entity, lerp);
        float yaw = entity.getYRot();
        float pitch = entity.getXRot();
        float oldYaw = entity.yRotO;
        float oldPitch = entity.xRotO;
        boolean result = original.call(change, relatives, entity, lerp);
        entity.setYRot(yaw);
        entity.setXRot(pitch);
        entity.yRotO = oldYaw;
        entity.xRotO = oldPitch;
        return result;
    }
}
