package dev.playerutils.keybind;

import com.mojang.blaze3d.platform.InputConstants;
import dev.playerutils.PlayerUtilsClient;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.util.List;

/** Die Tasten sind normale Minecraft-KeyMappings (auch unter Optionen → Steuerung änderbar). */
public final class KeybindManager {
    private static KeyMapping menu;
    private static KeyMapping glow;
    private static KeyMapping invsee;

    private KeybindManager() {
    }

    public static void register() {
        KeyMapping.Category category = KeyMapping.Category.register(PlayerUtilsClient.id("main"));
        menu = create("key.playerutils.menu", InputConstants.KEY_RSHIFT, category);
        glow = create("key.playerutils.glow", InputConstants.KEY_G, category);
        invsee = create("key.playerutils.invsee", InputConstants.KEY_V, category);
    }

    private static KeyMapping create(String name, int key, KeyMapping.Category category) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(name, InputConstants.Type.KEYSYM, key, category));
    }

    public static KeyMapping menu() { return menu; }

    public static KeyMapping glow() { return glow; }

    public static KeyMapping invsee() { return invsee; }

    public static List<KeyMapping> all() {
        return List.of(menu, glow, invsee);
    }

    /** Ändert die Belegung und speichert sie in options.txt. */
    public static void bind(KeyMapping mapping, InputConstants.Key key) {
        mapping.setKey(key);
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
    }
}
