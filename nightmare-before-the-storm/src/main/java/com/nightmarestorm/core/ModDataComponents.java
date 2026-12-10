package com.nightmarestorm.core;

import com.mojang.serialization.Codec;
import com.nightmarestorm.NightmareStorm;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Item data components: which document, tape or memory an item holds. */
public final class ModDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, NightmareStorm.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> DOCUMENT = string("document");
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> TAPE = string("tape");
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> MEMORY = string("memory");

    private static DeferredHolder<DataComponentType<?>, DataComponentType<String>> string(String name) {
        return COMPONENTS.registerComponentType(name, b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));
    }

    private ModDataComponents() {}
}
