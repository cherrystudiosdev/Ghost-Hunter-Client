package dev.ghosthunter.client.util;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ghosthunter.client.core.Setting.KeybindSetting;
import java.util.Locale;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.sdl.SDLScancode;

public final class Keys {
    private Keys() { }

    public static InputConstants.Key resolve(String token) {
        if (token == null || token.isBlank() || token.length() > 80) return InputConstants.UNKNOWN;
        String name = token.toLowerCase(Locale.ROOT);
        if (name.equals("none") || name.equals(KeybindSetting.UNBOUND)) return InputConstants.UNKNOWN;
        if (!name.startsWith("key.")) name = "key.keyboard." + name;
        boolean keyboard = name.startsWith("key.keyboard.");
        if (!keyboard && !name.startsWith("key.mouse.")) return InputConstants.UNKNOWN;
        String suffix = name.substring(keyboard ? 13 : 10);
        if (!suffix.matches("[a-z0-9.]+")) return InputConstants.UNKNOWN;
        try {
            if (suffix.matches("[0-9]{2,}")) {
                int number = Integer.parseInt(suffix);
                if (!keyboard || number >= SDLScancode.SDL_SCANCODE_COUNT) return InputConstants.UNKNOWN;
            }
            return InputConstants.getKey(name);
        } catch (IllegalArgumentException invalid) {
            return InputConstants.UNKNOWN;
        }
    }

    public static boolean down(KeyMapping mapping) {
        InputConstants.Key key = KeyMappingHelper.getBoundKeyOf(mapping);
        return key.getType() == InputConstants.Type.KEYBOARD
                && key.getValue() > 0 && key.getValue() < SDLScancode.SDL_SCANCODE_COUNT
                && InputConstants.isKeyDown(key.getValue());
    }
}
