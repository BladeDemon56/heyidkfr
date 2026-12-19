package com.beam;

import com.beam.chat.MethodManager;
import com.beam.commands.MethodCommand;
import com.beam.commands.MethodSetCommand;
import com.beam.config.MethodConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BeamMod implements ClientModInitializer {
    public static final String MOD_ID = "beam-mod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        MethodConfig.load();

        KeyBinding triggerKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.beam-mod.trigger",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_F,
                "category.beam-mod"
        ));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            MethodCommand.register(dispatcher);
            MethodSetCommand.register(dispatcher);
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (triggerKey.wasPressed()) {
                MethodManager.triggerOrAdvance(client);
            }
            MethodManager.tick(client);
        });

        LOGGER.info("Beam Method loaded. Default trigger: F (remappable in Controls).");
    }
}
