package net.fabricmc.loader.api;

import java.nio.file.Path;

/**
 * Compile-time stub of Fabric Loader's public API (only the members Lumina uses).
 * It is NOT packaged into the jar; the real class is provided by Fabric Loader at runtime.
 */
public interface FabricLoader {
    static FabricLoader getInstance() { throw new UnsupportedOperationException("stub"); }
    Path getGameDir();
    Path getConfigDir();
}
