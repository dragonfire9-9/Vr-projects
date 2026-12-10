package com.nightmarestorm;

import com.nightmarestorm.config.ClientConfig;
import com.nightmarestorm.config.ServerConfig;
import com.nightmarestorm.core.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The Nightmare Before the Storm — mod entry point.
 * Registers every deferred registry and the configuration specs; all other wiring
 * happens through {@code @EventBusSubscriber} classes in their own packages.
 */
@Mod(NightmareStorm.MODID)
public final class NightmareStorm {
    public static final String MODID = "nightmarestorm";
    public static final Logger LOG = LoggerFactory.getLogger("NightmareStorm");

    public NightmareStorm(IEventBus modBus, ModContainer container) {
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModDataComponents.COMPONENTS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModParticles.PARTICLES.register(modBus);
        ModEffects.EFFECTS.register(modBus);
        ModAttachments.ATTACHMENTS.register(modBus);
        ModCreativeTab.TABS.register(modBus);
        ModWorldgen.register(modBus);

        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        container.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        LOG.info("The storm is gathering.");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
