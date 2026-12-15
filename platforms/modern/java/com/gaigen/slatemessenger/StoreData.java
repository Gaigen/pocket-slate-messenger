package com.gaigen.slatemessenger;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
abstract class StoreData extends SavedData {
    private static final SavedData.Factory<MessengerStore> FACTORY =
            new SavedData.Factory<>(MessengerStore::new, (tag, registries) -> MessengerStore.load(tag), null);
    static MessengerStore getStore(MinecraftServer server, String name) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, name);
    }
    @Override public final CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) { return save(tag); }
    public abstract CompoundTag save(CompoundTag tag);
}
