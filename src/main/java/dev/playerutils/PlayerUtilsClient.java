package dev.playerutils;

import dev.playerutils.config.ConfigManager;
import dev.playerutils.feature.GlowManager;
import dev.playerutils.feature.InvseeManager;
import dev.playerutils.gui.MenuScreen;
import dev.playerutils.keybind.KeybindManager;
import dev.playerutils.notify.NotificationManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PlayerUtilsClient implements ClientModInitializer {
    public static final String MOD_ID = "playerutils";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitializeClient() {
        ConfigManager.load();
        KeybindManager.register();

        ClientTickEvents.END_CLIENT_TICK.register(PlayerUtilsClient::onTick);
        HudElementRegistry.addLast(id("notifications"), NotificationManager::extract);

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> resetSessionState());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            resetSessionState();
            ConfigManager.saveIfDirty();
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ConfigManager.saveIfDirty());
    }

    private static void resetSessionState() {
        NotificationManager.clear();
        InvseeManager.reset();
    }

    private static void onTick(Minecraft client) {
        ConfigManager.tick();

        // Klicks werden immer abgeholt, damit sie sich nicht für später aufstauen.
        boolean openMenu = drain(KeybindManager.menu());
        boolean toggleGlow = drain(KeybindManager.glow());
        boolean invsee = drain(KeybindManager.invsee());

        if (client.player == null || client.level == null || client.gui.screen() != null) return;

        if (openMenu) {
            client.gui.setScreen(new MenuScreen());
            return;
        }
        if (toggleGlow) GlowManager.toggle();
        if (invsee) InvseeManager.execute(client);
    }

    private static boolean drain(net.minecraft.client.KeyMapping mapping) {
        boolean clicked = false;
        while (mapping.consumeClick()) clicked = true;
        return clicked;
    }
}
