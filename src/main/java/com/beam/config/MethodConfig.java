package com.beam.config;

import com.beam.BeamMod;
import com.beam.chat.MethodManager;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Properties;

/** Persists the user's message sequence under config/beam-mod/methods.properties. */
public final class MethodConfig {
    private static final Path CONFIG_FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("beam-mod")
            .resolve("methods.properties");

    private MethodConfig() {}

    public static void load() {
        Properties properties = new Properties();
        if (Files.isRegularFile(CONFIG_FILE)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_FILE, StandardCharsets.UTF_8)) {
                properties.load(reader);
            } catch (IOException exception) {
                BeamMod.LOGGER.error("Could not read Beam method config", exception);
            }
        }

        long defaultGap = parseTicks(properties.getProperty("defaultGapTicks"), MethodManager.DEFAULT_GAP_TICKS);
        int count = (int) parseTicks(properties.getProperty("message.count"), 0);
        List<MethodManager.MethodEntry> entries = new ArrayList<>();
        for (int i = 0; i < Math.min(count, MethodManager.MAX_METHODS); i++) {
            String encoded = properties.getProperty("message." + i + ".text");
            if (encoded == null) continue;
            try {
                String message = new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
                long gap = parseTicks(properties.getProperty("message." + i + ".gapTicks"), defaultGap);
                if (!message.isBlank() && message.length() <= MethodManager.MAX_MESSAGE_LENGTH
                        && gap >= 1 && gap <= MethodManager.MAX_DELAY_TICKS) {
                    entries.add(new MethodManager.MethodEntry(message, gap));
                }
            } catch (IllegalArgumentException exception) {
                BeamMod.LOGGER.warn("Ignoring invalid message {} in Beam method config", i + 1);
            }
        }
        MethodManager.loadConfiguration(entries, defaultGap);
    }

    public static void save(List<MethodManager.MethodEntry> entries, long defaultGap) {
        Properties properties = new Properties();
        properties.setProperty("defaultGapTicks", Long.toString(defaultGap));
        properties.setProperty("message.count", Integer.toString(entries.size()));
        for (int i = 0; i < entries.size(); i++) {
            MethodManager.MethodEntry entry = entries.get(i);
            String encoded = Base64.getEncoder().encodeToString(entry.message().getBytes(StandardCharsets.UTF_8));
            properties.setProperty("message." + i + ".text", encoded);
            properties.setProperty("message." + i + ".gapTicks", Long.toString(entry.gapAfterTicks()));
        }

        try {
            Files.createDirectories(CONFIG_FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_FILE, StandardCharsets.UTF_8)) {
                properties.store(writer, "Beam Method message sequence");
            }
        } catch (IOException exception) {
            BeamMod.LOGGER.error("Could not save Beam method config", exception);
        }
    }

    private static long parseTicks(String value, long fallback) {
        if (value == null) return fallback;
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }
}
