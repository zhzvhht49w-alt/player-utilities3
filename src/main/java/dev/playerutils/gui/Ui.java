package dev.playerutils.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Kleines Immediate-Mode-Toolkit: Jeder Frame zeichnet die Elemente neu und registriert
 * dabei ihre Klickflächen. So können Darstellung und Klickbereiche nie auseinanderlaufen.
 */
final class Ui {
    static final int PANEL = 0xFA13151A;
    static final int SIDEBAR = 0xFF181B22;
    static final int CARD = 0xFF1E222B;
    static final int CARD_HOVER = 0xFF262B36;
    static final int CONTROL = 0xFF303644;
    static final int ACCENT = 0xFF6366F1;
    static final int TEXT = 0xFFE8EAF0;
    static final int MUTED = 0xFF8B92A5;

    private record Area(int x1, int y1, int x2, int y2, BiConsumer<Double, Double> action, boolean draggable) {
        boolean contains(double x, double y) {
            return x >= x1 && x < x2 && y >= y1 && y < y2;
        }
    }

    GuiGraphicsExtractor graphics;
    Font font;
    int mouseX;
    int mouseY;

    private final List<Area> areas = new ArrayList<>();
    private final Map<String, Float> animations = new HashMap<>();
    private Area dragging;
    private float frameSeconds;
    private long lastFrame;
    private int clipTop = Integer.MIN_VALUE;
    private int clipBottom = Integer.MAX_VALUE;

    String focused = "";
    final Map<String, String> inputs = new HashMap<>();

    void begin(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
        this.graphics = graphics;
        this.font = font;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        areas.clear();
        long now = System.nanoTime();
        frameSeconds = lastFrame == 0 ? 0 : Math.min(0.1f, (now - lastFrame) / 1_000_000_000f);
        lastFrame = now;
    }

    /** Weiche Annäherung an den Zielwert, unabhängig von der Bildrate. */
    float animate(String id, float target) {
        float current = animations.getOrDefault(id, id.equals("open") ? 0f : target);
        current += (target - current) * (1f - (float) Math.exp(-18f * frameSeconds));
        animations.put(id, current);
        return current;
    }

    static String tr(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    void clip(int x1, int y1, int x2, int y2) {
        graphics.enableScissor(x1, y1, x2, y2);
        clipTop = y1;
        clipBottom = y2;
    }

    void unclip() {
        graphics.disableScissor();
        clipTop = Integer.MIN_VALUE;
        clipBottom = Integer.MAX_VALUE;
    }

    boolean hovered(int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height
                && mouseY >= clipTop && mouseY < clipBottom;
    }

    private void area(int x, int y, int width, int height, BiConsumer<Double, Double> action, boolean draggable) {
        int top = Math.max(y, clipTop);
        int bottom = Math.min(y + height, clipBottom);
        if (bottom > top) areas.add(new Area(x, top, x + width, bottom, action, draggable));
    }

    void click(int x, int y, int width, int height, Runnable action) {
        area(x, y, width, height, (mx, my) -> action.run(), false);
    }

    void drag(int x, int y, int width, int height, BiConsumer<Double, Double> action) {
        area(x, y, width, height, action, true);
    }

    /** Verwirft alle bisherigen Klickflächen (für modale Fenster). */
    void modal() {
        areas.clear();
    }

    boolean mouseDown(double x, double y) {
        focused = "";
        // Zuletzt gezeichnet liegt oben.
        for (int i = areas.size() - 1; i >= 0; i--) {
            Area area = areas.get(i);
            if (area.contains(x, y)) {
                if (area.draggable) dragging = area;
                area.action.accept(x, y);
                return true;
            }
        }
        return false;
    }

    boolean mouseDrag(double x, double y) {
        if (dragging == null) return false;
        dragging.action.accept(x, y);
        return true;
    }

    void mouseUp() {
        dragging = null;
    }

    void text(String value, int x, int y, int color) {
        graphics.text(font, value, x, y, color, false);
    }

    void centered(String value, int x, int y, int width, int color) {
        text(value, x + (width - font.width(value)) / 2, y, color);
    }

    void button(String label, int x, int y, int width, int height, boolean active, Runnable action) {
        int color = active ? ACCENT : hovered(x, y, width, height) ? 0xFF3C4354 : CONTROL;
        Draw.rounded(graphics, x, y, width, height, 4, color);
        centered(label, x, y + (height - 8) / 2, width, TEXT);
        click(x, y, width, height, action);
    }

    /** Schalter, 24 x 12. */
    void toggle(String id, int x, int y, boolean on, Runnable action) {
        float t = animate(id, on ? 1f : 0f);
        Draw.rounded(graphics, x, y, 24, 12, 6, Draw.mix(CONTROL, ACCENT, t));
        Draw.rounded(graphics, x + 2 + Math.round(12 * t), y + 2, 8, 8, 4, 0xFFFFFFFF);
        click(x - 2, y - 3, 28, 18, action);
    }

    void card(int x, int y, int width, int height) {
        Draw.rounded(graphics, x, y, width, height, 5, hovered(x, y, width, height) ? CARD_HOVER : CARD);
    }

    void toggleRow(String id, String label, int x, int y, int width, boolean on, Runnable action) {
        card(x, y, width, 20);
        text(label, x + 8, y + 6, TEXT);
        toggle(id, x + width - 32, y + 4, on, action);
    }

    void slider(String label, int x, int y, int width, int value, int min, int max, int step, IntConsumer setter) {
        card(x, y, width, 30);
        text(label, x + 8, y + 5, TEXT);
        String shown = Integer.toString(value);
        text(shown, x + width - 8 - font.width(shown), y + 5, MUTED);
        int trackX = x + 10;
        int trackWidth = width - 20;
        float fraction = (value - min) / (float) (max - min);
        Draw.rounded(graphics, trackX, y + 20, trackWidth, 4, 2, CONTROL);
        Draw.rounded(graphics, trackX, y + 20, Math.round(trackWidth * fraction), 4, 2, ACCENT);
        Draw.rounded(graphics, trackX + Math.round(trackWidth * fraction) - 4, y + 18, 8, 8, 4, 0xFFFFFFFF);
        drag(trackX - 4, y + 15, trackWidth + 8, 14, (mx, my) -> {
            double t = Math.clamp((mx - trackX) / trackWidth, 0.0, 1.0);
            int raw = (int) Math.round(min + t * (max - min));
            setter.accept(Math.clamp(Math.round(raw / (float) step) * step, min, max));
        });
    }

    void textField(String id, String hint, int x, int y, int width, Consumer<String> onFocus) {
        boolean active = focused.equals(id);
        String value = inputs.getOrDefault(id, "");
        Draw.rounded(graphics, x, y, width, 16, 4, active ? ACCENT : CONTROL);
        Draw.rounded(graphics, x + 1, y + 1, width - 2, 14, 3, 0xFF101217);
        boolean cursor = active && System.currentTimeMillis() / 500 % 2 == 0;
        if (value.isEmpty() && !active) text(hint, x + 5, y + 4, MUTED);
        else text(value + (cursor ? "_" : ""), x + 5, y + 4, TEXT);
        click(x, y, width, 16, () -> {
            focused = id;
            onFocus.accept(value);
        });
    }
}
