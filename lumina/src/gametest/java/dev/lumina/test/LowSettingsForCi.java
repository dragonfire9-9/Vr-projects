package dev.lumina.test;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The CI machine has no GPU and renders with Mesa's software rasteriser, so the
 * test picks Lumina's cheapest settings. Every shader program is still compiled.
 */
public final class LowSettingsForCi implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        Path opts = FabricLoader.getInstance().getGameDir().resolve("shaderpacks/Lumina-Shaders.zip.txt");
        try {
            Files.createDirectories(opts.getParent());
            Files.writeString(opts, String.join("\n",
                    "shadowMapResolution=512",
                    "shadowDistance=64.0",
                    "SHADOW_SAMPLES=4",
                    "GODRAY_STEPS=6",
                    "SSR_STEPS=12",
                    "") );
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
