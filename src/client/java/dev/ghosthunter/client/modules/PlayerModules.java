package dev.ghosthunter.client.modules;

import static dev.ghosthunter.client.core.Category.PLAYER;
import static dev.ghosthunter.client.util.GameActions.*;

import dev.ghosthunter.client.GhostHunterClientClient;
import dev.ghosthunter.client.core.Setting.NumberSetting;
import dev.ghosthunter.client.mixin.FishingHookAccess;
import dev.ghosthunter.client.util.Keys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class PlayerModules {
    private final GhostHunterClientClient gh;
    private final NumberSetting cameraSpeed;
    public final NumberSetting timerSpeed;
    private ArmorStand camera;
    private ClientPacketListener blinkConnection;
    private ServerboundPlayerInputPacket blinkInput;
    private ServerboundMovePlayerPacket blinkPosition;
    private int blinkCount;
    private boolean blinkRelease;
    private int lootDelay;
    private int castDelay;
    private int placeDelay;
    private int toolSlot = -1;
    private net.minecraft.client.player.LocalPlayer toolOwner;
    private net.minecraft.client.player.LocalPlayer craftingOwner;
    private net.minecraft.client.multiplayer.ClientLevel blinkLevel;

    public PlayerModules(GhostHunterClientClient gh) {
        this.gh = gh;
        var modules = gh.modules;
        modules.add(PLAYER, "NoMiningTrace", "Targets a block through an entity while the attack key is held.");
        modules.add(PLAYER, "AutoRespawn", "Respawns automatically after the death screen appears.")
                .tick(mc -> {
                    if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.DeathScreen) {
                        mc.player.respawn();
                        mc.gui.setScreen(null);
                    }
                });
        var stealer = modules.add(PLAYER, "ChestStealer", "Quick-moves one chest stack at a time.");
        var delay = stealer.setting(new NumberSetting("Delay ticks", 3, 1, 20, 1));
        stealer.tick(mc -> loot(mc, delay.get().intValue())).cleanup(mc -> lootDelay = 0);
        modules.add(PLAYER, "GhostHand", "Uses the block behind a non-interactable entity under the cursor.");
        modules.add(PLAYER, "AntiHunger", "Keeps the local player from sprinting to conserve food.")
                .tick(mc -> {
                    if (mc.player.isSprinting()) mc.player.setSprinting(false);
                });
        modules.add(PLAYER, "NoRotate", "Preserves your view when the server corrects your position.");
        var freecam = modules.add(PLAYER, "Freecam", "Detaches the camera. Use movement, jump, and sneak to fly.");
        cameraSpeed = freecam.setting(new NumberSetting("Speed", 0.45, 0.05, 2, 0.05));
        freecam.tick(this::freecam).cleanup(this::resetCamera);
        modules.add(PLAYER, "NoSwing", "Suppresses local hand-swing animations.");
        modules.add(PLAYER, "AutoTool", "Selects the fastest suitable hotbar tool while mining.")
                .tick(mc -> {
                    if (!playing(mc) || !mc.options.keyAttack.isDown()) restoreTool(mc);
                }).cleanup(this::restoreTool);
        var fish = modules.add(PLAYER, "AutoFish", "Reels in a biting hook and casts again with a held fishing rod.");
        var recast = fish.setting(new NumberSetting("Recast ticks", 8, 3, 40, 1));
        fish.tick(mc -> fish(mc, recast.get().intValue())).cleanup(mc -> castDelay = 0);
        var scaffold = modules.add(PLAYER, "Scaffold", "Places a held block underfoot using a neighboring solid face.");
        var interval = scaffold.setting(new NumberSetting("Delay ticks", 4, 2, 20, 1));
        scaffold.tick(mc -> scaffold(mc, interval.get().intValue())).cleanup(mc -> placeDelay = 0);
        modules.add(PLAYER, "XCarry", "Keeps the 2×2 crafting grid open when closing your inventory.")
                .cleanup(this::closeCrafting);
        modules.add(PLAYER, "Sneak", "Holds sneak while you play.");
        var timer = modules.add(PLAYER, "Timer", "Changes the rate of local client simulation ticks.");
        timerSpeed = timer.setting(new NumberSetting("Multiplier", 1.1, 0.5, 1.5, 0.05));
        modules.add(PLAYER, "Blink", "Holds movement and sends the latest position when released or the buffer limit is reached.")
                .cleanup(this::releaseBlink);
    }

    private void loot(Minecraft mc, int delay) {
        if (!(mc.player.containerMenu instanceof ChestMenu menu)
                || !(mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen)) return;
        if (lootDelay > 0) {
            lootDelay--;
            return;
        }
        for (var slot : menu.slots) {
            if (!slot.container.equals(mc.player.getInventory()) && slot.hasItem() && slot.mayPickup(mc.player)) {
                click(mc, slot.index, ContainerInput.QUICK_MOVE);
                lootDelay = delay;
                return;
            }
        }
    }

    private void freecam(Minecraft mc) {
        if (camera == null) {
            if (!playing(mc)) return;
            Vec3 position = mc.player.getEyePosition();
            camera = new ArmorStand(mc.level, position.x, position.y, position.z);
            camera.setPos(position.subtract(0, camera.getEyeHeight(), 0));
            camera.setYRot(mc.player.getYRot());
            camera.setXRot(mc.player.getXRot());
            camera.setOldPosAndRot();
            mc.setCameraEntity(camera);
        }
        if (mc.gui.screen() != null) return;
        camera.setOldPosAndRot();
        Vec3 forward = camera.getLookAngle();
        Vec3 right = forward.cross(new Vec3(0, 1, 0)).normalize();
        int front = axis(Keys.down(mc.options.keyUp), Keys.down(mc.options.keyDown));
        int side = axis(Keys.down(mc.options.keyRight), Keys.down(mc.options.keyLeft));
        int up = axis(Keys.down(mc.options.keyJump), Keys.down(mc.options.keyShift));
        Vec3 movement = forward.scale(front).add(right.scale(side)).add(0, up, 0);
        if (movement.lengthSqr() > 0) {
            camera.setPos(camera.position().add(movement.normalize().scale(cameraSpeed.get())));
        }
    }

    private static int axis(boolean positive, boolean negative) {
        return (positive ? 1 : 0) - (negative ? 1 : 0);
    }

    public boolean turnCamera(double dx, double dy) {
        if (camera == null) return false;
        camera.turn(dx, dy);
        return true;
    }

    private void resetCamera(Minecraft mc) {
        if (camera != null && mc != null && sameEntity(camera, mc.getCameraEntity())) mc.setCameraEntity(mc.player);
        camera = null;
    }

    public void selectTool(Minecraft mc, BlockPos pos) {
        var player = mc.player;
        var state = mc.level.getBlockState(pos);
        var inv = player.getInventory();
        int current = inv.getSelectedSlot();
        int best = current;
        float score = speed(inv.getItem(current), state);
        for (int slot = 0; slot < 9; slot++) {
            float candidate = speed(inv.getItem(slot), state);
            if (candidate > score) {
                score = candidate;
                best = slot;
            }
        }
        if (best != current) {
            if (toolSlot < 0) {
                toolSlot = current;
                toolOwner = player;
            }
            inv.setSelectedSlot(best);
        }
    }

    private static float speed(net.minecraft.world.item.ItemStack stack,
            net.minecraft.world.level.block.state.BlockState state) {
        return stack.getDestroySpeed(state) + (stack.isCorrectToolForDrops(state) ? 100 : 0);
    }

    private void restoreTool(Minecraft mc) {
        if (toolSlot >= 0 && mc != null && sameEntity(toolOwner, mc.player)) {
            toolOwner.getInventory().setSelectedSlot(toolSlot);
        }
        toolSlot = -1;
        toolOwner = null;
    }

    public void keepCrafting(net.minecraft.client.player.LocalPlayer player) {
        craftingOwner = player;
        player.clientSideCloseContainer();
    }

    private void closeCrafting(Minecraft mc) {
        var player = craftingOwner;
        craftingOwner = null;
        if (player != null && mc != null && sameEntity(player, mc.player)
                && player.inventoryMenu.equals(player.containerMenu)) {
            player.connection.send(new net.minecraft.network.protocol.game.ServerboundContainerClosePacket(
                    player.inventoryMenu.containerId));
        }
    }

    private void fish(Minecraft mc, int delay) {
        if (!playing(mc) || !mc.player.getMainHandItem().is(Items.FISHING_ROD)) return;
        if (castDelay > 0) {
            castDelay--;
            return;
        }
        if (mc.player.fishing == null || ((FishingHookAccess) mc.player.fishing).ghosthunter$isBiting()) {
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            swing(mc.player);
            castDelay = delay;
        }
    }

    private void scaffold(Minecraft mc, int delay) {
        if (!playing(mc) || !(mc.player.getMainHandItem().getItem() instanceof BlockItem)) return;
        if (placeDelay > 0) {
            placeDelay--;
            return;
        }
        BlockPos target = BlockPos.containing(mc.player.getX(), mc.player.getY() - 0.6, mc.player.getZ());
        if (!loaded(mc, target) || !mc.level.getBlockState(target).canBeReplaced()) return;
        for (Direction side : Direction.values()) {
            BlockPos anchor = target.relative(side);
            Direction face = side.getOpposite();
            if (!loaded(mc, anchor) || !mc.level.getBlockState(anchor).isFaceSturdy(mc.level, anchor, face)) continue;
            Vec3 hit = Vec3.atCenterOf(anchor).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
            if (mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(hit, face, anchor, false)).consumesAction()) swing(mc.player);
            placeDelay = delay;
            return;
        }
    }

    public boolean hasPendingBlinkRelease() { return blinkRelease; }

    public boolean buffer(Minecraft mc, ClientPacketListener listener, Packet<?> packet) {
        if (packet instanceof ServerboundClientTickEndPacket) {
            if (blinkRelease) flushBlink(mc, listener);
            return false;
        }
        if (!(packet instanceof ServerboundMovePlayerPacket || packet instanceof ServerboundPlayerInputPacket)) return false;
        if (!validBlinkConnection(mc, listener)) clearBlink();
        blinkConnection = listener;
        blinkLevel = mc.level;
        if (packet instanceof ServerboundPlayerInputPacket input) {
            blinkInput = input;
        } else {
            var player = mc.player;
            blinkPosition = new ServerboundMovePlayerPacket.PosRot(player.position(),
                    player.getYRot(), player.getXRot(), player.onGround(), player.horizontalCollision);
        }
        if (++blinkCount >= 100 && !blinkRelease) {
            gh.modules.set(gh.modules.find("Blink"), false, mc);
            gh.save();
            mc.player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Blink buffer limit reached"));
        }
        return true;
    }

    private void releaseBlink(Minecraft mc) {
        if (mc == null || !validBlinkConnection(mc, mc.getConnection())) {
            clearBlink();
        } else {
            blinkRelease = blinkInput != null || blinkPosition != null;
        }
    }

    private boolean validBlinkConnection(Minecraft mc, ClientPacketListener listener) {
        return blinkConnection != null && blinkConnection.equals(listener)
                && java.util.Objects.equals(blinkLevel, mc.level) && listener.getConnection().isConnected();
    }

    private void flushBlink(Minecraft mc, ClientPacketListener listener) {
        try {
            if (validBlinkConnection(mc, listener)) {
                var transport = listener.getConnection();
                if (blinkInput != null) transport.send(blinkInput);
                // The 26.3 server accepts one position packet between client tick-end markers.
                if (blinkPosition != null) transport.send(blinkPosition);
            }
        } finally {
            clearBlink();
        }
    }

    private void clearBlink() {
        blinkConnection = null;
        blinkLevel = null;
        blinkInput = null;
        blinkPosition = null;
        blinkCount = 0;
        blinkRelease = false;
    }
}

