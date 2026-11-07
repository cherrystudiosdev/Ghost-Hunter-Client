package dev.ghosthunter.client.render;

import dev.ghosthunter.client.GhostHunterClientClient;
import dev.ghosthunter.client.config.ConfigStore.Placement;
import dev.ghosthunter.client.core.Category;
import dev.ghosthunter.client.core.Module;
import dev.ghosthunter.client.core.Setting.BooleanSetting;
import dev.ghosthunter.client.core.Setting.ColorSetting;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class Hud {
    public record Handle(String name, int x, int y, int width, int height, List<String> lines) {
        public Handle { lines = List.copyOf(lines); }
    }

    private final GhostHunterClientClient gh;
    private final BooleanSetting watermark;
    private final BooleanSetting arrayList;
    private final BooleanSetting coords;
    private final BooleanSetting fps;
    private final BooleanSetting ping;
    private final ColorSetting color;

    public Hud(GhostHunterClientClient gh) {
        this.gh = gh;
        var module = gh.modules.add(Category.RENDER, "Hud", "Shows individually movable readouts and an active module list.");
        watermark = module.setting(new BooleanSetting("Watermark", true));
        arrayList = module.setting(new BooleanSetting("Module list", true));
        coords = module.setting(new BooleanSetting("Coordinates", true));
        fps = module.setting(new BooleanSetting("FPS", true));
        ping = module.setting(new BooleanSetting("Ping", true));
        color = module.setting(new ColorSetting("Text color", 0xdce2ff));
    }

    public static List<Handle> handles(Minecraft mc, int width, int height) {
        var gh = GhostHunterClientClient.instance();
        return gh.modules.call("Hud", mc, () -> gh.hud.layout(mc, width, height), List.of());
    }

    private List<Handle> layout(Minecraft mc, int width, int height) {
        if (mc.player == null) return List.of();
        List<Handle> result = new ArrayList<>();
        if (watermark.get()) add(result, mc, width, height, "hud.watermark", 5, 5, List.of("Ghost Hunter"));
        if (arrayList.get()) {
            List<String> names = gh.modules.all().stream().filter(Module::enabled).map(module -> module.name)
                    .sorted(Comparator.comparingInt((String text) -> mc.font.width(text)).reversed())
                    .limit(Math.max(1, (height - 20) / 11)).toList();
            int listWidth = names.stream().mapToInt(mc.font::width).max().orElse(0);
            if (!names.isEmpty()) add(result, mc, width, height, "hud.list", width - listWidth - 8, 5, names);
        }
        if (coords.get()) {
            var player = mc.player;
            String position = String.format(Locale.ROOT, "XYZ %.1f  %.1f  %.1f", player.getX(), player.getY(), player.getZ());
            add(result, mc, width, height, "hud.coords", 5, height - 45, List.of(position));
        }
        if (fps.get()) add(result, mc, width, height, "hud.fps", 5, height - 33, List.of(mc.getFps() + " FPS"));
        if (ping.get()) {
            var connection = mc.getConnection();
            var playerInfo = connection == null ? null : connection.getPlayerInfo(mc.player.getUUID());
            String latency = playerInfo == null ? "Ping unavailable" : playerInfo.getLatency() + " ms";
            add(result, mc, width, height, "hud.ping", 5, height - 21, List.of(latency));
        }
        return result;
    }

    private void add(List<Handle> handles, Minecraft mc, int width, int height, String name,
            int x, int y, List<String> lines) {
        int w = lines.stream().mapToInt(mc.font::width).max().orElse(0) + 4;
        int h = lines.size() * 11;
        Placement place = gh.config.placements.getOrDefault(name, new Placement(x, y, false));
        handles.add(new Handle(name, Math.clamp(place.x(), 0, Math.max(0, width - w)),
                Math.clamp(place.y(), 0, Math.max(0, height - h)), w, h, lines));
    }

    public void draw(GuiGraphicsExtractor g, Minecraft mc, int width, int height, boolean editor) {
        if (mc.gui.hud.isHidden() && !editor) return;
        for (Handle handle : layout(mc, width, height)) {
            if (editor) g.fill(handle.x(), handle.y(), handle.x() + handle.width(),
                    handle.y() + handle.height(), 0xbb1f2326);
            int y = handle.y() + 1;
            for (String line : handle.lines()) {
                g.text(mc.font, line, handle.x() + 2, y, color.get(), true);
                y += 11;
            }
        }
    }
}


