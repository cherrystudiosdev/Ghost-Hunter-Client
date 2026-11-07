package dev.ghosthunter.client.mixin;

import dev.ghosthunter.client.GhostHunterClientClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Coordinates modules that intercept vanilla block, entity and slot actions. */
@SuppressWarnings({"UnusedMethod", "UnusedVariable"}) // Runtime Mixin callbacks use target signatures.
@Mixin(MultiPlayerGameMode.class)
abstract class GameModeMixin {
    @Inject(method = "startDestroyBlock", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$start(BlockPos pos, Direction face, CallbackInfoReturnable<Boolean> cir) {
        ghosthunter$mine(pos, face, false, cir);
    }

    @Inject(method = "continueDestroyBlock", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$continue(BlockPos pos, Direction face, CallbackInfoReturnable<Boolean> cir) {
        ghosthunter$mine(pos, face, true, cir);
    }

    private void ghosthunter$mine(BlockPos pos, Direction face, boolean advance, CallbackInfoReturnable<Boolean> cir) {
        var mc = Minecraft.getInstance();
        var gh = GhostHunterClientClient.instance();
        if (gh == null || mc.player == null || mc.level == null) return;
        gh.modules.run("AutoTool", mc, () -> gh.player.selectTool(mc, pos));
        if (gh.modules.call("SaverBreakBlock", mc, () -> gh.world.protectTool(mc), false)) {
            mc.gameMode.stopDestroyBlock();
            cir.setReturnValue(false);
        } else if (gh.modules.call("PacketBreak", mc, () -> gh.world.packetBreak(mc, pos, face, advance), false)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "stopDestroyBlock", at = @At("HEAD"))
    private void ghosthunter$stop(CallbackInfo ci) {
        var mc = Minecraft.getInstance();
        var gh = GhostHunterClientClient.instance();
        if (gh != null) gh.modules.run("PacketBreak", mc, () -> gh.world.stopPacketBreak(mc));
    }

    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$deferPrediction(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        var gh = GhostHunterClientClient.instance();
        if (gh != null && gh.modules.active("NoGlitchBlock")) cir.setReturnValue(true);
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void ghosthunter$beforeAttack(Player player, Entity entity, CallbackInfo ci) {
        var gh = GhostHunterClientClient.instance();
        var mc = Minecraft.getInstance();
        if (gh == null || !dev.ghosthunter.client.util.GameActions.sameEntity(player, mc.player)) return;
        if (gh.modules.call("NoFriendDamage", mc, () -> gh.friend(entity), false)) ci.cancel();
        else gh.combat.beforeAttack(mc, entity);
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void ghosthunter$afterAttack(Player player, Entity entity, CallbackInfo ci) {
        var gh = GhostHunterClientClient.instance();
        var mc = Minecraft.getInstance();
        if (gh != null && dev.ghosthunter.client.util.GameActions.sameEntity(player, mc.player)) gh.combat.afterAttack(mc, entity);
    }

    @Inject(method = "handleContainerInput", at = @At("HEAD"))
    private void ghosthunter$pauseMovement(int menu, int slot, int button, ContainerInput action, Player player,
            CallbackInfo ci) {
        var mc = Minecraft.getInstance();
        var gh = GhostHunterClientClient.instance();
        var connection = mc.getConnection();
        if (gh == null || !dev.ghosthunter.client.util.GameActions.sameEntity(player, mc.player) || connection == null) return;
        gh.modules.run("MoveClickBypass", mc, () -> {
            var input = mc.player.input.keyPresses;
            if (!input.equals(Input.EMPTY)) {
                connection.send(new ServerboundPlayerInputPacket(Input.EMPTY));
            }
        });
    }

    @Inject(method = "handleContainerInput", at = @At("RETURN"))
    private void ghosthunter$resumeMovement(int menu, int slot, int button, ContainerInput action, Player player,
            CallbackInfo ci) {
        var mc = Minecraft.getInstance();
        var gh = GhostHunterClientClient.instance();
        var connection = mc.getConnection();
        if (gh == null || !dev.ghosthunter.client.util.GameActions.sameEntity(player, mc.player) || connection == null) return;
        gh.modules.run("MoveClickBypass", mc, () -> {
            var input = mc.player.input.keyPresses;
            if (!input.equals(Input.EMPTY)) connection.send(new ServerboundPlayerInputPacket(input));
        });
    }
}




