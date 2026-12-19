package com.beam.utils;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;

public final class PlayerDetector {
    private static final double DETECTION_RANGE = 50.0;

    private PlayerDetector() {}

    public static PlayerEntity detectNearbyPlayer(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            return null;
        }

        PlayerEntity closest = null;
        double closestDistance = DETECTION_RANGE;
        for (PlayerEntity player : client.world.getPlayers()) {
            if (player == client.player || player.isRemoved()) {
                continue;
            }
            double distance = client.player.distanceTo(player);
            if (distance < closestDistance) {
                closest = player;
                closestDistance = distance;
            }
        }
        return closest;
    }
}
