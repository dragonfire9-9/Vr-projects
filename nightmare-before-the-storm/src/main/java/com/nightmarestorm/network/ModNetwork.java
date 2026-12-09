package com.nightmarestorm.network;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.core.ClientBridge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Payload registration and small send helpers. All payloads are server → client except the campaign restart request. */
@EventBusSubscriber(modid = NightmareStorm.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ModNetwork {
    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar r = event.registrar("1");
        r.playToClient(ScreenFxPayload.TYPE, ScreenFxPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientBridge.get().onScreenFx(p)));
        r.playToClient(DialoguePayload.TYPE, DialoguePayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientBridge.get().onDialogue(p)));
        r.playToClient(CinematicPayload.TYPE, CinematicPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientBridge.get().onCinematic(p)));
        r.playToClient(HorrorVisualPayload.TYPE, HorrorVisualPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientBridge.get().onHorrorVisual(p)));
        r.playToClient(PlayerSyncPayload.TYPE, PlayerSyncPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientBridge.get().onPlayerSync(p)));
        r.playToClient(BossInfoPayload.TYPE, BossInfoPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientBridge.get().onBossInfo(p)));
        r.playToClient(LifePayload.TYPE, LifePayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientBridge.get().onLives(p)));
        r.playToClient(MimicCallPayload.TYPE, MimicCallPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientBridge.get().onMimicCall(p)));
        r.playToServer(MimicVoicePrefsPayload.TYPE, MimicVoicePrefsPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) com.nightmarestorm.events.MimicDirector.setVoicePrefs(sp, p);
        }));
        r.playToClient(ChasePayload.TYPE, ChasePayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientBridge.get().onChase(p)));
        r.playToClient(VoicePayload.TYPE, VoicePayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientBridge.get().onVoice(p)));
        r.playToServer(VoiceFramePayload.TYPE, VoiceFramePayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) com.nightmarestorm.events.VoiceRelay.onFrame(sp, p);
        }));
        r.playToServer(RestartCampaignPayload.TYPE, RestartCampaignPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) com.nightmarestorm.story.Lives.requestRestart(sp);
        }));
        r.playToClient(OpenDocumentPayload.TYPE, OpenDocumentPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (p.id().startsWith("tape:")) ClientBridge.get().playTape(p.id().substring(5));
            else ClientBridge.get().openDocument(p.id());
        }));
    }

    /** Sends to one player, skipping connections that never negotiated our channels (fake players, test mocks). */
    public static void send(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection == null || !player.connection.hasChannel(payload)) return;
        PacketDistributor.sendToPlayer(player, payload);
    }

    public static void sendNear(ServerLevel level, Vec3 pos, double radius, CustomPacketPayload payload) {
        for (ServerPlayer p : level.players()) if (p.position().distanceToSqr(pos) < radius * radius) send(p, payload);
    }

    public static void fx(ServerPlayer player, int effect, float intensity, int duration) {
        send(player, new ScreenFxPayload(effect, intensity, duration));
    }

    public static void say(ServerPlayer player, String speaker, String key, int duration) {
        send(player, new DialoguePayload(speaker, key, duration));
    }

    private ModNetwork() {}
}
