package com.nightmarestorm.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.client.cine.CinematicPlayer;
import com.nightmarestorm.client.fx.*;
import com.nightmarestorm.client.gui.BossBars;
import com.nightmarestorm.client.gui.Dialogue;
import com.nightmarestorm.client.gui.TitleOverlay;
import com.nightmarestorm.client.sound.MusicDirector;
import com.nightmarestorm.client.sound.TapePlayer;
import com.nightmarestorm.config.ClientConfig;
import com.nightmarestorm.injury.Limb;
import com.nightmarestorm.story.Chapter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Client game-bus hooks: ticking, fog, camera, input, world-space rendering and HUD control. */
@EventBusSubscriber(modid = NightmareStorm.MODID, value = Dist.CLIENT)
public final class ClientEvents {

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Atmosphere.tick();
        com.nightmarestorm.client.light.DynamicLights.tick();
        if (mc.isPaused()) return;
        com.nightmarestorm.client.light.LightDirector.tick();
        ClientState.tick();
        ScreenEffects.tick();
        HorrorVisuals.tick();
        CinematicPlayer.tick();
        ChaseClient.tick();
        com.nightmarestorm.client.anim.ViewModel.tick();
        Dialogue.tick();
        TitleOverlay.tick();
        TapePlayer.tick();
        AmbientDirector.tick();
    }

    /** Lightning lights everything for a moment, more the closer it strikes. */
    @SubscribeEvent
    public static void lightning(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide() || !(e.getEntity() instanceof net.minecraft.world.entity.LightningBolt bolt)) return;
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        double d = Math.sqrt(bolt.distanceToSqr(p));
        com.nightmarestorm.client.light.LightDirector.flash((float) Mth.clamp(1.2 - d / 160.0, 0.25, 1.0));
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        ClientState.reset();
        ChaseClient.reset();
        ScreenEffects.clear();
        HorrorVisuals.clear();
        CinematicPlayer.stop();
        Dialogue.clear();
        BossBars.clear();
        PostEffects.close();
    }

    /**
     * Respawn gives the server a new player object, which every live boss re-adds to its bar; bars the
     * client was shown before death are not always removed, so they are dropped here and the bosses that
     * still exist announce themselves again within half a second.
     */
    @SubscribeEvent
    public static void respawned(ClientPlayerNetworkEvent.Clone e) {
        net.minecraft.client.Minecraft.getInstance().gui.getBossOverlay().reset();
        BossBars.clear();
    }

    // ---------------------------------------------------------------- fog

    @SubscribeEvent
    public static void fog(ViewportEvent.RenderFog e) {
        if (e.getType() != FogType.NONE) return;            // keep vanilla water/lava/powder-snow fog
        float far = e.getFarPlaneDistance();
        float start = -1, end = -1;
        if (Atmosphere.inOtherworld()) {
            float rd = Minecraft.getInstance().gameRenderer.getRenderDistance();
            start = Atmosphere.fogStart() * rd;
            end = Atmosphere.fogEnd() * rd;
        } else if (ClientState.chapter == Chapter.PROLOGUE || ClientState.chapter == Chapter.RIFT_OPENED) {
            // The storm over the manor: a heavy rain-haze.
            start = far * 0.05f;
            end = far * 0.55f;
        }
        float dread = ClientState.dread / 100f;
        if (start < 0 && dread > 0.5f) { start = 0; end = far; }
        if (start < 0) return;
        end *= 1f - 0.35f * Mth.clamp(dread, 0, 1);         // fear closes the world in
        if (com.nightmarestorm.client.cine.CinematicPlayer.active()) { start *= 1.5f; end *= 1.8f; }   // the camera's lens sees further than the player's eyes
        if (e.getMode() == FogRenderer.FogMode.FOG_SKY) { start = 0; end = Math.min(far, end * 1.2f); }
        e.setNearPlaneDistance(start);
        e.setFarPlaneDistance(Math.max(start + 4, end));
        e.setFogShape(FogShape.SPHERE);
        e.setCanceled(true);
    }

    @SubscribeEvent
    public static void fogColor(ViewportEvent.ComputeFogColor e) {
        if (!Atmosphere.inOtherworld()) {
            float f = com.nightmarestorm.client.light.LightDirector.flash();
            if (f > 0) {   // a strike lights the overworld's haze too
                float[] c = com.nightmarestorm.client.light.LightDirector.tintFog(new float[]{e.getRed(), e.getGreen(), e.getBlue()});
                e.setRed(c[0]); e.setGreen(c[1]); e.setBlue(c[2]);
            }
            return;
        }
        float[] c = com.nightmarestorm.client.light.LightDirector.tintFog(Atmosphere.fogColor());
        float flash = ScreenEffects.flash(com.nightmarestorm.network.ScreenFxPayload.LIGHTNING, (float) e.getPartialTick());
        e.setRed(Mth.lerp(flash * 0.6f, c[0], 0.75f));
        e.setGreen(Mth.lerp(flash * 0.6f, c[1], 0.8f));
        e.setBlue(Mth.lerp(flash * 0.6f, c[2], 0.95f));
    }

    // ---------------------------------------------------------------- camera

    @SubscribeEvent
    public static void cameraAngles(ViewportEvent.ComputeCameraAngles e) {
        float partial = (float) e.getPartialTick();
        float shake = ScreenEffects.shake(partial) * ClientConfig.CAMERA_SHAKE.get().floatValue();
        if (shake > 0.001f) {
            float t = (Minecraft.getInstance().player == null ? 0 : Minecraft.getInstance().player.tickCount) + partial;
            e.setYaw(e.getYaw() + Mth.sin(t * 2.3f) * shake * 1.6f);
            e.setPitch(e.getPitch() + Mth.cos(t * 3.1f) * shake * 1.2f);
            e.setRoll(e.getRoll() + Mth.sin(t * 1.7f) * shake * 1.4f);
        }
        float fall = com.nightmarestorm.client.gui.NightmareDeathScreen.roll(partial);
        if (fall != 0) {
            e.setRoll(e.getRoll() + fall);
            e.setPitch(e.getPitch() + com.nightmarestorm.client.gui.NightmareDeathScreen.pitch());
        }
        if (!CinematicPlayer.active() && ClientConfig.HEAD_BOB.get() && ClientState.dread > 40) {
            // Ragged breathing when terrified.
            float t = (Minecraft.getInstance().player.tickCount + partial) * 0.12f;
            e.setPitch(e.getPitch() + Mth.sin(t) * 0.35f * (ClientState.dread / 100f));
        }
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov e) {
        if (ChaseClient.intensity() > 0 && !CinematicPlayer.active()) e.setFOV(e.getFOV() * ChaseClient.fov((float) e.getPartialTick()));
        if (CinematicPlayer.active()) {
            e.setFOV(CinematicPlayer.fov((float) e.getPartialTick()));
            return;
        }
        float distort = ScreenEffects.value(com.nightmarestorm.network.ScreenFxPayload.DISTORT, (float) e.getPartialTick());
        if (distort > 0) e.setFOV(e.getFOV() * (1 + 0.06 * Mth.sin((float) (System.currentTimeMillis() % 100000) / 180f) * distort));
    }

    // ---------------------------------------------------------------- input

    @SubscribeEvent
    public static void input(MovementInputUpdateEvent e) {
        var in = e.getInput();
        if (CinematicPlayer.active()) {
            in.forwardImpulse = 0;
            in.leftImpulse = 0;
            in.up = in.down = in.left = in.right = in.jumping = in.shiftKeyDown = false;
            return;
        }
        if (ScreenEffects.inverted()) {
            in.forwardImpulse = -in.forwardImpulse;
            in.leftImpulse = -in.leftImpulse;
            boolean u = in.up; in.up = in.down; in.down = u;
            boolean l = in.left; in.left = in.right; in.right = l;
        }
    }

    // ---------------------------------------------------------------- world rendering

    @SubscribeEvent
    public static void stage(RenderLevelStageEvent e) {
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            HorrorVisuals.render(e.getPoseStack(), e.getCamera(), partial);
        } else if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            PostEffects.render(partial);
        }
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent e) {
        if (CinematicPlayer.active()) { e.setCanceled(true); return; }
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        HumanoidArm arm = e.getHand() == InteractionHand.MAIN_HAND ? p.getMainArm() : p.getMainArm().getOpposite();
        Limb limb = arm == HumanoidArm.RIGHT ? Limb.RIGHT_ARM : Limb.LEFT_ARM;
        if (ClientState.severed(limb) && e.getItemStack().isEmpty()) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void arm(RenderArmEvent e) {
        Limb limb = e.getArm() == HumanoidArm.RIGHT ? Limb.RIGHT_ARM : Limb.LEFT_ARM;
        if (ClientState.severed(limb)) e.setCanceled(true);
    }

    // ---------------------------------------------------------------- HUD

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void guiLayer(RenderGuiLayerEvent.Pre e) {
        if (!CinematicPlayer.active()) return;
        var n = e.getName();
        // During cinematics only the world, our letterbox/fades, subtitles and chat remain.
        if (n.getNamespace().equals(NightmareStorm.MODID)) {
            if (n.getPath().equals("objective") || n.getPath().equals("injuries")) e.setCanceled(true);
            return;
        }
        if (n.equals(VanillaGuiLayers.CHAT) || n.equals(VanillaGuiLayers.SUBTITLE_OVERLAY)) return;
        e.setCanceled(true);
    }

    @SubscribeEvent
    public static void bossBar(CustomizeGuiOverlayEvent.BossEventProgress e) {
        if (!BossBars.styled(e.getBossEvent().getId())) return;
        e.setCanceled(true);
        int used = BossBars.render(e.getGuiGraphics(), e.getBossEvent(), e.getX(), e.getY());
        e.setIncrement(used);
    }

    @SubscribeEvent
    public static void music(SelectMusicEvent e) { MusicDirector.select(e); }

    private ClientEvents() {}
}
