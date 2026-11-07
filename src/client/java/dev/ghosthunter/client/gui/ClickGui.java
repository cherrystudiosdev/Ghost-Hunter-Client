package dev.ghosthunter.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ghosthunter.client.GhostHunterClientClient;
import dev.ghosthunter.client.config.ConfigStore.Placement;
import dev.ghosthunter.client.core.Category;
import dev.ghosthunter.client.core.Module;
import dev.ghosthunter.client.core.Setting;
import dev.ghosthunter.client.core.Setting.BooleanSetting;
import dev.ghosthunter.client.core.Setting.ColorSetting;
import dev.ghosthunter.client.core.Setting.EnumSetting;
import dev.ghosthunter.client.core.Setting.KeybindSetting;
import dev.ghosthunter.client.core.Setting.NumberSetting;
import dev.ghosthunter.client.render.Hud;
import java.awt.Color;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Pixel-aligned category panels and an inline editor over the live game view. */
public final class ClickGui extends Screen {
    private static final int GAP = 4;
    private static final int TITLE = 17;
    private static final int ROW = 12;
    private static final int ACCENT = 0xff3d4dff;
    private static final long ANIMATION = 120_000_000;

    private final GhostHunterClientClient gh;
    private final EnumMap<Category, Integer> scroll = new EnumMap<>(Category.class);
    private final List<Region> regions = new ArrayList<>();
    private final long opened = System.nanoTime();
    private EditBox search;
    private Module settings;
    private Module hovered;
    private long hoveredSince;
    private Module binding;
    private Region drag;
    private double dragX;
    private double dragY;
    private boolean moved;
    private long closing;

    private record Region(int x, int y, int width, int height, Category category,
            Module module, Setting<?> setting, String hud) {
        boolean hits(double px, double py) {
            return px >= x && px < x + width && py >= y && py < y + height;
        }
    }

    public ClickGui(GhostHunterClientClient gh) {
        super(Component.literal("Ghost Hunter Client"));
        this.gh = gh;
    }

    @Override protected void init() {
        String filter = search == null ? "" : search.getValue();
        search = addRenderableWidget(new EditBox(font, 4, height - 18, Math.min(width - 8, 160),
                14, Component.literal("Filter modules")));
        search.setHint(Component.literal("Search modules"));
        search.setMaxLength(40);
        search.setValue(filter);
        search.visible = !filter.isEmpty();
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void extractBackground(GuiGraphicsExtractor g, int x, int y, float delta) {
        g.fill(0, 0, width, height, 0x34000000);
    }

    @Override public void tick() {
        if (closing != 0 && System.nanoTime() - closing >= ANIMATION) super.onClose();
    }

    @Override public void onClose() {
        if (closing == 0) closing = System.nanoTime();
    }

    @Override public void removed() { gh.save(); }

    @Override public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE || gh.matchesGuiKey(event)) {
            onClose();
            return true;
        }
        if (binding != null) {
            binding.bind.set(event.key() == InputConstants.KEY_DELETE ? KeybindSetting.UNBOUND
                    : InputConstants.getKey(event).getName());
            binding = null;
            return true;
        }
        if (event.key() == InputConstants.KEY_F && event.hasControlDown()) {
            search.visible = true;
            setFocused(search);
            return true;
        }
        if (event.key() == InputConstants.KEY_DELETE && !search.isFocused() && hovered != null) {
            hovered.bind.reset();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        regions.clear();
        gh.modules.run("Hud", minecraft, () -> gh.hud.draw(g, minecraft, width, height, true));
        Module previouslyHovered = hovered;
        hovered = null;
        long now = System.nanoTime();
        double progress = closing == 0 ? (now - opened) / (double) ANIMATION
                : 1 - (now - closing) / (double) ANIMATION;
        int slide = (int) (5 * (1 - Math.clamp(progress, 0, 1)));
        int panelWidth = Math.min(118, Math.max(1, (width - GAP * 6) / 5));
        int miscBottom = GAP;
        for (Category category : Category.values()) {
            int column = switch (category) {
                case PLAYER -> 0;
                case RENDER -> 1;
                case COMBAT -> 2;
                case MOVEMENT -> 3;
                case MISC, WORLD -> 4;
            };
            int x = GAP + column * (panelWidth + GAP);
            int y = category == Category.WORLD ? miscBottom + GAP : GAP;
            int bottom = drawPanel(g, category, x, y, panelWidth, slide);
            if (category == Category.MISC) miscBottom = bottom;
        }
        if (settings != null) drawSettings(g, panelWidth);
        Hud.handles(minecraft, width, height).forEach(handle ->
                regions.add(new Region(handle.x(), handle.y(), handle.width(), handle.height(),
                        null, null, null, handle.name())));
        Region underMouse = at(mx, my);
        if (underMouse != null) hovered = underMouse.module();
        if (hovered != previouslyHovered) hoveredSince = now;
        super.extractRenderState(g, mx, my, delta);
        if (hovered != null && underMouse.setting() == null && drag == null && now - hoveredSince > 450_000_000L) {
            String text = hovered.description;
            int available = Math.min(240, Math.max(20, width - 12));
            var lines = font.split(Component.literal(text), available);
            int tooltipWidth = lines.stream().mapToInt(font::width).max().orElse(0);
            int x = Math.clamp(mx + 8, 2, Math.max(2, width - tooltipWidth - 6));
            int y = Math.clamp(my + 10, 2, Math.max(2, height - lines.size() * 10 - 6));
            g.fill(x, y, x + tooltipWidth + 4, y + lines.size() * 10 + 3, 0xf015181c);
            for (var line : lines) {
                g.text(font, line, x + 2, y + 2, 0xffffffff, false);
                y += 10;
            }
        }
    }

    private int drawPanel(GuiGraphicsExtractor g, Category category, int baseX, int baseY,
            int w, int slide) {
        Placement placement = gh.config.placements.getOrDefault(category.name(), new Placement(baseX, baseY, false));
        int x = Math.clamp(placement.x(), 0, Math.max(0, width - w));
        int y = Math.clamp(placement.y(), 0, Math.max(0, height - TITLE - 20));
        int drawY = y - slide;
        int limit = Math.min(height - (search.visible ? 20 : 4), category == Category.MISC
                && !gh.config.placements.containsKey(Category.WORLD.name()) ? height / 2 : height);
        String filter = search.getValue().toLowerCase(Locale.ROOT);
        List<Module> entries = gh.modules.all().stream().filter(module -> module.category == category
                && module.name.toLowerCase(Locale.ROOT).contains(filter)).toList();
        int visible = placement.collapsed() ? 0 : Math.min(entries.size(), Math.max(0, (limit - y - TITLE) / ROW));
        int first = Math.clamp(scroll.getOrDefault(category, 0), 0, Math.max(0, entries.size() - visible));
        scroll.put(category, first);
        g.fill(x, drawY, x + w, drawY + TITLE + ROW * visible + 1, 0x99000000);
        g.fill(x, drawY, x + w, drawY + TITLE, 0xeb1f2326);
        g.enableScissor(x, 0, x + w, height);
        var titlePose = g.pose().pushMatrix();
        titlePose.translate(x + w / 2f, drawY + 3).scale(1.22f);
        g.centeredText(font, category.title, 0, 0, 0xffffffff);
        titlePose.popMatrix();
        regions.add(new Region(x, drawY, w, TITLE, category, null, null, null));
        for (int index = 0; index < visible; index++) {
            Module module = entries.get(first + index);
            int row = drawY + TITLE + index * ROW;
            g.fill(x, row, x + w, row + ROW - 1, module.enabled() ? accent() : 0xe52a2e31);
            fitText(g, binding == module ? "Press key" : module.name, x, row, w);
            regions.add(new Region(x, row, w, ROW, category, module, null, null));
        }
        g.disableScissor();
        return y + TITLE + ROW * visible;
    }

    private void fitText(GuiGraphicsExtractor g, String label, int x, int y, int width) {
        float scale = Math.min(1, Math.max(1, width - 4) / (float) Math.max(1, font.width(label)));
        var pose = g.pose().pushMatrix();
        pose.translate(x + width / 2f, y + 1 + (1 - scale) * 4).scale(scale);
        g.centeredText(font, label, 0, 0, 0xffffffff);
        pose.popMatrix();
    }

    private int accent() {
        return gh.modules.active("ClickGui") ? gh.accentColor() : ACCENT;
    }

    private void drawSettings(GuiGraphicsExtractor g, int panelWidth) {
        List<Setting<?>> values = new ArrayList<>(settings.settings());
        values.add(settings.bind);
        int w = Math.min(width - 4, Math.max(116, panelWidth));
        int x = width - w - 2;
        int y = Math.max(1, height - 21 - TITLE - values.size() * ROW);
        g.fill(x, y, x + w, y + TITLE, 0xf01f2326);
        g.centeredText(font, settings.name + " settings", x + w / 2, y + 4, 0xffffffff);
        regions.add(new Region(x, y, w, TITLE, null, settings, null, null));
        y += TITLE;
        for (Setting<?> value : values) {
            g.fill(x, y, x + w, y + ROW - 1, 0xf02a2e31);
            if (value instanceof NumberSetting number) {
                g.fill(x, y + ROW - 3, x + (int) (number.fraction() * w), y + ROW - 1, accent());
            } else if (value instanceof ColorSetting) {
                for (int col = 0; col < w; col++) {
                    g.fill(x + col, y + ROW - 3, x + col + 1, y + ROW - 1, color(col / (float) w));
                }
            }
            g.enableScissor(x, y, x + w, y + ROW);
            fitText(g, binding == settings && value == settings.bind ? "Press key"
                    : value.name() + "  " + value.label(), x, y, w);
            g.disableScissor();
            regions.add(new Region(x, y, w, ROW, null, settings, value, null));
            y += ROW;
        }
    }

    private Region at(double x, double y) {
        for (Region region : regions.reversed()) if (region.hits(x, y)) return region;
        return null;
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (closing != 0) return true;
        if (gh.matchesGuiMouse(event)) {
            onClose();
            return true;
        }
        if (binding != null) {
            binding.bind.set(InputConstants.Type.MOUSE.getOrCreate(event.button()).getName());
            binding = null;
            return true;
        }
        if (super.mouseClicked(event, doubleClick)) return true;
        Region region = at(event.x(), event.y());
        if (region == null) {
            settings = null;
            return true;
        }
        boolean left = event.button() == InputConstants.MOUSE_BUTTON_LEFT;
        boolean right = event.button() == InputConstants.MOUSE_BUTTON_RIGHT;
        if (region.setting() != null && (left || right)) {
            edit(region, event.x(), left);
            if (left && region.setting() instanceof NumberSetting) drag = region;
        } else if (region.hud() != null || region.module() == null) {
            if (left) {
                drag = region;
                dragX = event.x() - region.x();
                dragY = event.y() - region.y();
                moved = false;
            }
        } else if (region.category() == null) {
            settings = null;
        } else if (left) {
            gh.modules.toggle(region.module(), minecraft);
        } else if (right) {
            settings = settings == region.module() ? null : region.module();
        } else if (event.button() == InputConstants.MOUSE_BUTTON_MIDDLE) {
            region.module().bind.reset();
        }
        return true;
    }

    private void edit(Region region, double x, boolean left) {
        double fraction = (x - region.x()) / region.width();
        switch (region.setting()) {
            case NumberSetting number -> number.setFraction(fraction);
            case BooleanSetting flag -> flag.set(!flag.get());
            case EnumSetting mode -> mode.cycle(left ? 1 : -1);
            case ColorSetting color -> color.set(color((float) fraction));
            case KeybindSetting key -> binding = region.module();
        }
    }

    private static int color(float fraction) {
        return Color.HSBtoRGB(Math.clamp(fraction, 0, 1), 0.82f, 1);
    }

    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (drag == null) return super.mouseDragged(event, dx, dy);
        if (drag.setting() != null) {
            edit(drag, event.x(), true);
        } else {
            int x = (int) Math.clamp(event.x() - dragX, 0, Math.max(0, width - drag.width()));
            int y = (int) Math.clamp(event.y() - dragY, 0, Math.max(0, height - drag.height() - 20));
            moved |= Math.abs(x - drag.x()) + Math.abs(y - drag.y()) > 2;
            if (moved) {
                String id = drag.hud() != null ? drag.hud() : drag.category().name();
                Placement old = gh.config.placements.get(id);
                gh.config.placements.put(id, new Placement(x, y, old != null && old.collapsed()));
            }
        }
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (drag == null) return super.mouseReleased(event);
        if (!moved && drag.setting() == null && drag.category() != null) {
            String id = drag.category().name();
            Placement old = gh.config.placements.get(id);
            gh.config.placements.put(id, new Placement(drag.x(), drag.y(), old == null || !old.collapsed()));
        }
        drag = null;
        return true;
    }

    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        Region region = at(x, y);
        if (region != null && region.category() != null && dy != 0) {
            scroll.merge(region.category(), dy > 0 ? -1 : 1, Integer::sum);
            return true;
        }
        return super.mouseScrolled(x, y, dx, dy);
    }
}




