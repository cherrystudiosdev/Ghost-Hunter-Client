package dev.ghosthunter.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ghosthunter.client.GhostHunterClientClient;
import dev.ghosthunter.client.config.ConfigStore;
import dev.ghosthunter.client.config.Friends;
import dev.ghosthunter.client.core.Module;
import dev.ghosthunter.client.util.CommandLine;
import dev.ghosthunter.client.util.Keys;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public final class Terminal extends Screen {
    private static final String HELP = ".toggle <module> | .bind <module> <key|none> | "
            + ".friend <add|remove|list> [name] | .config <save|load> [profile] | .help";
    private final Deque<String> lines = new ArrayDeque<>();
    private EditBox input;

    public Terminal() {
        super(Component.literal("Ghost Hunter Terminal"));
        lines.add("Enter .help to see local commands.");
    }

    @Override protected void init() {
        input = addRenderableWidget(new EditBox(font, 12, height - 28, width - 24, 16, getTitle()));
        input.setMaxLength(CommandLine.MAX_LENGTH);
        input.setValue(".");
        setInitialFocus(input);
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER) {
            if (lines.size() >= 32) lines.removeFirst();
            lines.addLast(execute(input.getValue(), minecraft));
            input.setValue(".");
            return true;
        }
        return super.keyPressed(event);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int x, int y, float delta) {
        g.fill(8, 8, width - 8, height - 8, 0xe51f2326);
        g.text(font, getTitle(), 12, 13, 0xffffffff);
        int lineY = height - 41;
        for (String line : lines.reversed()) {
            var wrapped = font.split(Component.literal(line), width - 24);
            for (var text : wrapped.reversed()) {
                if (lineY < 26) break;
                g.text(font, text, 12, lineY, 0xffe6e7ff);
                lineY -= 11;
            }
            if (lineY < 26) break;
        }
        super.extractRenderState(g, x, y, delta);
    }

    public static String execute(String input, Minecraft client) {
        CommandLine command = CommandLine.parse(input);
        if (command == null) return "Invalid command. Enter .help.";
        List<String> args = command.args();
        var gh = GhostHunterClientClient.instance();
        return switch (command.name()) {
            case "help" -> HELP;
            case "toggle", "bind" -> {
                boolean binding = command.name().equals("bind");
                if (args.size() != (binding ? 2 : 1)) yield HELP;
                Module module = gh.modules.find(args.getFirst());
                if (module == null) yield "Unknown module " + args.getFirst();
                if (binding) {
                    var key = Keys.resolve(args.get(1));
                    if (key.equals(InputConstants.UNKNOWN) && !args.get(1).equalsIgnoreCase("none")) {
                        yield "Unknown key " + args.get(1);
                    }
                    module.bind.set(key.getName());
                } else {
                    gh.modules.toggle(module, client);
                }
                gh.save();
                yield binding ? module.name + " bind " + module.bind.get()
                        : module.name + (module.enabled() ? " enabled" : " disabled");
            }
            case "friend" -> {
                if (args.size() == 1 && args.getFirst().equals("list")) {
                    yield "Friends " + String.join(", ", gh.config.friends.names());
                }
                if (args.size() != 2 || !Friends.valid(args.get(1))) yield HELP;
                boolean changed = switch (args.getFirst()) {
                    case "add" -> gh.config.friends.add(args.get(1));
                    case "remove" -> gh.config.friends.remove(args.get(1));
                    default -> false;
                };
                if (changed) gh.save();
                yield changed ? "Updated friend " + args.get(1) : "Friend list unchanged";
            }
            case "config" -> {
                if (args.isEmpty() || args.size() > 2) yield HELP;
                String profile = args.size() == 2 ? args.get(1) : "default";
                if (!ConfigStore.validProfile(profile)) yield "Invalid profile name";
                boolean success = switch (args.getFirst()) {
                    case "save" -> gh.config.save(profile);
                    case "load" -> gh.config.load(profile, client);
                    default -> false;
                };
                if (success && args.getFirst().equals("load")) gh.save();
                yield success ? "Profile " + profile + " " + args.getFirst() + " complete"
                        : "Profile " + profile + " " + args.getFirst() + " failed";
            }
            default -> HELP;
        };
    }
}
