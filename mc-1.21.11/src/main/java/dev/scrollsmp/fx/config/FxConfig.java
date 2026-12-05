package dev.scrollsmp.fx.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FxConfig {
    private static final Logger LOG = LoggerFactory.getLogger("scrollsfx");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public enum Quality { LOW, MEDIUM, HIGH, ULTRA }

    public int configVersion = 1;
    public boolean enabled = true;
    public Quality quality = Quality.HIGH;
    public int cameraShake = 100;
    public boolean bloom = true;
    public int bloomStrength = 70;
    public boolean colourGrading = true;
    public boolean chromaticAberration = true;

    private transient Path file;

    public static FxConfig load(Path file) {
        FxConfig config = null;
        if (Files.isRegularFile(file)) {
            try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                config = GSON.fromJson(in, FxConfig.class);
            } catch (IOException | JsonParseException broken) {
                LOG.warn("Scrolls SMP FX: {} could not be read ({}); keeping it as .broken and using defaults",
                        file.getFileName(), broken.getMessage());
                try {
                    Files.move(file, file.resolveSibling(file.getFileName() + ".broken"),
                            StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException ignored) {
                }
            }
        }
        if (config == null) {
            config = new FxConfig();
        }
        config.file = file;
        config.clamp();
        config.save();
        return config;
    }

    public void save() {
        if (file == null) {
            return;
        }
        clamp();
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            try (Writer out = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                GSON.toJson(this, out);
            }
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException notHere) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException failed) {
            LOG.warn("Scrolls SMP FX: settings could not be saved to {}: {}", file, failed.getMessage());
        }
    }

    public float cameraShakeScale() {
        return cameraShake / 100f;
    }

    public float bloomScale() {
        return bloom ? bloomStrength / 100f : 0f;
    }

    void clamp() {
        if (quality == null) {
            quality = Quality.HIGH;
        }
        cameraShake = Math.max(0, Math.min(100, cameraShake));
        bloomStrength = Math.max(0, Math.min(100, bloomStrength));
    }
}
