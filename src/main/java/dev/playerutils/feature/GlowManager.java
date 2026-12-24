package dev.playerutils.feature;

import dev.playerutils.config.ConfigManager;
import dev.playerutils.config.ModConfig;
import dev.playerutils.notify.NotificationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Entscheidet rein clientseitig, wer leuchtet. Am Entity selbst wird nichts verändert. */
public final class GlowManager {
    private GlowManager() {
    }

    public static void toggle() {
        ModConfig config = ConfigManager.get();
        config.glowEnabled = !config.glowEnabled;
        ConfigManager.markDirty();
        NotificationManager.show(
                config.glowEnabled ? "notify.playerutils.glow_on" : "notify.playerutils.glow_off",
                config.glowEnabled ? NotificationManager.GREEN : NotificationManager.RED);
    }

    public static boolean shouldGlow(Entity entity) {
        ModConfig config = ConfigManager.get();
        if (!config.glowEnabled || !(entity instanceof Player player)) return false;
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || entity == client.player) return false;
        return config.isGlowing(player.getGameProfile().name());
    }

    /**
     * Outline-Farbe (ARGB) oder 0, wenn die Vanilla-Farbe bleiben muss.
     * Serverseitiges Glowing und die Zuschauer-Hervorhebung werden nie überschrieben.
     */
    public static int overrideColor(Entity entity) {
        if (!shouldGlow(entity) || entity.isCurrentlyGlowing()) return 0;
        Minecraft client = Minecraft.getInstance();
        if (client.player.isSpectator() && client.options.keySpectatorOutlines.isDown()) return 0;
        return 0xFF000000 | ConfigManager.get().colorFor(((Player) entity).getGameProfile().name());
    }

    /** Gewünschte Dicke (1 = Vanilla). */
    public static int thickness() {
        ModConfig config = ConfigManager.get();
        return config.glowEnabled ? config.outlineThickness : 1;
    }
}
