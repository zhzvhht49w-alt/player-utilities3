package dev.playerutils.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.playerutils.config.ConfigManager;
import dev.playerutils.config.ModConfig;
import dev.playerutils.keybind.KeybindManager;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class MenuScreen extends Screen {
    private enum Page {
        GLOW("gui.playerutils.glow"),
        INVSEE("gui.playerutils.invsee"),
        KEYS("gui.playerutils.keys");

        final String key;

        Page(String key) {
            this.key = key;
        }
    }

    private static final String NAME_FIELD = "name";
    private static Page page = Page.GLOW;

    private final Ui ui = new Ui();
    private ColorPicker picker;
    private KeyMapping capturing;
    private float scroll;
    private float maxScroll;

    public MenuScreen() {
        super(Component.literal("Player Utilities"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        ConfigManager.saveIfDirty();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x80000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        ui.begin(graphics, font, mouseX, mouseY);

        int panelWidth = Math.min(420, width - 12);
        int panelHeight = Math.min(260, height - 12);
        int x = (width - panelWidth) / 2;
        int y = (height - panelHeight) / 2 + Math.round((1 - ui.animate("open", 1f)) * 12);
        int sidebar = 92;

        Draw.rounded(graphics, x, y, panelWidth, panelHeight, 10, Ui.PANEL);
        Draw.rounded(graphics, x + 4, y + 4, sidebar, panelHeight - 8, 8, Ui.SIDEBAR);
        ui.text("Player Utils", x + 14, y + 14, Ui.TEXT);

        int tabY = y + 32;
        for (Page candidate : Page.values()) {
            float selected = ui.animate("tab" + candidate, candidate == page ? 1f : 0f);
            boolean hover = ui.hovered(x + 8, tabY, sidebar - 8, 20);
            int base = hover ? Ui.CARD_HOVER : Ui.SIDEBAR;
            Draw.rounded(graphics, x + 8, tabY, sidebar - 8, 20, 5, Draw.mix(base, Ui.ACCENT, selected));
            ui.text(Ui.tr(candidate.key), x + 14, tabY + 6, Ui.TEXT);
            ui.click(x + 8, tabY, sidebar - 8, 20, () -> {
                page = candidate;
                scroll = 0;
                capturing = null;
            });
            tabY += 24;
        }

        int contentX = x + sidebar + 12;
        int contentWidth = panelWidth - sidebar - 20;
        ui.text(Ui.tr(page.key), contentX, y + 12, Ui.TEXT);

        int top = y + 26;
        int bottom = y + panelHeight - 8;
        scroll = Math.clamp(scroll, 0, maxScroll);
        int start = top - Math.round(scroll);
        ui.clip(contentX, top, contentX + contentWidth, bottom);
        int end = switch (page) {
            case GLOW -> glowPage(contentX, start, contentWidth);
            case INVSEE -> invseePage(contentX, start, contentWidth);
            case KEYS -> keyPage(contentX, start, contentWidth);
        };
        ui.unclip();

        int contentHeight = end - start;
        maxScroll = Math.max(0, contentHeight - (bottom - top));
        if (maxScroll > 0) {
            int view = bottom - top;
            int bar = Math.max(16, view * view / contentHeight);
            int barY = top + Math.round((view - bar) * (scroll / maxScroll));
            Draw.rounded(graphics, x + panelWidth - 6, barY, 3, bar, 1, Ui.CONTROL);
        }

        if (picker != null) picker.draw(ui, width, height, () -> picker = null);
    }

    private int glowPage(int x, int y, int w) {
        ModConfig config = ConfigManager.get();
        ui.toggleRow("glow", Ui.tr("gui.playerutils.enabled"), x, y, w, config.glowEnabled, () -> {
            config.glowEnabled = !config.glowEnabled;
            ConfigManager.markDirty();
        });
        y += 24;

        ui.card(x, y, w, 22);
        ui.text(Ui.tr("gui.playerutils.mode"), x + 8, y + 7, Ui.TEXT);
        int half = 74;
        ui.button(Ui.tr("gui.playerutils.mode_all"), x + w - 2 * half - 8, y + 3, half, 16,
                config.glowMode == ModConfig.GlowMode.ALL, () -> setMode(ModConfig.GlowMode.ALL));
        ui.button(Ui.tr("gui.playerutils.mode_individual"), x + w - half - 4, y + 3, half, 16,
                config.glowMode == ModConfig.GlowMode.INDIVIDUAL, () -> setMode(ModConfig.GlowMode.INDIVIDUAL));
        y += 26;

        ui.card(x, y, w, 20);
        ui.text(Ui.tr("gui.playerutils.default_color"), x + 8, y + 6, Ui.TEXT);
        swatch(x + w - 32, y + 4, 24, config.defaultColor, () -> picker = new ColorPicker(ui,
                Ui.tr("gui.playerutils.default_color"), config.defaultColor, rgb -> {
            config.defaultColor = rgb;
            ConfigManager.markDirty();
        }, null));
        y += 24;

        ui.slider(Ui.tr("gui.playerutils.thickness"), x, y, w, config.outlineThickness, 1, 5, 1, value -> {
            config.outlineThickness = value;
            ConfigManager.markDirty();
        });
        y += 36;

        ui.textField(NAME_FIELD, Ui.tr("gui.playerutils.add_hint"), x, y, w - 68, current -> { });
        ui.button(Ui.tr("gui.playerutils.add"), x + w - 64, y, 64, 16, false, this::addTypedName);
        y += 24;

        ui.text(Ui.tr("gui.playerutils.players"), x + 2, y, Ui.MUTED);
        y += 12;

        List<Row> rows = rows(config);
        if (rows.isEmpty()) {
            ui.text(Ui.tr("gui.playerutils.no_players"), x + 2, y + 2, Ui.MUTED);
            return y + 14;
        }
        for (Row row : rows) {
            playerRow(config, row, x, y, w);
            y += 22;
        }
        return y;
    }

    private record Row(String name, int distance) {
    }

    /** Geladene Spieler (nach Entfernung), danach gespeicherte, die gerade nicht geladen sind. */
    private List<Row> rows(ModConfig config) {
        Map<String, Row> rows = new LinkedHashMap<>();
        if (minecraft.level != null && minecraft.player != null) {
            List<Player> loaded = new ArrayList<>(minecraft.level.players());
            loaded.sort((a, b) -> Double.compare(minecraft.player.distanceToSqr(a), minecraft.player.distanceToSqr(b)));
            for (Player player : loaded) {
                String name = player.getGameProfile().name();
                if (player == minecraft.player || !ModConfig.isValidName(name)) continue;
                int distance = Math.round(minecraft.player.distanceTo(player));
                rows.put(name.toLowerCase(Locale.ROOT), new Row(name, distance));
            }
        }
        config.players.forEach((key, entry) -> rows.putIfAbsent(key, new Row(entry.name, -1)));
        return new ArrayList<>(rows.values());
    }

    private void playerRow(ModConfig config, Row row, int x, int y, int w) {
        ModConfig.PlayerEntry entry = config.entry(row.name);
        ui.card(x, y, w, 20);
        ui.text(row.name, x + 8, y + 6, Ui.TEXT);
        String info = row.distance < 0 ? Ui.tr("gui.playerutils.not_loaded") : row.distance + " m";
        int infoX = x + w - 74 - font.width(info);
        if (infoX > x + 14 + font.width(row.name)) ui.text(info, infoX, y + 6, Ui.MUTED);

        swatch(x + w - 68, y + 4, 14, config.colorFor(row.name), () -> picker = new ColorPicker(ui,
                row.name, config.colorFor(row.name), rgb -> {
            config.getOrCreate(row.name).color = rgb;
            ConfigManager.markDirty();
        }, () -> {
            ModConfig.PlayerEntry current = config.entry(row.name);
            if (current != null) current.color = null;
            ConfigManager.markDirty();
        }));

        ui.toggle("p:" + row.name, x + w - 48, y + 4, config.isGlowing(row.name), () -> {
            boolean next = !config.isGlowing(row.name);
            config.getOrCreate(row.name).enabled = next;
            ConfigManager.markDirty();
        });

        if (entry != null) {
            ui.button("x", x + w - 18, y + 3, 14, 14, false, () -> {
                config.remove(row.name);
                ConfigManager.markDirty();
            });
        }
    }

    private void swatch(int x, int y, int width, int rgb, Runnable action) {
        Draw.rounded(ui.graphics, x, y, width, 12, 3, 0xFF000000 | rgb);
        ui.click(x, y, width, 12, action);
    }

    private void setMode(ModConfig.GlowMode mode) {
        ConfigManager.get().glowMode = mode;
        ConfigManager.markDirty();
    }

    private void addTypedName() {
        String name = ui.inputs.getOrDefault(NAME_FIELD, "");
        if (!ModConfig.isValidName(name)) return;
        ConfigManager.get().getOrCreate(name).enabled = true;
        ConfigManager.markDirty();
        ui.inputs.put(NAME_FIELD, "");
    }

    private int invseePage(int x, int y, int w) {
        ModConfig config = ConfigManager.get();
        ui.toggleRow("invsee", Ui.tr("gui.playerutils.enabled"), x, y, w, config.invseeEnabled, () -> {
            config.invseeEnabled = !config.invseeEnabled;
            ConfigManager.markDirty();
        });
        y += 24;
        ui.toggleRow("look", Ui.tr("gui.playerutils.look_only"), x, y, w, config.invseeLookOnly, () -> {
            config.invseeLookOnly = !config.invseeLookOnly;
            ConfigManager.markDirty();
        });
        y += 24;
        ui.slider(Ui.tr("gui.playerutils.range"), x, y, w, config.invseeRange, 2, 64, 1, value -> {
            config.invseeRange = value;
            ConfigManager.markDirty();
        });
        y += 34;
        ui.slider(Ui.tr("gui.playerutils.cooldown"), x, y, w, config.invseeCooldownMs, 0, 5000, 100, value -> {
            config.invseeCooldownMs = value;
            ConfigManager.markDirty();
        });
        y += 36;
        keyRow(KeybindManager.invsee(), x, y, w);
        y += 28;
        ui.text(Ui.tr("gui.playerutils.permission_note"), x + 2, y, Ui.MUTED);
        return y + 12;
    }

    private int keyPage(int x, int y, int w) {
        ModConfig config = ConfigManager.get();
        for (KeyMapping mapping : KeybindManager.all()) {
            keyRow(mapping, x, y, w);
            y += 24;
        }
        ui.text(Ui.tr("gui.playerutils.key_help"), x + 2, y + 2, Ui.MUTED);
        y += 18;
        ui.toggleRow("notifications", Ui.tr("gui.playerutils.notifications"), x, y, w, config.notifications, () -> {
            config.notifications = !config.notifications;
            ConfigManager.markDirty();
        });
        return y + 22;
    }

    private void keyRow(KeyMapping mapping, int x, int y, int w) {
        ui.card(x, y, w, 20);
        ui.text(Ui.tr(mapping.getName()), x + 8, y + 6, Ui.TEXT);
        String label = capturing == mapping
                ? Ui.tr("gui.playerutils.press_key")
                : mapping.getTranslatedKeyMessage().getString();
        ui.button(label, x + w - 154, y + 3, 82, 14, capturing == mapping, () -> capturing = mapping);
        ui.button(Ui.tr("gui.playerutils.reset"), x + w - 68, y + 3, 64, 14, false, () -> {
            capturing = null;
            KeybindManager.bind(mapping, mapping.getDefaultKey());
        });
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (capturing != null) {
            KeybindManager.bind(capturing, InputConstants.Type.MOUSE.getOrCreate(event.button()));
            capturing = null;
            return true;
        }
        return event.button() == 0 && ui.mouseDown(event.x(), event.y());
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        return ui.mouseDrag(event.x(), event.y());
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        ui.mouseUp();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (picker == null) scroll = Math.clamp(scroll - (float) vertical * 18, 0, maxScroll);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();

        if (capturing != null) {
            if (key == InputConstants.KEY_DELETE) {
                // Die Menütaste bleibt immer belegt, sonst wäre das Menü nicht mehr erreichbar.
                if (capturing != KeybindManager.menu()) KeybindManager.bind(capturing, InputConstants.UNKNOWN);
            } else if (key != InputConstants.KEY_ESCAPE) {
                KeybindManager.bind(capturing, InputConstants.getKey(event));
            }
            capturing = null;
            return true;
        }

        if (!ui.focused.isEmpty()) {
            if (key == InputConstants.KEY_ESCAPE) {
                ui.focused = "";
            } else if (key == InputConstants.KEY_BACKSPACE) {
                String value = ui.inputs.getOrDefault(ui.focused, "");
                if (!value.isEmpty()) setInput(value.substring(0, value.length() - 1));
            } else if (key == InputConstants.KEY_RETURN) {
                if (ui.focused.equals(NAME_FIELD)) addTypedName();
                else ui.focused = "";
            }
            // Tippen (z. B. Shift für Großbuchstaben) darf das Menü nicht schließen.
            return true;
        }

        if (KeybindManager.menu().matches(event)) {
            onClose();
            return true;
        }
        if (key == InputConstants.KEY_ESCAPE && picker != null) {
            picker = null;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (ui.focused.isEmpty()) return false;
        int c = event.codepoint();
        String value = ui.inputs.getOrDefault(ui.focused, "");
        if (ui.focused.equals(ColorPicker.HEX)) {
            if (Character.digit(c, 16) >= 0 && value.length() < 6) setInput(value + Character.toString(c).toUpperCase(Locale.ROOT));
        } else if (value.length() < 17 && (c == '_' || c == '.' || c == '*' || c < 128 && Character.isLetterOrDigit(c))) {
            setInput(value + Character.toString(c));
        }
        return true;
    }

    private void setInput(String value) {
        ui.inputs.put(ui.focused, value);
        if (ui.focused.equals(ColorPicker.HEX) && picker != null) picker.onHexChanged(value);
    }
}
