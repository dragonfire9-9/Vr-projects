package dev.zenith.client.module.modules.visual;

import dev.zenith.client.module.Category;
import dev.zenith.client.module.Module;
import dev.zenith.client.module.setting.BlocksSetting;
import dev.zenith.client.module.setting.BoolSetting;
import dev.zenith.client.module.setting.ColorSetting;
import dev.zenith.client.module.setting.NumberSetting;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;

import java.util.Set;

/**
 * X-Ray.
 *  - Reloads chunks on enable/disable so renderer picks up culling.
 *  - Mixin into Block#shouldDrawSide (not shown) hides non-included blocks; this class
 *    keeps the config and tells code where to query.
 *  - Default set: diamond, ancient debris, netherite, emerald, gold (incl deepslate/nether variants), iron, copper, lapis, redstone, coal.
 */
public final class XRay extends Module {
    public final BlocksSetting blocks = addSetting(new BlocksSetting("Blocks", "Blocks to show", defaults()));
    public final NumberSetting opacity = addSetting(new NumberSetting("Opacity", "Overlay opacity", 0.75, 0.0, 1.0, 0.05));
    public final NumberSetting distance = addSetting(new NumberSetting("Distance", "Max render distance (blocks)", 96, 16, 256, 8));
    public final BoolSetting outlines = addSetting(new BoolSetting("Outlines", "Draw outlines on ores", true));
    public final ColorSetting outlineColor = addSetting(new ColorSetting("OutlineColor", "Outline color (ARGB)", 0xFF00E0FF));
    public final BoolSetting fullbright = addSetting(new BoolSetting("Fullbright", "Force fullbright while active", true));

    public XRay() { super("XRay", "See through terrain to configured blocks", Category.VISUALS); }

    @Override protected void onEnable() {
        super.onEnable();
        if (MinecraftClient.getInstance().worldRenderer != null)
            MinecraftClient.getInstance().worldRenderer.reload();
    }
    @Override protected void onDisable() {
        super.onDisable();
        if (MinecraftClient.getInstance().worldRenderer != null)
            MinecraftClient.getInstance().worldRenderer.reload();
    }

    public boolean shouldShow(Block b) { return blocks.contains(b); }

    private static Set<Block> defaults() {
        return Set.of(
                Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE,
                Blocks.ANCIENT_DEBRIS,
                Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE,
                Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, Blocks.NETHER_GOLD_ORE,
                Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE,
                Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE,
                Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE,
                Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE,
                Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE,
                Blocks.NETHER_QUARTZ_ORE
        );
    }
}
