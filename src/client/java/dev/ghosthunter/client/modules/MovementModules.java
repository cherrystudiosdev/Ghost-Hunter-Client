package dev.ghosthunter.client.modules;

import static dev.ghosthunter.client.core.Category.MOVEMENT;
import static dev.ghosthunter.client.util.GameActions.playing;

import dev.ghosthunter.client.GhostHunterClientClient;
import dev.ghosthunter.client.core.Setting.BooleanSetting;
import dev.ghosthunter.client.core.Setting.NumberSetting;
import dev.ghosthunter.client.util.Keys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class MovementModules {
    private final BooleanSetting invJump;
    public final NumberSetting stepHeight;
    private final NumberSetting flightSpeed;

    public MovementModules(GhostHunterClientClient gh) {
        var modules = gh.modules;
        modules.add(MOVEMENT, "MoveClickBypass", "Stops movement briefly when sending an inventory click.");
        invJump = modules.add(MOVEMENT, "InventoryMove", "Reads physical movement keys while a container screen is open.")
                .setting(new BooleanSetting("Allow jump", false));
        modules.add(MOVEMENT, "NoJumpDelay", "Removes the repeat-jump cooldown for the local player.");
        modules.add(MOVEMENT, "NoSlowDown", "Removes the local movement penalty from using an item.");
        var entityControl = modules.add(MOVEMENT, "EntityControl", "Steers a living mount locally when it cannot normally be controlled.");
        var mountSpeed = entityControl.setting(new NumberSetting("Speed", 0.24, 0.05, 0.65, 0.01));
        entityControl.tick(mc -> {
            if (playing(mc) && mc.player.getVehicle() instanceof LivingEntity mount
                    && !dev.ghosthunter.client.util.GameActions.sameEntity(mount.getControllingPassenger(), mc.player)) {
                Vec3 move = horizontal(mc, mountSpeed.get());
                if (move.horizontalDistanceSqr() > 0) {
                    mount.setYRot(mc.player.getYRot());
                    mount.setDeltaMovement(move.x, mount.getDeltaMovement().y, move.z);
                    mount.move(net.minecraft.world.entity.MoverType.SELF,
                            new Vec3(move.x, 0, move.z));
                }
            }
        });
        var stairs = modules.add(MOVEMENT, "StairsSpeed", "Maintains a minimum walking speed on stairs of any material.");
        var stairSpeed = stairs.setting(new NumberSetting("Speed", 0.27, 0.1, 0.45, 0.01));
        stairs.tick(mc -> {
            if (playing(mc) && mc.player.onGround() && (mc.level.getBlockState(mc.player.getOnPos()).getBlock()
                    instanceof StairBlock || mc.level.getBlockState(mc.player.blockPosition()).getBlock() instanceof StairBlock)) {
                accelerate(mc, stairSpeed.get());
            }
        });
        modules.add(MOVEMENT, "WaterWalk", "Keeps the player buoyant at the water surface unless sneaking.")
                .tick(mc -> {
                    if (playing(mc) && mc.player.isInWater() && !mc.player.isShiftKeyDown()) {
                        var motion = mc.player.getDeltaMovement();
                        mc.player.setDeltaMovement(motion.x, mc.player.isUnderWater() ? 0.12 : 0.04, motion.z);
                    }
                });
        modules.add(MOVEMENT, "SafeWalk", "Applies sneak edge protection while walking.");
        modules.add(MOVEMENT, "NoPush", "Ignores client-side entity and fluid pushes.");
        modules.add(MOVEMENT, "Spider", "Climbs vertical walls while pushing into them.");
        modules.find("Spider").tick(mc -> {
            if (playing(mc) && mc.player.horizontalCollision && mc.player.input.hasForwardImpulse()) {
                Vec3 motion = mc.player.getDeltaMovement();
                mc.player.setDeltaMovement(motion.x, Math.max(0.18, motion.y), motion.z);
            }
        });
        var strafe = modules.add(MOVEMENT, "Strafe", "Applies horizontal velocity in the pressed movement direction.");
        var strafeSpeed = strafe.setting(new NumberSetting("Speed", 0.22, 0.1, 0.45, 0.01));
        strafe.tick(mc -> {
            if (playing(mc) && !mc.player.isInWater() && !mc.player.isPassenger()
                    && !mc.player.isFallFlying()) accelerate(mc, strafeSpeed.get());
        });
        modules.add(MOVEMENT, "Sprint", "Starts sprinting when forward input and vanilla sprint conditions allow it.")
                .tick(mc -> {
                    if (playing(mc) && !gh.modules.active("AntiHunger") && mc.player.canSprint()
                            && !mc.player.isShiftKeyDown() && !mc.player.isUsingItem()
                            && !mc.player.horizontalCollision && mc.player.input.hasForwardImpulse()) {
                        mc.player.setSprinting(true);
                    }
                });
        stepHeight = modules.add(MOVEMENT, "Step", "Increases the local player's collision step height.")
                .setting(new NumberSetting("Height", 1, 0.6, 1.5, 0.1));
        var fly = modules.add(MOVEMENT, "Fly", "Flies with movement keys, jump to rise and sneak to descend.");
        flightSpeed = fly.setting(new NumberSetting("Speed", 0.32, 0.08, 0.8, 0.01));
        fly.tick(mc -> {
            if (!playing(mc) || mc.player.isPassenger() || mc.player.isFallFlying()) return;
            Vec3 move = horizontal(mc, flightSpeed.get());
            double y = mc.options.keyJump.isDown() ? flightSpeed.get()
                    : mc.options.keyShift.isDown() ? -flightSpeed.get() : 0.08;
            mc.player.setDeltaMovement(move.x, y, move.z);
            mc.player.resetFallDistance();
        });
    }

    private static void accelerate(Minecraft mc, double speed) {
        Vec3 move = horizontal(mc, speed);
        Vec3 motion = mc.player.getDeltaMovement();
        if (move.horizontalDistanceSqr() > 0 && motion.horizontalDistanceSqr() < speed * speed) {
            mc.player.setDeltaMovement(move.x, motion.y, move.z);
        }
    }

    private static Vec3 horizontal(Minecraft mc, double speed) {
        Vec2 input = mc.player.input.getMoveVector();
        double yaw = Math.toRadians(mc.player.getYRot());
        return new Vec3(input.x * Math.cos(yaw) - input.y * Math.sin(yaw), 0,
                input.y * Math.cos(yaw) + input.x * Math.sin(yaw)).normalize().scale(speed);
    }

    public Input inventoryInput(Minecraft mc, Input vanilla) {
        if (!(mc.gui.screen() instanceof AbstractContainerScreen<?>)) return vanilla;
        return new Input(Keys.down(mc.options.keyUp), Keys.down(mc.options.keyDown),
                Keys.down(mc.options.keyLeft), Keys.down(mc.options.keyRight),
                invJump.get() && Keys.down(mc.options.keyJump), false, false);
    }

    public static Vec2 vector(Input input) {
        int x = (input.left() ? 1 : 0) - (input.right() ? 1 : 0);
        int y = (input.forward() ? 1 : 0) - (input.backward() ? 1 : 0);
        return new Vec2(x, y).normalized();
    }
}


