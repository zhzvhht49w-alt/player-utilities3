package dev.playerutils.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.playerutils.PlayerUtilsClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    /** Ticks ohne weitere Änderung, bevor geschrieben wird (Slider erzeugen viele Änderungen). */
    private static final int SAVE_DELAY = 10;

    private static ModConfig config = new ModConfig();
    private static int countdown = -1;

    private ConfigManager() {
    }

    public static ModConfig get() {
        return config;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("playerutils.json");
    }

    public static void load() {
        Path file = path();
        if (!Files.exists(file)) {
            save();
            return;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
            if (loaded != null) {
                loaded.sanitize();
                config = loaded;
            }
        } catch (IOException | RuntimeException e) {
            PlayerUtilsClient.LOGGER.error("Config konnte nicht geladen werden, nutze Standardwerte", e);
            try {
                Files.move(file, file.resolveSibling("playerutils.json.broken"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException moveError) {
                PlayerUtilsClient.LOGGER.error("Defekte Config konnte nicht gesichert werden", moveError);
            }
        }
    }

    public static void markDirty() {
        countdown = SAVE_DELAY;
    }

    public static void tick() {
        if (countdown > 0 && --countdown == 0) save();
    }

    public static void saveIfDirty() {
        if (countdown >= 0) save();
    }

    private static void save() {
        countdown = -1;
        Path file = path();
        Path temp = file.resolveSibling("playerutils.json.tmp");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(temp, GSON.toJson(config), StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            PlayerUtilsClient.LOGGER.error("Config konnte nicht gespeichert werden", e);
        }
    }
}
