package com.nightmarestorm.story;

import com.nightmarestorm.core.ModItems;
import com.nightmarestorm.core.ModWorldgen;
import com.nightmarestorm.entity.boss.HollowKing;
import com.nightmarestorm.entity.boss.NightmareBoss;
import com.nightmarestorm.entity.boss.Stormbringer;
import com.nightmarestorm.entity.boss.Widow;
import com.nightmarestorm.injury.InjuryEvents;
import com.nightmarestorm.network.ModNetwork;
import com.nightmarestorm.network.OpenDocumentPayload;
import com.nightmarestorm.world.blueprint.CathedralBlueprint;
import com.nightmarestorm.world.blueprint.ManorBlueprint;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** What happens when a boss falls, is abandoned, or (for the Stormbringer) reaches its last moment. */
public final class StoryEvents {

    public static void onBossDefeated(NightmareBoss boss) {
        if (!(boss.level() instanceof ServerLevel level) || !boss.isCampaignBoss()) return;
        CampaignData data = CampaignData.get(level);
        BlockPos arena = boss.arenaCenter();
        List<ServerPlayer> present = level.getEntitiesOfClass(ServerPlayer.class, boss.getBoundingBox().inflate(64));
        if (boss instanceof Widow) {
            drop(level, boss.position(), new ItemStack(ModItems.VEIL_KEY.get()), new ItemStack(ModItems.FRAGMENT_OF_GRIEF.get()), ModItems.tape("theo_tape_1"), new ItemStack(ModItems.SPIRIT_BOX.get()));
            for (ServerPlayer p : present) Cinematics.play(p, "widow_death", Vec3.atBottomCenterOf(arena), 180f);
            data.once("widow_dead");
            data.advance(Chapter.DROWNED);
        } else if (boss instanceof HollowKing) {
            drop(level, boss.position(), new ItemStack(ModItems.FRAGMENT_OF_ASH.get()), new ItemStack(ModItems.PENITENT_HAMMER.get()));
            BlockPos nave = CampaignData.cathedralWorld(CathedralBlueprint.NAVE_CENTER);
            BlockPos window = CampaignData.cathedralWorld(CathedralBlueprint.ROSE_WINDOW);
            for (ServerPlayer p : present) Cinematics.play(p, "iris_window", Vec3.atBottomCenterOf(nave), -90f);
            // Iris walks to the light beneath the rose window and becomes part of it.
            CampaignDirector.takeFriend(level, Friend.IRIS, new BlockPos(window.getX() - 3, nave.getY(), window.getZ()), 200, 120);
            data.once("king_dead");
            data.advance(Chapter.CRIMSON);
        } else if (boss instanceof Stormbringer) {
            onStormDefeated(level, boss, present);
        }
        for (ServerPlayer p : present) InjuryEvents.sync(p);
    }

    public static void onBossAbandoned(NightmareBoss boss) {
        if (!(boss.level() instanceof ServerLevel level) || !boss.isCampaignBoss()) return;
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, boss.getBoundingBox().inflate(96))) {
            p.displayClientMessage(Component.translatable("story.nightmarestorm.boss_waits", boss.getDisplayName()).withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC), true);
        }
    }

    /** At 10% the Stormbringer stops fighting the player. Mara holds its heart. */
    public static void onStormFinale(Stormbringer boss) {
        if (!(boss.level() instanceof ServerLevel level) || !boss.isCampaignBoss()) return;
        BlockPos arena = boss.arenaCenter();
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, boss.getBoundingBox().inflate(80))) {
            Cinematics.play(p, "mara_sacrifice", Vec3.atBottomCenterOf(arena), 90f);
        }
        CampaignDirector.takeFriend(level, Friend.MARA, arena, 150, 110);
    }

    private static void onStormDefeated(ServerLevel level, NightmareBoss boss, List<ServerPlayer> present) {
        CampaignData data = CampaignData.get(level);
        data.advance(Chapter.ENDING);
        MinecraftServer server = level.getServer();
        BlockPos arena = boss.arenaCenter();
        for (ServerPlayer p : present) Cinematics.play(p, "ending", Vec3.atBottomCenterOf(arena), 90f);
        CampaignDirector.later(server, Cinematics.duration("ending"), () -> returnHome(server));
    }

    /** Everyone in the Otherworld wakes on the lawn of Ashgrave Manor, at dawn. */
    static void returnHome(MinecraftServer server) {
        ServerLevel ow = server.overworld();
        CampaignData data = CampaignData.get(ow);
        ow.setDayTime(ow.getDayTime() - ow.getDayTime() % 24000 + 24000);
        ow.setWeatherParameters(20 * 60 * 20, 0, false, false);
        BlockPos door = data.manorOrigin != null ? data.manorWorld(ManorBlueprint.FRONT_DOOR) : ow.getSharedSpawnPos();
        ServerLevel other = server.getLevel(ModWorldgen.OTHERWORLD);
        if (other != null) {
            for (ServerPlayer p : List.copyOf(other.players())) {
                // Out on the lawn, facing the house: the figure the epilogue's second shot looks past.
                BlockPos stand = door.south(7).east(2);
                p.teleportTo(ow, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180f, 0f);
            }
        }
        CampaignDirector.later(server, 10, () -> {
            for (ServerPlayer p : ow.players()) {
                if (p.blockPosition().closerThan(door, 64)) Cinematics.play(p, "epilogue", Vec3.atBottomCenterOf(door), 0f);
            }
        });
        CampaignDirector.later(server, 10 + Cinematics.duration("epilogue"), () -> {
            data.advance(Chapter.COMPLETE);
            for (ServerPlayer p : ow.players()) {
                ModNetwork.send(p, new OpenDocumentPayload("credits"));
                InjuryEvents.sync(p);
            }
        });
    }

    private static void drop(ServerLevel level, Vec3 at, ItemStack... stacks) {
        for (ItemStack s : stacks) {
            ItemEntity e = new ItemEntity(level, at.x, at.y + 1, at.z, s);
            e.setDeltaMovement(level.random.nextGaussian() * 0.1, 0.35, level.random.nextGaussian() * 0.1);
            e.setUnlimitedLifetime();
            e.setGlowingTag(true);
            level.addFreshEntity(e);
        }
    }

    private StoryEvents() {}
}
