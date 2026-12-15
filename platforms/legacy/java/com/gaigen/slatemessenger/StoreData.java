package com.gaigen.slatemessenger;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
abstract class StoreData extends SavedData {
    static MessengerStore getStore(MinecraftServer server, String name) {
        return server.overworld().getDataStorage().computeIfAbsent(MessengerStore::load, MessengerStore::new, name);
    }
}
