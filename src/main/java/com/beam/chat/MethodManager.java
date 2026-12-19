package com.beam.chat;

import com.beam.BeamMod;
import com.beam.config.MethodConfig;
import com.beam.utils.PlayerDetector;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Persistent configured messages plus the currently running no-AI send sequence. */
public final class MethodManager {
    public static final int MAX_METHODS = 50;
    public static final int MAX_MESSAGE_LENGTH = 256;
    public static final long MAX_DELAY_TICKS = 12_000L;
    public static final long DEFAULT_GAP_TICKS = 40L;

    private static List<MethodEntry> configuredMethods = new ArrayList<>();
    private static long defaultGapTicks = DEFAULT_GAP_TICKS;
    private static List<MethodEntry> runningMethods;
    private static String runningTarget = "";
    private static int nextMethodIndex;
    private static long ticksUntilNext;

    private MethodManager() {}

    public static void tick(MinecraftClient client) {
        if (runningMethods == null) return;
        if (client.player == null || client.getNetworkHandler() == null) {
            stop();
            return;
        }
        if (ticksUntilNext > 0 && --ticksUntilNext == 0) {
            sendNext(client);
        }
    }

    /** F (or /method) starts the plan, or immediately advances it while one is running. */
    public static void triggerOrAdvance(MinecraftClient client) {
        if (runningMethods != null) {
            ticksUntilNext = 0;
            sendNext(client);
            return;
        }
        if (configuredMethods.isEmpty()) {
            notifyPlayer("§eNo messages configured. Set them with /methodset first.");
            return;
        }
        if (client.player == null || client.getNetworkHandler() == null) return;

        PlayerEntity nearest = PlayerDetector.detectNearbyPlayer(client);
        if (nearest == null) {
            notifyPlayer("§cNo player found within 50 blocks. Move closer and press the trigger again.");
            return;
        }

        runningTarget = nearest.getGameProfile().getName();
        runningMethods = List.copyOf(configuredMethods);
        nextMethodIndex = 0;
        notifyPlayer("§aBeam started for " + runningTarget + ". Press the trigger again to send the next line immediately.");
        sendNext(client); // First configured line goes out immediately.
    }

    private static void sendNext(MinecraftClient client) {
        if (runningMethods == null || client.player == null || client.getNetworkHandler() == null) {
            stop();
            return;
        }
        if (nextMethodIndex >= runningMethods.size()) {
            finish();
            return;
        }

        MethodEntry entry = runningMethods.get(nextMethodIndex++);
        try {
            client.getNetworkHandler().sendChatCommand("msg " + runningTarget + " " + entry.message());
            notifyPlayer("§7[Method] Sent to " + runningTarget + ": " + entry.message());
        } catch (RuntimeException exception) {
            BeamMod.LOGGER.error("Could not send Beam method message", exception);
            notifyPlayer("§cCould not send the next message; method sequence stopped.");
            stop();
            return;
        }

        if (nextMethodIndex >= runningMethods.size()) {
            finish();
        } else {
            ticksUntilNext = entry.gapAfterTicks();
        }
    }

    public static void stop() {
        runningMethods = null;
        runningTarget = "";
        nextMethodIndex = 0;
        ticksUntilNext = 0;
    }

    private static void finish() {
        notifyPlayer("§aBeam message sequence complete.");
        stop();
    }

    public static boolean setMethods(List<MethodEntry> entries) {
        if (entries == null || entries.size() > MAX_METHODS) return false;
        for (MethodEntry entry : entries) {
            if (!isValidEntry(entry)) return false;
        }
        configuredMethods = new ArrayList<>(entries);
        persist();
        return true;
    }

    public static boolean removeMethod(int oneBasedIndex) {
        if (oneBasedIndex < 1 || oneBasedIndex > configuredMethods.size()) return false;
        configuredMethods.remove(oneBasedIndex - 1);
        persist();
        return true;
    }

    public static void clearMethods() {
        configuredMethods.clear();
        stop();
        persist();
    }

    public static boolean setDefaultGap(long ticks) {
        if (ticks < 1 || ticks > MAX_DELAY_TICKS) return false;
        defaultGapTicks = ticks;
        persist();
        return true;
    }

    public static List<MethodEntry> getMethods() {
        return List.copyOf(configuredMethods);
    }

    public static long getDefaultGapTicks() {
        return defaultGapTicks;
    }

    public static String getStatus() {
        if (runningMethods == null) return "Idle; configured messages: " + configuredMethods.size();
        return "Sending to " + runningTarget + "; next message " + (nextMethodIndex + 1) + "/"
                + runningMethods.size() + (ticksUntilNext > 0 ? "; next delay: " + formatDelay(ticksUntilNext) : "; ready now");
    }

    public static void loadConfiguration(List<MethodEntry> entries, long gapTicks) {
        configuredMethods = new ArrayList<>(entries);
        defaultGapTicks = gapTicks >= 1 && gapTicks <= MAX_DELAY_TICKS ? gapTicks : DEFAULT_GAP_TICKS;
    }

    public static boolean isValidEntry(MethodEntry entry) {
        return entry != null && entry.message() != null && !entry.message().isBlank()
                && entry.message().length() <= MAX_MESSAGE_LENGTH
                && entry.message().indexOf('\n') < 0 && entry.message().indexOf('\r') < 0
                && entry.gapAfterTicks() >= 1 && entry.gapAfterTicks() <= MAX_DELAY_TICKS;
    }

    public static String formatDelay(long ticks) {
        long millis = ticks * 50L;
        if (millis % 1000 == 0) return (millis / 1000) + "s";
        return millis + "ms";
    }

    private static void persist() {
        MethodConfig.save(configuredMethods, defaultGapTicks);
    }

    private static void notifyPlayer(String message) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) {
            client.player.sendMessage(Text.literal("§4[BeamMod]§r " + message), false);
        }
    }

    public record MethodEntry(String message, long gapAfterTicks) {}
}
