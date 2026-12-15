package com.gaigen.slatemessenger.platform;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
public final class Environment {
    private Environment() {}
    public static Path configDirectory() { return FabricLoader.getInstance().getConfigDir(); }
    public static boolean modLoaded(String id) { return FabricLoader.getInstance().isModLoaded(id); }
}
