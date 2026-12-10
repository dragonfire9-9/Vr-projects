package com.nightmarestorm.core;

import com.nightmarestorm.NightmareStorm;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, NightmareStorm.MODID);

    public static final Supplier<AttachmentType<PlayerNightmareData>> PLAYER = ATTACHMENTS.register("player_data",
            () -> AttachmentType.serializable(PlayerNightmareData::new).copyOnDeath().build());

    public static PlayerNightmareData of(Player player) {
        return player.getData(PLAYER);
    }

    private ModAttachments() {}
}
