package dev.ghosthunter.client.modules;

import static dev.ghosthunter.client.core.Category.COMBAT;
import static dev.ghosthunter.client.util.GameActions.*;

import dev.ghosthunter.client.GhostHunterClientClient;
import dev.ghosthunter.client.core.Setting.BooleanSetting;
import dev.ghosthunter.client.core.Setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class CombatModules {
    private static final List<EquipmentSlot> ARMOR = List.of(
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    private final GhostHunterClientClient gh;
    public final NumberSetting reach;
    public final NumberSetting hitbox;
    public final NumberSetting misplace;
    public final NumberSetting velocityHorizontal;
    public final NumberSetting velocityVertical;
    private final BooleanSetting missBlocks;
    private int previousHurt;
    private int crystalDelay;
    private int armorDelay;
    private int elytraSlot = -1;
    private net.minecraft.client.player.LocalPlayer elytraOwner;
    private int shieldSlot = -1;
    private net.minecraft.client.player.LocalPlayer shieldOwner;
    private boolean sprintReleased;

    public CombatModules(GhostHunterClientClient gh) {
        this.gh = gh;
        var modules = gh.modules;
        modules.add(COMBAT, "CrystalOptimizer", "Removes hit end crystals locally while awaiting server confirmation.");
        var clickAim = modules.add(COMBAT, "ClickAimAssist", "Nudges aim toward a visible target before an attack.");
        clickAim.setting(new NumberSetting("Degrees", 8, 1, 20, 1));
        modules.add(COMBAT, "ShieldBreaker", "Temporarily selects a hotbar axe against a blocking target.")
                .tick(this::restoreShield).cleanup(this::restoreShield);
        missBlocks = modules.add(COMBAT, "AntiMisclick", "Cancels attacks on air, optionally also blocks.")
                .setting(new BooleanSetting("Block swings", false));
        var crystal = modules.add(COMBAT, "AutoCrystal", "While holding a crystal, places on the aimed base and hits nearby crystals.");
        var crystalRate = crystal.setting(new NumberSetting("Delay ticks", 5, 3, 20, 1));
        crystal.tick(mc -> crystal(mc, crystalRate.get().intValue())).cleanup(mc -> crystalDelay = 0);
        modules.add(COMBAT, "JumpReset", "Jumps after a new hit while you are grounded and moving forward.")
                .tick(mc -> {
                    int hurt = mc.player.hurtTime;
                    if (playing(mc) && hurt > previousHurt && mc.player.onGround() && mc.options.keyUp.isDown()) {
                        mc.player.jumpFromGround();
                    }
                    previousHurt = hurt;
                }).cleanup(mc -> previousHurt = 0);
        modules.add(COMBAT, "ElytraSwap", "Equips an inventory elytra while falling with jump held, then swaps back on landing.")
                .tick(this::elytra).cleanup(this::restoreElytra);
        var totem = modules.add(COMBAT, "AutoTotem", "Moves a totem into the offhand below the configured health.");
        var health = totem.setting(new NumberSetting("Health", 10, 1, 20, 1));
        totem.tick(mc -> {
            if (playing(mc) && mc.player.getHealth() <= health.get()
                    && !mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
                int slot = find(mc.player, Items.TOTEM_OF_UNDYING, 36);
                if (slot >= 0) swap(mc, slot, 40);
            }
        });
        modules.add(COMBAT, "AutoArmor", "Equips better armor based on defense, toughness, and condition.")
                .tick(this::armor).cleanup(mc -> armorDelay = 0);
        var trigger = modules.add(COMBAT, "TriggerBot", "Attacks a living target under the crosshair when charged.");
        var airborne = trigger.setting(new BooleanSetting("Falling only", false));
        trigger.tick(mc -> {
            if (playing(mc) && !mc.player.isUsingItem() && mc.player.getAttackStrengthScale(0.5f) >= 0.98f
                    && (!airborne.get() || mc.player.fallDistance > 0)
                    && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity target
                    && target.isAlive() && !sameEntity(target, mc.player) && !gh.friend(target)) {
                mc.gameMode.attack(mc.player, target);
                swing(mc.player);
            }
        });
        var aim = modules.add(COMBAT, "AimAssist", "Smooths aiming toward visible living targets while attack is held.");
        var speed = aim.setting(new NumberSetting("Degrees per tick", 2, 0.25, 8, 0.25));
        aim.tick(mc -> {
            if (playing(mc) && mc.options.keyAttack.isDown()) aim(mc, 22, speed.get());
        });
        hitbox = modules.add(COMBAT, "Hitboxes", "Expands client raycast boxes around living targets.")
                .setting(new NumberSetting("Padding", 0.15, 0, 0.6, 0.05));
        misplace = modules.add(COMBAT, "Misplace", "Moves the effective target box toward your eye by a bounded distance.")
                .setting(new NumberSetting("Offset", 0.15, 0, 0.6, 0.05));
        var velocity = modules.add(COMBAT, "Velocity", "Scales horizontal and vertical server knockback.");
        velocityHorizontal = velocity.setting(new NumberSetting("Horizontal", 0.5, 0, 1, 0.05));
        velocityVertical = velocity.setting(new NumberSetting("Vertical", 1, 0, 1, 0.05));
        reach = modules.add(COMBAT, "Reach", "Extends local entity targeting within the configured range.")
                .setting(new NumberSetting("Distance", 3.5, 3, 6, 0.1));
        modules.add(COMBAT, "WTap", "Releases sprint on attack and restores it on the next tick while moving.")
                .tick(mc -> {
                    if (sprintReleased && playing(mc) && mc.options.keyUp.isDown() && mc.player.canSprint()) {
                        mc.player.setSprinting(true);
                    }
                    sprintReleased = false;
                }).cleanup(mc -> sprintReleased = false);
    }

    public boolean shouldCancelAttack(Minecraft mc) {
        return mc.hitResult == null || mc.hitResult.getType() == HitResult.Type.MISS
                || (missBlocks.get() && mc.hitResult.getType() == HitResult.Type.BLOCK);
    }

    public void clickAim(Minecraft mc) {
        NumberSetting amount = (NumberSetting) gh.modules.find("ClickAimAssist").settings().getFirst();
        aim(mc, amount.get(), amount.get());
    }

    public void beforeAttack(Minecraft mc, Entity target) {
        gh.modules.run("ShieldBreaker", mc, () -> {
            if (!(target instanceof LivingEntity living) || !living.isBlocking()) return;
            var inventory = mc.player.getInventory();
            for (int slot = 0; slot < 9; slot++) {
                String id = BuiltInRegistries.ITEM.getKey(inventory.getItem(slot).getItem()).getPath();
                if (id.endsWith("_axe")) {
                    if (shieldSlot < 0) {
                        shieldSlot = inventory.getSelectedSlot();
                        shieldOwner = mc.player;
                    }
                    inventory.setSelectedSlot(slot);
                    return;
                }
            }
        });
    }

    public void afterAttack(Minecraft mc, Entity target) {
        gh.modules.run("CrystalOptimizer", mc, () -> {
            if (target instanceof EndCrystal && target.isAlive()) target.discard();
        });
        gh.modules.run("WTap", mc, () -> {
            sprintReleased = mc.options.keyUp.isDown() && mc.player.canSprint();
            if (mc.player.isSprinting()) mc.player.setSprinting(false);
        });
    }
    private void restoreShield(Minecraft mc) {
        if (shieldSlot >= 0 && mc != null && sameEntity(shieldOwner, mc.player)) {
            shieldOwner.getInventory().setSelectedSlot(shieldSlot);
        }
        shieldOwner = null;
        shieldSlot = -1;
    }

    private void crystal(Minecraft mc, int delay) {
        if (!playing(mc) || !mc.player.getMainHandItem().is(Items.END_CRYSTAL)) return;
        if (crystalDelay > 0) {
            crystalDelay--;
            return;
        }
        var player = mc.player;
        for (EndCrystal crystal : mc.level.getEntitiesOfClass(EndCrystal.class, player.getBoundingBox().inflate(4))) {
            if (player.isWithinEntityInteractionRange(crystal, 0) && player.hasLineOfSight(crystal)) {
                mc.gameMode.attack(player, crystal);
                swing(player);
                crystalDelay = delay;
                return;
            }
        }
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                || hit.getDirection() != Direction.UP) return;
        var state = mc.level.getBlockState(hit.getBlockPos());
        var above = hit.getBlockPos().above();
        if ((state.is(Blocks.OBSIDIAN) || state.is(Blocks.BEDROCK)) && mc.level.isEmptyBlock(above)
                && mc.level.getEntities(player, new AABB(above).expandTowards(0, 1, 0)).isEmpty()) {
            if (mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit).consumesAction()) swing(player);
            crystalDelay = delay;
        }
    }

    private void aim(Minecraft mc, double cone, double speed) {
        var player = mc.player;
        float yaw = player.getYRot();
        float pitch = player.getXRot();
        double nearest = cone;
        float yawStep = 0;
        float pitchStep = 0;
        for (LivingEntity target : mc.level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(5), target -> !sameEntity(target, player) && target.isAlive()
                        && !target.isInvisible() && !gh.friend(target))) {
            if (!player.hasLineOfSight(target)) continue;
            float[] angle = angles(player.getEyePosition(), target.getBoundingBox().getCenter());
            float dy = wrap(angle[0] - yaw);
            float dp = angle[1] - pitch;
            double error = Math.hypot(dy, dp);
            if (error <= nearest) {
                nearest = error;
                yawStep = dy;
                pitchStep = dp;
            }
        }
        if (yawStep != 0 || pitchStep != 0) {
            player.setYRot(yaw + (float) Math.clamp(yawStep, -speed, speed));
            player.setXRot(Math.clamp(pitch + (float) Math.clamp(pitchStep, -speed, speed), -90, 90));
        }
    }

    private void elytra(Minecraft mc) {
        if (!playing(mc)) return;
        if (mc.player.onGround()) {
            restoreElytra(mc);
        } else if (mc.player.fallDistance > 0 && mc.options.keyJump.isDown() && elytraSlot < 0
                && !mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
            int source = find(mc.player, Items.ELYTRA, 36);
            if (source >= 0 && equip(mc, armorSlot(mc, EquipmentSlot.CHEST), source)) {
                elytraSlot = source;
                elytraOwner = mc.player;
            }
        }
    }

    private void restoreElytra(Minecraft mc) {
        if (elytraSlot >= 0 && mc != null && sameEntity(elytraOwner, mc.player)
                && mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
            var armor = armorSlot(mc, EquipmentSlot.CHEST);
            if (mc.player.getInventory().getItem(elytraSlot).isEmpty()
                    && mc.player.inventoryMenu.equals(mc.player.containerMenu)
                    && mc.player.inventoryMenu.getCarried().isEmpty() && armor.mayPickup(mc.player)) {
                click(mc, armor.index, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE);
            } else {
                equip(mc, armor, elytraSlot);
            }
        }
        elytraSlot = -1;
        elytraOwner = null;
    }

    private void armor(Minecraft mc) {
        if (!playing(mc) || !mc.player.inventoryMenu.equals(mc.player.containerMenu)) return;
        if (armorDelay > 0) {
            armorDelay--;
            return;
        }
        for (EquipmentSlot slot : ARMOR) {
            if (slot == EquipmentSlot.CHEST && (elytraSlot >= 0
                    || mc.player.getItemBySlot(slot).is(Items.ELYTRA))) continue;
            double score = armorScore(mc.player.getItemBySlot(slot), slot);
            int best = -1;
            for (int i = 0; i < 36; i++) {
                double next = armorScore(mc.player.getInventory().getItem(i), slot);
                if (next > score && next > 0) {
                    score = next;
                    best = i;
                }
            }
            if (best >= 0 && equip(mc, armorSlot(mc, slot), best)) {
                armorDelay = 4;
                return;
            }
        }
    }

    private static Slot armorSlot(Minecraft mc, EquipmentSlot slot) {
        return mc.player.inventoryMenu.getSlot(5 + ARMOR.indexOf(slot));
    }

    public HitResult raycast(Minecraft mc, Entity camera, float partial, HitResult original) {
        var player = mc.player;
        if (!sameEntity(camera, player)) return original;
        double range = gh.modules.active("Reach") ? Math.max(reach.get(), player.entityInteractionRange())
                : player.entityInteractionRange();
        double padding = gh.modules.active("Hitboxes") ? hitbox.get() : 0;
        double offset = gh.modules.active("Misplace") ? misplace.get() : 0;
        Vec3 start = player.getEyePosition(partial);
        Vec3 end = start.add(player.getViewVector(partial).scale(range));
        HitResult blocker = camera.pick(range, partial, false);
        double nearest = blocker.getType() == HitResult.Type.BLOCK
                ? start.distanceToSqr(blocker.getLocation()) : range * range;
        HitResult result = original;
        if (original instanceof EntityHitResult) nearest = Math.min(nearest, start.distanceToSqr(original.getLocation()));
        for (Entity target : mc.level.getEntities(player, new AABB(start, end).inflate(1.5),
                entity -> entity.isPickable() && !entity.isSpectator() && !sameEntity(entity.getRootVehicle(), player.getRootVehicle()))) {
            AABB box = target.getBoundingBox().inflate(target instanceof LivingEntity ? padding : 0);
            if (offset > 0) box = box.move(start.subtract(box.getCenter()).normalize().scale(offset));
            var intersection = intersection(box, start, end);
            if (intersection.isEmpty()) continue;
            double distance = start.distanceToSqr(intersection.get());
            if (distance < nearest) {
                nearest = distance;
                result = new EntityHitResult(target, intersection.get());
            }
        }
        return result;
    }

    public Vec3 scaleVelocity(Vec3 motion) {
        return motion.multiply(velocityHorizontal.get(), velocityVertical.get(), velocityHorizontal.get());
    }
}






