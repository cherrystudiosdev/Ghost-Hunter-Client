package dev.ghosthunter.client.modules;

import static dev.ghosthunter.client.core.Category.WORLD;
import static dev.ghosthunter.client.util.GameActions.*;

import dev.ghosthunter.client.GhostHunterClientClient;
import dev.ghosthunter.client.core.Setting.EnumSetting;
import dev.ghosthunter.client.core.Setting.NumberSetting;
import dev.ghosthunter.client.mixin.GameModeAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class WorldModules {
    private final GhostHunterClientClient gh;
    public final NumberSetting time;
    public final EnumSetting weather;
    public final NumberSetting placementDelay;
    private final NumberSetting minimumDurability;
    private BlockPos packetTarget;
    private Direction packetFace;
    private float packetProgress;
    private BlockPos nukerTarget;
    private int breakDelay;

    public WorldModules(GhostHunterClientClient gh) {
        this.gh = gh;
        var modules = gh.modules;
        minimumDurability = modules.add(WORLD, "SaverBreakBlock", "Stops mining before a damageable tool breaks.")
                .setting(new NumberSetting("Durability left", 3, 1, 32, 1));
        modules.add(WORLD, "NoGlitchBlock", "Waits for server confirmation before removing mined blocks.");
        modules.add(WORLD, "PacketBreak", "Uses a sequenced start and stop mining action with measured break progress.")
                .cleanup(this::stopPacketBreak);
        time = modules.add(WORLD, "WorldTime", "Overrides the displayed dimension clock locally.")
                .setting(new NumberSetting("Time of day", 6000, 0, 23999, 100));
        modules.add(WORLD, "BlockFixer", "Requests a mining abort and refreshes the aimed block when enabled.")
                .tick(this::fix);
        placementDelay = modules.add(WORLD, "FastPlace", "Reduces repeat delay for held block items.")
                .setting(new NumberSetting("Delay ticks", 1, 0, 4, 1));
        weather = modules.add(WORLD, "Weather", "Overrides displayed rain and thunder locally.")
                .setting(new EnumSetting("Sky", "Clear", "Clear", "Rain", "Thunder"));
        var nuker = modules.add(WORLD, "Nuker", "Mines nearby exposed blocks while attack is held.");
        var radius = nuker.setting(new NumberSetting("Radius", 3, 1, 4, 1));
        nuker.tick(mc -> nuke(mc, radius.get().intValue())).cleanup(mc -> {
            if (nukerTarget != null && mc != null && mc.gameMode != null) mc.gameMode.stopDestroyBlock();
            nukerTarget = null;
            breakDelay = 0;
        });
    }

    public boolean protectTool(Minecraft mc) {
        var item = mc.player.getMainHandItem();
        return item.isDamageableItem() && item.getMaxDamage() - item.getDamageValue() <= minimumDurability.get();
    }

    public boolean fastPlace(Minecraft mc) {
        return mc.player != null && (mc.player.getMainHandItem().getItem() instanceof BlockItem
                || mc.player.getOffhandItem().getItem() instanceof BlockItem);
    }

    public boolean packetBreak(Minecraft mc, BlockPos pos, Direction face, boolean advance) {
        if (!playing(mc) || mc.player.isCreative() || !mc.player.isWithinBlockInteractionRange(pos, 0)) return false;
        var state = mc.level.getBlockState(pos);
        float speed = state.getDestroyProgress(mc.player, mc.level, pos);
        if (state.isAir() || speed <= 0 || speed >= 1 || !Float.isFinite(speed)) return false;
        if (!pos.equals(packetTarget)) {
            stopPacketBreak(mc);
            packetTarget = pos.immutable();
            packetFace = face;
            send(mc, ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, pos, face);
        }
        if (advance && packetProgress >= 0) {
            packetProgress += speed;
            if (packetProgress >= 1) {
                send(mc, ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK, pos, face);
                packetProgress = -1;
            }
        }
        return true;
    }

    public void stopPacketBreak(Minecraft mc) {
        if (packetTarget != null && packetProgress >= 0 && mc != null && mc.level != null && mc.gameMode != null
                && mc.getConnection() != null) {
            send(mc, ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK, packetTarget, packetFace);
        }
        packetTarget = null;
        packetProgress = 0;
    }

    private static void send(Minecraft mc, ServerboundPlayerActionPacket.Action action, BlockPos pos, Direction face) {
        ((GameModeAccess) mc.gameMode).ghosthunter$sendPrediction(mc.level,
                sequence -> new ServerboundPlayerActionPacket(action, pos, face, sequence));
    }

    private void fix(Minecraft mc) {
        if (!playing(mc)) return;
        gh.modules.set(gh.modules.find("BlockFixer"), false, mc);
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            mc.gameMode.stopDestroyBlock();
            send(mc, ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK, hit.getBlockPos(), hit.getDirection());
            mc.level.destroyBlockProgress(mc.player.getId(), hit.getBlockPos(), -1);
        }
    }

    private void nuke(Minecraft mc, int radius) {
        if (!playing(mc) || !mc.options.keyAttack.isDown()) {
            if (nukerTarget != null) mc.gameMode.stopDestroyBlock();
            nukerTarget = null;
            return;
        }
        if (breakDelay > 0) {
            breakDelay--;
            return;
        }
        BlockPos origin = mc.player.blockPosition();
        Vec3 eye = mc.player.getEyePosition();
        BlockHitResult best = null;
        double nearest = Double.POSITIVE_INFINITY;
        if (nukerTarget != null && !mc.level.getBlockState(nukerTarget).isAir()) {
            best = exposed(mc, nukerTarget, eye);
        }
        if (best == null) {
            for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-radius, -radius, -radius),
                    origin.offset(radius, radius, radius))) {
                double distance = eye.distanceToSqr(Vec3.atCenterOf(pos));
                if (distance > radius * radius || distance >= nearest) continue;
                BlockHitResult hit = exposed(mc, pos, eye);
                if (hit != null) {
                    nearest = distance;
                    best = hit;
                }
            }
        }
        if (best == null) return;
        nukerTarget = best.getBlockPos().immutable();
        if (mc.gameMode.continueDestroyBlock(nukerTarget, best.getDirection())) swing(mc.player);
        breakDelay = mc.player.isCreative() ? 2 : 0;
    }

    private static BlockHitResult exposed(Minecraft mc, BlockPos pos, Vec3 eye) {
        if (!loaded(mc, pos) || !mc.player.isWithinBlockInteractionRange(pos, 0)) return null;
        var state = mc.level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(mc.level, pos) < 0) return null;
        var hit = mc.level.clip(new ClipContext(eye, Vec3.atCenterOf(pos),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
        return hit.getType() == HitResult.Type.BLOCK && pos.equals(hit.getBlockPos()) ? hit : null;
    }
}
