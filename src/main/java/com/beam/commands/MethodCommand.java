package com.beam.commands;

import com.beam.chat.MethodManager;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

public final class MethodCommand {
    private MethodCommand() {}

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommandManager.literal("method")
                .executes(context -> trigger(context.getSource()))
                .then(ClientCommandManager.literal("start")
                        .executes(context -> trigger(context.getSource())))
                .then(ClientCommandManager.literal("next")
                        .executes(context -> trigger(context.getSource())))
                .then(ClientCommandManager.literal("stop")
                        .executes(context -> {
                            MethodManager.stop();
                            feedback(context.getSource(), "§cBeam message sequence stopped.");
                            return 1;
                        }))
                .then(ClientCommandManager.literal("status")
                        .executes(context -> {
                            feedback(context.getSource(), "§a" + MethodManager.getStatus());
                            return 1;
                        })));
    }

    private static int trigger(FabricClientCommandSource source) {
        MinecraftClient client = MinecraftClient.getInstance();
        MethodManager.triggerOrAdvance(client);
        return 1;
    }

    private static void feedback(FabricClientCommandSource source, String message) {
        source.sendFeedback(Text.literal("§4[BeamMod]§r " + message));
    }
}
