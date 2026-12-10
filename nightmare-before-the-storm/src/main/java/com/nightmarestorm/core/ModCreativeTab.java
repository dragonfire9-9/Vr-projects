package com.nightmarestorm.core;

import com.nightmarestorm.NightmareStorm;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTab {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, NightmareStorm.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.nightmarestorm"))
            .icon(() -> new ItemStack(ModItems.ANCIENT_LANTERN.get()))
            .displayItems((params, out) -> {
                for (var item : ModItems.CREATIVE_ORDER) {
                    if (item == ModItems.MANUSCRIPT) {
                        for (String id : com.nightmarestorm.story.Lorebook.DOCUMENTS) out.accept(ModItems.document(id));
                    } else if (item == ModItems.CASSETTE_TAPE) {
                        for (String id : com.nightmarestorm.story.Lorebook.TAPES.keySet()) out.accept(ModItems.tape(id));
                    } else if (item == ModItems.SEALED_MEMORY) {
                        for (String id : com.nightmarestorm.story.Lorebook.MEMORIES) out.accept(ModItems.memory(id));
                    } else {
                        out.accept(item.get());
                    }
                }
            }).build());

    private ModCreativeTab() {}
}
