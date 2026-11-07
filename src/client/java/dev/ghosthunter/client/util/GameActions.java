package dev.ghosthunter.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.Optional;

public final class GameActions {
    private GameActions() { }

    @SuppressWarnings("ReferenceEquality") // Vanilla entity equality compares network IDs, which survive respawns.
    public static boolean sameEntity(net.minecraft.world.entity.Entity first, net.minecraft.world.entity.Entity second) {
        return first == second;
    }

    public static boolean playing(Minecraft client) {
        return client.player != null && client.level != null && client.gameMode != null
                && client.gui.screen() == null && sameEntity(client.player, client.getCameraEntity())
                && client.player.isAlive() && !client.player.isSpectator();
    }

    public static int find(LocalPlayer player, Item item, int slots) {
        for (int index = 0; index < slots; index++) if (player.getInventory().getItem(index).is(item)) return index;
        return -1;
    }

    public static void swap(Minecraft client, int index, int with) {
        LocalPlayer player = client.player;
        var menu = player.containerMenu;
        if (!menu.getCarried().isEmpty()) return;
        menu.findSlot(player.getInventory(), index).ifPresent(slot ->
                client.gameMode.handleContainerInput(menu.containerId, slot, with, ContainerInput.SWAP, player));
    }

    public static void click(Minecraft client, int index, ContainerInput action) {
        var player = client.player;
        client.gameMode.handleContainerInput(player.containerMenu.containerId, index, 0, action, player);
    }

    public static void swing(LocalPlayer player) {
        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
    }

    public static double armorScore(ItemStack stack, EquipmentSlot slot) {
        var equipment = stack.get(DataComponents.EQUIPPABLE);
        if (equipment == null || equipment.slot() != slot || stack.isEmpty()) return -1;
        double[] score = {0};
        stack.forEachModifier(slot, (attribute, modifier) -> {
            if (attribute.equals(Attributes.ARMOR)) score[0] += modifier.amount() * 4;
            if (attribute.equals(Attributes.ARMOR_TOUGHNESS)) score[0] += modifier.amount();
        });
        return score[0] + (stack.isDamaged() ? 0.2 * (1 - stack.getDamageValue() / (double) stack.getMaxDamage()) : 0.2);
    }

    public static boolean equip(Minecraft client, Slot equipment, int inventoryIndex) {
        var player = client.player;
        var menu = player.inventoryMenu;
        if (!menu.equals(player.containerMenu) || !menu.getCarried().isEmpty()
                || !equipment.mayPickup(player)) return false;
        int source = menu.findSlot(player.getInventory(), inventoryIndex).orElse(-1);
        if (source < 0 || !equipment.mayPlace(menu.getSlot(source).getItem())) return false;
        click(client, source, ContainerInput.PICKUP);
        click(client, equipment.index, ContainerInput.PICKUP);
        if (!menu.getCarried().isEmpty()) click(client, source, ContainerInput.PICKUP);
        return true;
    }

    public static double finite(double value, double fallback, double min, double max) {
        return Double.isFinite(value) ? Math.clamp(value, min, max) : fallback;
    }

    public static float wrap(float angle) {
        if (!Float.isFinite(angle)) return 0;
        float wrapped = angle % 360;
        return wrapped >= 180 ? wrapped - 360 : wrapped < -180 ? wrapped + 360 : wrapped;
    }

    public static float[] angles(Vec3 source, Vec3 target) {
        Vec3 vector = target.subtract(source);
        double horizontal = Math.hypot(vector.x, vector.z);
        if (!Double.isFinite(horizontal) || !Double.isFinite(vector.y) || vector.lengthSqr() < 1e-12) {
            return new float[]{0, 0};
        }
        return new float[]{wrap((float) Math.toDegrees(Math.atan2(vector.z, vector.x)) - 90),
                (float) -Math.toDegrees(Math.atan2(vector.y, horizontal))};
    }

    public static Optional<Vec3> intersection(AABB box, Vec3 start, Vec3 end) {
        if (!Double.isFinite(start.lengthSqr()) || !Double.isFinite(end.lengthSqr())) return Optional.empty();
        return box.contains(start) ? Optional.of(start) : box.clip(start, end);
    }

    public static boolean loaded(Minecraft client, BlockPos pos) {
        return client.level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }
}






