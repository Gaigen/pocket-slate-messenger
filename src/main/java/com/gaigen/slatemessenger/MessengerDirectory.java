package com.gaigen.slatemessenger;

import java.util.UUID;
import net.minecraft.server.MinecraftServer;

/** Allows server-side integrations to find an existing account without allocating a number. */
public final class MessengerDirectory {
    private MessengerDirectory() {}

    /** Call on the server thread. Returns zero when the player has no number. */
    public static int registeredNumber(MinecraftServer server, UUID player) {
        return MessengerStore.get(server).numberOf(player);
    }
}
