package com.nightmarestorm.world;

import com.nightmarestorm.core.ModWorldgen;
import com.nightmarestorm.network.ModNetwork;
import com.nightmarestorm.network.ScreenFxPayload;
import com.nightmarestorm.story.CampaignData;
import com.nightmarestorm.story.CampaignDirector;
import com.nightmarestorm.world.blueprint.ManorBlueprint;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/** Moves players between Ashgrave Manor and the Otherworld. */
public final class RiftTravel {
    public static void enterRift(ServerPlayer player, BlockPos portalPos) {
        if (player.isOnPortalCooldown() || player.isPassenger() || player.isVehicle()) return;
        player.setPortalCooldown(100);
        ServerLevel from = player.serverLevel();
        if (from.dimension() == ModWorldgen.OTHERWORLD) toOverworld(player);
        else toOtherworld(player);
    }

    public static void toOtherworld(ServerPlayer player) {
        ServerLevel target = player.server.getLevel(ModWorldgen.OTHERWORLD);
        if (target == null) return;
        BlockPos arrival = RegionMap.landmark(RegionMap.ARRIVAL);
        double ang = player.getRandom().nextDouble() * Math.PI * 2;
        Vec3 pos = new Vec3(arrival.getX() + 0.5 + Math.cos(ang) * 2.5, arrival.getY() + 1.2, arrival.getZ() + 0.5 + Math.sin(ang) * 2.5);
        target.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(BlockPos.containing(pos)), 3, BlockPos.containing(pos));
        ModNetwork.fx(player, ScreenFxPayload.FADE_BLACK, 1f, 50);
        ModNetwork.fx(player, ScreenFxPayload.DISTORT, 1f, 80);
        player.changeDimension(new DimensionTransition(target, pos, Vec3.ZERO, (float) Math.toDegrees(ang) + 90f, 10f, p -> {
            if (p instanceof ServerPlayer sp) CampaignDirector.onArriveInOtherworld(sp);
        }));
    }

    public static void toOverworld(ServerPlayer player) {
        ServerLevel target = player.server.getLevel(Level.OVERWORLD);
        CampaignData data = CampaignData.get(target);
        BlockPos dest = data.manorOrigin != null ? data.manorWorld(ManorBlueprint.FRONT_DOOR.south(6)) : target.getSharedSpawnPos();
        Vec3 pos = Vec3.atBottomCenterOf(dest);
        ModNetwork.fx(player, ScreenFxPayload.FADE_BLACK, 1f, 50);
        player.changeDimension(new DimensionTransition(target, pos, Vec3.ZERO, 180f, 0f, DimensionTransition.DO_NOTHING));
    }

    private RiftTravel() {}
}
