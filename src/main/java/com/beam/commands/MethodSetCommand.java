package com.beam.commands;

import com.beam.chat.MethodManager;
import com.beam.chat.MethodManager.MethodEntry;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MethodSetCommand {
    private static final Pattern DURATION = Pattern.compile("^(\\d+(?:\\.\\d+)?)(ms|s|m)?$", Pattern.CASE_INSENSITIVE);

    private MethodSetCommand() {}

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommandManager.literal("methodset")
                .executes(context -> show(context.getSource()))
                .then(ClientCommandManager.literal("list")
                        .executes(context -> show(context.getSource())))
                .then(ClientCommandManager.literal("clear")
                        .executes(context -> {
                            MethodManager.clearMethods();
                            feedback(context.getSource(), "§aSaved method list cleared.");
                            return 1;
                        }))
                .then(ClientCommandManager.literal("add")
                        .then(ClientCommandManager.argument("items", StringArgumentType.greedyString())
                                .executes(context -> add(context.getSource(),
                                        StringArgumentType.getString(context, "items")))))
                .then(ClientCommandManager.literal("remove")
                        .then(ClientCommandManager.argument("index", IntegerArgumentType.integer(1, MethodManager.MAX_METHODS))
                                .executes(context -> {
                                    int index = IntegerArgumentType.getInteger(context, "index");
                                    if (!MethodManager.removeMethod(index)) {
                                        feedback(context.getSource(), "§cNo saved message at position " + index + ".");
                                        return 0;
                                    }
                                    feedback(context.getSource(), "§aRemoved method " + index + ".");
                                    return 1;
                                })))
                .then(ClientCommandManager.literal("gap")
                        .then(ClientCommandManager.argument("duration", StringArgumentType.word())
                                .executes(context -> {
                                    String duration = StringArgumentType.getString(context, "duration");
                                    Long ticks = parseDelayTicks(duration);
                                    if (ticks == null || !MethodManager.setDefaultGap(ticks)) {
                                        feedback(context.getSource(), "§cInvalid gap. Use 50ms to 10m, for example 2s.");
                                        return 0;
                                    }
                                    feedback(context.getSource(), "§aDefault gap set to " + MethodManager.formatDelay(ticks)
                                            + ". This is used for entries without an explicit delay.");
                                    return 1;
                                })))
                .then(ClientCommandManager.argument("items", StringArgumentType.greedyString())
                        .executes(context -> replace(context.getSource(),
                                StringArgumentType.getString(context, "items")))));
    }

    private static int replace(FabricClientCommandSource source, String input) {
        List<MethodEntry> entries = parseItems(input, MethodManager.getDefaultGapTicks());
        if (entries == null || entries.isEmpty()) {
            feedback(source, "§cUse /methodset <hey> 1s, <wsp> 2s, <your next message>. Each optional delay is the gap after that message.");
            return 0;
        }
        if (!MethodManager.setMethods(entries)) {
            feedback(source, "§cCould not save that list. Messages must be 1–256 characters with delays from 50ms to 10m (up to 50 messages).");
            return 0;
        }
        feedback(source, "§aSaved " + entries.size() + " method message(s). Use F or /method to start the sequence.");
        return 1;
    }

    private static int add(FabricClientCommandSource source, String input) {
        List<MethodEntry> entries = parseItems(input, MethodManager.getDefaultGapTicks());
        if (entries == null || entries.isEmpty()) {
            feedback(source, "§cUse /methodset add <message> 1s, <another message> 2s.");
            return 0;
        }
        List<MethodEntry> combined = new ArrayList<>(MethodManager.getMethods());
        combined.addAll(entries);
        if (!MethodManager.setMethods(combined)) {
            feedback(source, "§cCould not add those messages. The list is limited to 50 messages; delays must be 50ms to 10m.");
            return 0;
        }
        feedback(source, "§aAdded " + entries.size() + " message(s); saved list now has " + combined.size() + ".");
        return 1;
    }

    private static List<MethodEntry> parseItems(String input, long defaultGap) {
        List<MethodEntry> entries = new ArrayList<>();
        int cursor = 0;
        while (cursor < input.length()) {
            while (cursor < input.length() && Character.isWhitespace(input.charAt(cursor))) cursor++;
            if (cursor >= input.length() || input.charAt(cursor) != '<') return null;

            int closing = input.indexOf('>', cursor + 1);
            if (closing < 0) return null;
            String message = input.substring(cursor + 1, closing).trim();
            if (message.isEmpty() || message.length() > MethodManager.MAX_MESSAGE_LENGTH) return null;
            cursor = closing + 1;
            while (cursor < input.length() && Character.isWhitespace(input.charAt(cursor))) cursor++;

            long gap = defaultGap;
            if (cursor < input.length() && input.charAt(cursor) != ',') {
                int comma = input.indexOf(',', cursor);
                int end = comma < 0 ? input.length() : comma;
                String delay = input.substring(cursor, end).trim();
                Long parsedDelay = parseDelayTicks(delay);
                if (parsedDelay == null) return null;
                gap = parsedDelay;
                cursor = end;
            }
            entries.add(new MethodEntry(message, gap));
            if (entries.size() > MethodManager.MAX_METHODS) return null;

            while (cursor < input.length() && Character.isWhitespace(input.charAt(cursor))) cursor++;
            if (cursor == input.length()) break;
            if (input.charAt(cursor) != ',') return null;
            cursor++;
            if (cursor == input.length()) return null;
        }
        return entries;
    }

    private static Long parseDelayTicks(String text) {
        Matcher matcher = DURATION.matcher(text.trim().toLowerCase(Locale.ROOT));
        if (!matcher.matches()) return null;
        double amount;
        try {
            amount = Double.parseDouble(matcher.group(1));
        } catch (NumberFormatException exception) {
            return null;
        }
        if (!Double.isFinite(amount) || amount <= 0) return null;

        String unit = matcher.group(2) == null ? "s" : matcher.group(2).toLowerCase(Locale.ROOT);
        double millis = switch (unit) {
            case "ms" -> amount;
            case "m" -> amount * 60_000.0;
            default -> amount * 1_000.0;
        };
        if (millis < 50 || millis > MethodManager.MAX_DELAY_TICKS * 50.0) return null;
        return (long) Math.ceil(millis / 50.0);
    }

    private static int show(FabricClientCommandSource source) {
        List<MethodEntry> entries = MethodManager.getMethods();
        if (entries.isEmpty()) {
            feedback(source, "§eNo saved messages. Example: /methodset <hey> 1s, <wsp> 2s, <question>");
            return 1;
        }
        feedback(source, "§aSaved messages (delay shown is the gap after the message):");
        for (int i = 0; i < entries.size(); i++) {
            MethodEntry entry = entries.get(i);
            feedback(source, "§7" + (i + 1) + ". §f" + entry.message() + " §8→ "
                    + MethodManager.formatDelay(entry.gapAfterTicks()));
        }
        feedback(source, "§7Default gap for entries without a delay: "
                + MethodManager.formatDelay(MethodManager.getDefaultGapTicks()));
        return 1;
    }

    private static void feedback(FabricClientCommandSource source, String message) {
        source.sendFeedback(Text.literal("§4[BeamMod]§r " + message));
    }
}
