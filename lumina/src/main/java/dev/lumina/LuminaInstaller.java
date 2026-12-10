package dev.lumina;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

/**
 * Runs before Minecraft starts. Installs the bundled Lumina shader pack into
 * {@code .minecraft/shaderpacks} and, if the player has not picked a shader pack
 * in Iris yet, selects Lumina and turns shaders on.
 *
 * Sounds, particle textures and 3D view models live in this jar's assets folder
 * and are loaded automatically by Fabric API's resource loader.
 */
public final class LuminaInstaller implements PreLaunchEntrypoint {
    private static final String PACK_RESOURCE = "/lumina/Lumina-Shaders.zip";
    private static final String PACK_NAME = "Lumina-Shaders.zip";

    @Override
    public void onPreLaunch() {
        try {
            FabricLoader loader = FabricLoader.getInstance();
            Path packs = loader.getGameDir().resolve("shaderpacks");
            installPack(packs.resolve(PACK_NAME));
            selectInIris(loader.getConfigDir().resolve("iris.properties"));
        } catch (Throwable t) {
            log("Could not install the shader pack automatically: " + t);
            log("Copy " + PACK_NAME + " from the dist folder into .minecraft/shaderpacks manually.");
        }
    }

    private static void installPack(Path target) throws IOException {
        byte[] bundled;
        try (InputStream in = LuminaInstaller.class.getResourceAsStream(PACK_RESOURCE)) {
            if (in == null) throw new IOException("bundled shader pack missing from jar");
            bundled = in.readAllBytes();
        }
        if (Files.exists(target) && sameBytes(Files.readAllBytes(target), bundled)) {
            log("Shader pack up to date: " + target);
            return;
        }
        Files.createDirectories(target.getParent());
        Path tmp = target.resolveSibling(PACK_NAME + ".tmp");
        Files.write(tmp, bundled);
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        log("Installed shader pack: " + target);
    }

    /** Selects Lumina in Iris only when no other pack is chosen - never overrides a player's choice. */
    private static void selectInIris(Path cfg) throws IOException {
        List<String> lines = Files.exists(cfg)
                ? new ArrayList<>(Files.readAllLines(cfg, StandardCharsets.UTF_8))
                : new ArrayList<>();
        boolean chosen = false;
        for (String l : lines) {
            String s = l.trim();
            if (s.startsWith("shaderPack=") && s.length() > "shaderPack=".length()) chosen = true;
        }
        if (chosen) return;
        lines.removeIf(l -> l.trim().startsWith("shaderPack=") || l.trim().startsWith("enableShaders="));
        lines.add("shaderPack=" + PACK_NAME);
        lines.add("enableShaders=true");
        Files.createDirectories(cfg.getParent());
        Files.write(cfg, lines, StandardCharsets.UTF_8);
        log("Selected Lumina as the active Iris shader pack.");
    }

    private static boolean sameBytes(byte[] a, byte[] b) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return MessageDigest.isEqual(md.digest(a), md.digest(b));
        } catch (Exception e) {
            return java.util.Arrays.equals(a, b);
        }
    }

    private static void log(String msg) {
        System.out.println("[Lumina] " + msg);
    }
}
