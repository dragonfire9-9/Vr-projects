package com.nightmarestorm.core;

import com.nightmarestorm.NightmareStorm;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Block entity registry. Every mod block is currently stateless (blockstate-driven), so this is empty by design. */
public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, NightmareStorm.MODID);
    private ModBlockEntities() {}
}
