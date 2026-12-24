package dev.playerutils.notify;

import dev.playerutils.config.ConfigManager;
import dev.playerutils.gui.Draw;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class NotificationManager {
    public static final int GREEN = 0x4ADE80;
    public static final int RED = 0xF87171;
    public static final int BLUE = 0x60A5FA;

    private static final long LIFETIME = 2500;
    private static final long FADE = 220;
    private static final int MAX = 4;

    private record Toast(String text, int accent, long created) {
    }

    private static final List<Toast> TOASTS = new ArrayList<>();

    private NotificationManager() {
    }

    public static void show(String key, int accent, Object... args) {
        if (!ConfigManager.get().notifications) return;
        if (TOASTS.size() >= MAX) TOASTS.removeFirst();
        TOASTS.add(new Toast(Component.translatable(key, args).getString(), accent, now()));
    }

    public static void clear() {
        TOASTS.clear();
    }

    private static long now() {
        return System.nanoTime() / 1_000_000L;
    }

    public static void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        if (TOASTS.isEmpty()) return;
        Minecraft client = Minecraft.getInstance();
        long now = now();
        int y = 8;
        for (Iterator<Toast> iterator = TOASTS.iterator(); iterator.hasNext(); ) {
            Toast toast = iterator.next();
            long age = now - toast.created;
            if (age >= LIFETIME) {
                iterator.remove();
                continue;
            }
            float visible = Math.min(1f, Math.min(age, LIFETIME - age) / (float) FADE);
            float eased = 1f - (1f - visible) * (1f - visible);
            int width = client.font.width(toast.text) + 22;
            int x = graphics.guiWidth() - Math.round((width + 8) * eased);
            Draw.rounded(graphics, x, y, width, 22, 6, Draw.alpha(0xF0181A20, eased));
            Draw.rounded(graphics, x + 6, y + 6, 3, 10, 1, Draw.alpha(0xFF000000 | toast.accent, eased));
            // Sehr kleine Alphawerte würde die Schrift deckend zeichnen.
            if (eased > 0.05f) {
                graphics.text(client.font, toast.text, x + 14, y + 7, Draw.alpha(0xFFE8EAF0, eased), false);
            }
            y += 26;
        }
    }
}
