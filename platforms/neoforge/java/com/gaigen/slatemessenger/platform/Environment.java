package com.gaigen.slatemessenger.platform;
import java.nio.file.Path;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
public final class Environment {
    private Environment() {}
    public static Path configDirectory() { return FMLPaths.CONFIGDIR.get(); }
    public static boolean modLoaded(String id) { return ModList.get().isLoaded(id); }
}
