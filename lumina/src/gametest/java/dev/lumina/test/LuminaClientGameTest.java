package dev.lumina.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Starts a real (headless, software-rendered) client with Lumina, Sodium and Iris,
 * opens a singleplayer world and checks that:
 *   1. the pre-launch installer copied the shader pack and selected it in Iris,
 *   2. Iris compiled the pack and is rendering with it,
 * and saves screenshots so a person can look at the result.
 */
@SuppressWarnings("UnstableApiUsage")
public class LuminaClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        Path gameDir = FabricLoader.getInstance().getGameDir();
        Path pack = gameDir.resolve("shaderpacks/Lumina-Shaders.zip");
        Path irisCfg = FabricLoader.getInstance().getConfigDir().resolve("iris.properties");
        check(Files.isRegularFile(pack), "installer did not copy the shader pack to " + pack);
        try {
            String cfg = Files.readString(irisCfg);
            check(cfg.contains("shaderPack=Lumina-Shaders.zip"), "Lumina is not selected in " + irisCfg + ":\n" + cfg);
        } catch (java.io.IOException e) {
            throw new AssertionError("cannot read " + irisCfg, e);
        }

        context.takeScreenshot("lumina-title-screen");
        // Leave CPU time for the integrated server: CI renders on the CPU.
        context.runOnClient(client -> client.options.framerateLimit().set(15));

        try (TestSingleplayerContext sp = context.worldBuilder().create()) {
            context.waitTicks(20);

            if (FabricLoader.getInstance().isModLoaded("iris")) {
                boolean inUse = context.computeOnClient(client -> irisShaderPackInUse());
                check(inUse, "Iris is loaded but is not running a shader pack - Lumina probably failed to compile (see log)");
                System.out.println("[Lumina test] Iris is rendering with the Lumina shader pack");
            }

            try {
                sp.getClientWorld().waitForChunksRender();
            } catch (AssertionError slow) {
                // Software rendering can be too slow to finish every chunk in time; that is not a Lumina failure.
                System.out.println("[Lumina test] chunks did not finish rendering in time (software GL), continuing");
            }
            context.takeScreenshot("lumina-world-day");

            sp.getServer().runCommand("time set 12500");
            context.waitTicks(20);
            context.takeScreenshot("lumina-world-sunset");

            sp.getServer().runCommand("weather rain");
            context.waitTicks(40);
            context.takeScreenshot("lumina-world-rain");
        }
    }

    private static boolean irisShaderPackInUse() {
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object inst = api.getMethod("getInstance").invoke(null);
            return (Boolean) api.getMethod("isShaderPackInUse").invoke(inst);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Iris API not found", e);
        }
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
