package dev.playerutils.config;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** Reines Datenobjekt, wird 1:1 als JSON gespeichert. */
public final class ModConfig {
    public enum GlowMode { ALL, INDIVIDUAL }

    /** Java-Namen plus die üblichen Bedrock-Präfixe "." und "*". Verhindert Befehls-Injection. */
    private static final Pattern NAME = Pattern.compile("[.*]?[A-Za-z0-9_]{1,16}");

    public static final class PlayerEntry {
        public String name;
        public boolean enabled = true;
        /** null = globale Standardfarbe verwenden. */
        public Integer color;

        public PlayerEntry(String name) {
            this.name = name;
        }
    }

    public boolean glowEnabled = false;
    public GlowMode glowMode = GlowMode.ALL;
    public int defaultColor = 0x55FFFF;
    public int outlineThickness = 1;
    public Map<String, PlayerEntry> players = new LinkedHashMap<>();

    public boolean invseeEnabled = true;
    public int invseeRange = 8;
    public boolean invseeLookOnly = false;
    public int invseeCooldownMs = 1000;

    public boolean notifications = true;

    public static boolean isValidName(String name) {
        return name != null && NAME.matcher(name).matches();
    }

    public PlayerEntry entry(String name) {
        return players.get(name.toLowerCase(Locale.ROOT));
    }

    public PlayerEntry getOrCreate(String name) {
        return players.computeIfAbsent(name.toLowerCase(Locale.ROOT), key -> {
            PlayerEntry entry = new PlayerEntry(name);
            // Nur eine Farbe zu wählen darf den Glow-Zustand nicht ändern.
            entry.enabled = glowMode == GlowMode.ALL;
            return entry;
        });
    }

    public void remove(String name) {
        players.remove(name.toLowerCase(Locale.ROOT));
    }

    /** Individuelle Einstellungen haben Vorrang vor den globalen. */
    public boolean isGlowing(String name) {
        PlayerEntry entry = entry(name);
        if (entry != null) return entry.enabled;
        return glowMode == GlowMode.ALL;
    }

    public int colorFor(String name) {
        PlayerEntry entry = entry(name);
        return entry != null && entry.color != null ? entry.color : defaultColor;
    }

    /** Repariert von Hand bearbeitete oder unvollständige Dateien. */
    void sanitize() {
        if (glowMode == null) glowMode = GlowMode.ALL;
        defaultColor &= 0xFFFFFF;
        outlineThickness = Math.clamp(outlineThickness, 1, 5);
        invseeRange = Math.clamp(invseeRange, 2, 64);
        invseeCooldownMs = Math.clamp(invseeCooldownMs, 0, 5000);

        Map<String, PlayerEntry> clean = new LinkedHashMap<>();
        if (players != null) {
            for (PlayerEntry entry : players.values()) {
                if (entry == null || !isValidName(entry.name)) continue;
                if (entry.color != null) entry.color &= 0xFFFFFF;
                clean.put(entry.name.toLowerCase(Locale.ROOT), entry);
            }
        }
        players = clean;
    }
}
