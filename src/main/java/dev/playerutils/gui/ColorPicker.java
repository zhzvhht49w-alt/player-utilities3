package dev.playerutils.gui;

import java.util.Locale;
import java.util.function.IntConsumer;

/** Modales HSV-Farbfenster mit Hex-Eingabe. */
final class ColorPicker {
    static final String HEX = "hex";
    private static final int WIDTH = 160;
    private static final int HEIGHT = 154;
    private static final int COLUMNS = 36;
    private static final int ROWS = 20;

    private final String title;
    private final IntConsumer setter;
    private final Runnable useDefault;
    private float hue;
    private float saturation;
    private float value;

    ColorPicker(Ui ui, String title, int initial, IntConsumer setter, Runnable useDefault) {
        this.title = title;
        this.setter = setter;
        this.useDefault = useDefault;
        read(initial);
        ui.inputs.put(HEX, hex(initial));
    }

    private void read(int rgb) {
        float[] hsv = Draw.toHsv(rgb);
        hue = hsv[0];
        saturation = hsv[1];
        value = hsv[2];
    }

    private static String hex(int rgb) {
        return String.format(Locale.ROOT, "%06X", rgb);
    }

    private void apply(Ui ui) {
        int rgb = Draw.hsv(Math.min(hue, 0.999f), saturation, value);
        ui.inputs.put(HEX, hex(rgb));
        setter.accept(rgb);
    }

    /** Wird nach jeder Eingabe im Hex-Feld aufgerufen. */
    void onHexChanged(String text) {
        if (text.length() != 6) return;
        try {
            int rgb = Integer.parseInt(text, 16);
            read(rgb);
            setter.accept(rgb);
        } catch (NumberFormatException ignored) {
            // Unvollständige Eingabe: alte Farbe behalten.
        }
    }

    void draw(Ui ui, int screenWidth, int screenHeight, Runnable close) {
        ui.modal();
        ui.graphics.fill(0, 0, screenWidth, screenHeight, 0x90000000);
        int x = (screenWidth - WIDTH) / 2;
        int y = (screenHeight - HEIGHT) / 2;
        Draw.rounded(ui.graphics, x, y, WIDTH, HEIGHT, 8, Ui.PANEL);
        ui.text(title, x + 8, y + 8, Ui.TEXT);

        int areaX = x + 8;
        int areaY = y + 22;
        int areaWidth = COLUMNS * 4;
        int areaHeight = ROWS * 3;
        for (int column = 0; column < COLUMNS; column++) {
            for (int row = 0; row < ROWS; row++) {
                int rgb = Draw.hsv(hue, column / (float) (COLUMNS - 1), 1 - row / (float) (ROWS - 1));
                ui.graphics.fill(areaX + column * 4, areaY + row * 3,
                        areaX + column * 4 + 4, areaY + row * 3 + 3, 0xFF000000 | rgb);
            }
        }
        int markX = areaX + Math.round(saturation * (areaWidth - 1));
        int markY = areaY + Math.round((1 - value) * (areaHeight - 1));
        Draw.rounded(ui.graphics, markX - 3, markY - 3, 7, 7, 3, 0xFFFFFFFF);
        Draw.rounded(ui.graphics, markX - 1, markY - 1, 3, 3, 1, 0xFF000000);
        ui.drag(areaX, areaY, areaWidth, areaHeight, (mx, my) -> {
            saturation = (float) Math.clamp((mx - areaX) / (areaWidth - 1), 0.0, 1.0);
            value = 1f - (float) Math.clamp((my - areaY) / (areaHeight - 1), 0.0, 1.0);
            apply(ui);
        });

        int hueY = areaY + areaHeight + 6;
        for (int column = 0; column < areaWidth; column++) {
            ui.graphics.fill(areaX + column, hueY, areaX + column + 1, hueY + 10,
                    0xFF000000 | Draw.hsv(column / (float) areaWidth, 1, 1));
        }
        int hueX = areaX + Math.round(hue * (areaWidth - 1));
        ui.graphics.fill(hueX - 1, hueY - 2, hueX + 2, hueY + 12, 0xFFFFFFFF);
        ui.drag(areaX, hueY - 2, areaWidth, 14, (mx, my) -> {
            hue = (float) Math.clamp((mx - areaX) / areaWidth, 0.0, 0.999);
            apply(ui);
        });

        int fieldY = hueY + 18;
        Draw.rounded(ui.graphics, areaX, fieldY, 16, 16, 4, 0xFF000000 | Draw.hsv(hue, saturation, value));
        ui.text("#", areaX + 22, fieldY + 4, Ui.MUTED);
        ui.textField(HEX, "RRGGBB", areaX + 30, fieldY, 60, current -> { });

        int buttonY = fieldY + 22;
        if (useDefault != null) {
            ui.button(Ui.tr("gui.playerutils.use_default"), areaX, buttonY, 88, 16, false, () -> {
                useDefault.run();
                close.run();
            });
        }
        ui.button(Ui.tr("gui.playerutils.done"), x + WIDTH - 56, buttonY, 48, 16, true, close);
    }
}
