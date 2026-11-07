package dev.ghosthunter.client.render;

import static dev.ghosthunter.client.core.Category.RENDER;

import dev.ghosthunter.client.GhostHunterClientClient;
import dev.ghosthunter.client.core.Module;
import dev.ghosthunter.client.core.Setting.ColorSetting;
import dev.ghosthunter.client.core.Setting.EnumSetting;
import dev.ghosthunter.client.core.Setting.NumberSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class WorldOverlays {
    private static final int MAX_MARKERS = 192;
    private record Style(NumberSetting range, ColorSetting color) { }
    private record Point(int x, int y) { }

    private final GhostHunterClientClient gh;
    private final Style entities;
    private final Style items;
    private final Style containers;
    private final Style tracers;
    private final Style names;
    private final Style ores;
    private final EnumSetting oreFilter;
    private final ColorSetting accent;
    private List<BlockPos> oreMarkers = List.of();
    private final List<BlockPos> scan = new ArrayList<>();
    private BlockPos center;
    private int nextSlice;
    private int scanRadius;

    public WorldOverlays(GhostHunterClientClient gh) {
        this.gh = gh;
        var mods = gh.modules;
        mods.add(RENDER, "NoBadEffects", "Suppresses blindness and darkness visuals, nausea and screen distortion.");
        containers = style(mods.add(RENDER, "StorageESP", "Outlines loaded storage blocks through walls."), 0xffaa4c, 40, 96);
        mods.add(RENDER, "NoHurtCam", "Suppresses the damage camera tilt.");
        names = style(mods.add(RENDER, "NameTags", "Shows player names, distance, and health through walls."), 0xffffff, 48, 96);
        mods.add(RENDER, "NoOverlay", "Hides fire, water, and suffocation overlays.");
        mods.add(RENDER, "Brightness", "Brightens the extracted world lightmap.");
        items = style(mods.add(RENDER, "ItemESP", "Outlines dropped items and displays stack counts."), 0xffdf69, 28, 64);
        mods.add(RENDER, "Terminal", "Enables the local terminal key and dot commands in chat.");
        var clickGui = mods.add(RENDER, "ClickGui", "Enables a custom highlight color for the always-available ClickGUI.");
        accent = clickGui.setting(new ColorSetting("Accent", 0x3d4dff));
        tracers = style(mods.add(RENDER, "Tracers", "Draws lines from the crosshair to nearby players."), 0x8bb9ff, 48, 96);
        var xray = mods.add(RENDER, "Xray", "Outlines selected ore blocks in loaded chunks through walls.");
        ores = style(xray, 0x54f0ee, 14, 24);
        oreFilter = xray.setting(new EnumSetting("Ore filter", "All ores", "All ores", "Valuable"));
        xray.tick(this::scanOres).cleanup(mc -> {
            center = null;
            scan.clear();
            oreMarkers = List.of();
        });
        entities = style(mods.add(RENDER, "ESP", "Outlines nearby living entities through walls."), 0x6584ff, 40, 96);
    }

    public int accentColor() { return accent.get(); }

    private static Style style(Module module, int color, int range, int maxRange) {
        return new Style(module.setting(new NumberSetting("Range", range, 4, maxRange, 1)),
                module.setting(new ColorSetting("Color", color)));
    }

    private void scanOres(Minecraft mc) {
        if (center == null) {
            center = mc.player.blockPosition();
            scanRadius = ores.range().get().intValue();
            nextSlice = -scanRadius;
            scan.clear();
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int radius = scanRadius;
        for (int count = 0; count < 4 && nextSlice <= radius; count++, nextSlice++) {
            int x = nextSlice;
            for (int z = -radius; z <= radius; z++) {
                pos.set(center.getX() + x, center.getY(), center.getZ() + z);
                if (!mc.level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) continue;
                for (int y = -radius; y <= radius; y++) {
                    if (x * x + y * y + z * z > radius * radius) continue;
                    pos.setY(center.getY() + y);
                    var state = mc.level.getBlockState(pos);
                    if (state.isAir()) continue;
                    if (ore(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath()) && scan.size() < 4096) {
                        scan.add(pos.immutable());
                    }
                }
            }
        }
        if (nextSlice > radius) {
            scan.sort(java.util.Comparator.comparingDouble(pos1 -> pos1.distSqr(center)));
            oreMarkers = List.copyOf(scan.subList(0, Math.min(scan.size(), MAX_MARKERS)));
            center = null;
        }
    }

    private boolean ore(String id) {
        return oreFilter.get().equals("All ores") ? id.endsWith("_ore") || id.equals("ancient_debris")
                : id.endsWith("diamond_ore") || id.endsWith("emerald_ore") || id.equals("ancient_debris");
    }

    public void draw(GuiGraphicsExtractor g, Minecraft mc, int width, int height, float partial) {
        if (mc.player == null || mc.level == null || mc.gui.hud.isHidden() || mc.gui.screen() != null) return;
        if (!(gh.modules.active("ESP") || gh.modules.active("ItemESP") || gh.modules.active("StorageESP")
                || gh.modules.active("Xray") || gh.modules.active("NameTags") || gh.modules.active("Tracers"))) return;
        View view = new View(g, mc, width, height, partial);
        gh.modules.run("ESP", mc, () -> view.entities(entities, entity -> entity instanceof LivingEntity,
                (entity, box) -> view.box(box, gh.friend(entity) ? 0xff54e991 : entities.color().get())));
        gh.modules.run("ItemESP", mc, () -> view.entities(items, entity -> entity instanceof ItemEntity,
                (entity, box) -> {
                    var stack = ((ItemEntity) entity).getItem();
                    view.box(box, items.color().get());
                    view.label(box, stack.getHoverName().getString() + " ×" + stack.getCount(), items.color().get());
                }));
        gh.modules.run("NameTags", mc, () -> view.entities(names, entity -> entity instanceof Player,
                (entity, box) -> {
                    Player player = (Player) entity;
                    int distance = (int) mc.player.distanceTo(player);
                    view.label(box, player.getGameProfile().name() + " " + (int) player.getHealth() + " HP "
                            + distance + " m", gh.friend(player) ? 0xff54e991 : names.color().get());
                }));
        gh.modules.run("Tracers", mc, () -> view.entities(tracers, entity -> entity instanceof Player,
                (entity, box) -> view.line((box[0] + box[2]) / 2, (box[1] + box[3]) / 2,
                        gh.friend(entity) ? 0xff54e991 : tracers.color().get())));
        gh.modules.run("StorageESP", mc, () -> storage(view));
        gh.modules.run("Xray", mc, () -> {
            for (BlockPos pos : oreMarkers) {
                if (view.inRange(Vec3.atCenterOf(pos), ores) && mc.level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)
                        && ore(BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(pos).getBlock()).getPath())) {
                    int[] box = view.project(new AABB(pos));
                    if (box != null) view.box(box, ores.color().get());
                }
            }
        });
    }

    private void storage(View view) {
        var player = view.mc.player;
        var chunkPos = player.chunkPosition();
        int chunkRadius = 1 + (containers.range().get().intValue() >> 4);
        int drawn = 0;
        for (int x = chunkPos.x() - chunkRadius; x <= chunkPos.x() + chunkRadius; x++) {
            for (int z = chunkPos.z() - chunkRadius; z <= chunkPos.z() + chunkRadius; z++) {
                var chunk = view.mc.level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                for (var entry : chunk.getBlockEntities().entrySet()) {
                    if ((entry.getValue() instanceof Container || entry.getValue() instanceof EnderChestBlockEntity)
                            && view.inRange(Vec3.atCenterOf(entry.getKey()), containers)) {
                        int[] box = view.project(new AABB(entry.getKey()));
                        if (box != null) {
                            view.box(box, containers.color().get());
                            if (++drawn >= MAX_MARKERS) return;
                        }
                    }
                }
            }
        }
    }

    private static final class View {
        final GuiGraphicsExtractor g;
        final Minecraft mc;
        final int width;
        final int height;
        final float partial;
        final Vec3 camera;
        final org.joml.Vector3fc forward;
        final Matrix4f projection;

        View(GuiGraphicsExtractor g, Minecraft mc, int width, int height, float partial) {
            this.g = g;
            this.mc = mc;
            this.width = width;
            this.height = height;
            this.partial = partial;
            var cam = mc.gameRenderer.mainCamera();
            camera = cam.position();
            forward = cam.forwardVector();
            projection = cam.getViewRotationProjectionMatrix(new Matrix4f());
        }

        boolean inRange(Vec3 point, Style style) {
            double range = style.range().get();
            return camera.distanceToSqr(point) <= range * range;
        }

        void entities(Style style, java.util.function.Predicate<Entity> filter,
                java.util.function.BiConsumer<Entity, int[]> draw) {
            int drawn = 0;
            for (Entity entity : mc.level.entitiesForRendering()) {
                if (dev.ghosthunter.client.util.GameActions.sameEntity(entity, mc.player) || !entity.isAlive() || !filter.test(entity)
                        || !inRange(entity.position(), style)) continue;
                int[] box = project(entity.getBoundingBox().move(entity.getPosition(partial).subtract(entity.position())));
                if (box != null) {
                    draw.accept(entity, box);
                    if (++drawn >= MAX_MARKERS) return;
                }
            }
        }

        Point project(Vec3 pos) {
            Vec3 offset = pos.subtract(camera);
            if (offset.x * forward.x() + offset.y * forward.y() + offset.z * forward.z() <= 0.15) return null;
            var ndc = projection.transformProject(offset.toVector3f());
            if (!Float.isFinite(ndc.x) || !Float.isFinite(ndc.y)) return null;
            return new Point(Math.round(Math.clamp((ndc.x + 1) * width / 2, -width, 2 * width)),
                    Math.round(Math.clamp((1 - ndc.y) * height / 2, -height, 2 * height)));
        }

        int[] project(AABB box) {
            int left = width * 2;
            int top = height * 2;
            int right = -width;
            int bottom = -height;
            for (int i = 0; i < 8; i++) {
                Point p = project(new Vec3((i & 1) == 0 ? box.minX : box.maxX,
                        (i & 2) == 0 ? box.minY : box.maxY, (i & 4) == 0 ? box.minZ : box.maxZ));
                if (p == null) return null;
                left = Math.min(left, p.x());
                right = Math.max(right, p.x());
                top = Math.min(top, p.y());
                bottom = Math.max(bottom, p.y());
            }
            if (left >= width || right < 0 || top >= height || bottom < 0) return null;
            return new int[]{left, top, Math.max(left + 2, right), Math.max(top + 2, bottom)};
        }

        void box(int[] bounds, int color) {
            int left = bounds[0], top = bounds[1], right = bounds[2], bottom = bounds[3];
            g.fill(left, top, right, top + 1, color);
            g.fill(left, bottom - 1, right, bottom, color);
            g.fill(left, top, left + 1, bottom, color);
            g.fill(right - 1, top, right, bottom, color);
        }

        void label(int[] box, String text, int color) {
            int middle = (box[0] + box[2]) / 2;
            int y = Math.max(0, box[1] - 11);
            int halfWidth = mc.font.width(text) / 2;
            g.fill(middle - halfWidth - 2, y, middle + halfWidth + 2, y + 10, 0xab181b21);
            g.centeredText(mc.font, text, middle, y + 1, color);
        }

        void line(int x, int y, int color) {
            int startX = width / 2;
            int startY = height / 2;
            var pose = g.pose().pushMatrix();
            pose.translate(startX, startY).rotate((float) Math.atan2(y - startY, x - startX));
            g.fill(0, 0, (int) Math.hypot(x - startX, y - startY), 1, color);
            pose.popMatrix();
        }
    }
}




