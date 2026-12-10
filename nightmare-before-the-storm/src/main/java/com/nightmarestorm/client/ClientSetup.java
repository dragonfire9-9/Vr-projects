package com.nightmarestorm.client;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.client.anim.AnimationLibrary;
import com.nightmarestorm.client.anim.Bases;
import com.nightmarestorm.client.anim.SkeletalRenderer;
import com.nightmarestorm.client.fx.NightmareParticles;
import com.nightmarestorm.client.fx.OtherworldSky;
import com.nightmarestorm.client.gui.Hud;
import com.nightmarestorm.client.render.OrbRenderer;
import com.nightmarestorm.client.render.SpearRenderer;
import com.nightmarestorm.ai.BrainState;
import com.nightmarestorm.core.ClientBridge;
import com.nightmarestorm.core.ModEntities;
import com.nightmarestorm.core.ModItems;
import com.nightmarestorm.entity.boss.*;
import com.nightmarestorm.entity.creature.*;
import com.nightmarestorm.entity.npc.FriendEntity;
import com.nightmarestorm.entity.projectile.BossProjectile;
import com.nightmarestorm.entity.projectile.LumenBolt;
import com.nightmarestorm.item.AncientLanternItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.function.Function;

/** Client-side registrations on the mod bus. */
@EventBusSubscriber(modid = NightmareStorm.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent e) {
        ClientBridge.install(new ClientHooks());
        // Every client setting (voice chat, mimicry consent, graphics) gets an in-game screen under Mods.
        net.neoforged.fml.ModList.get().getModContainerById(NightmareStorm.MODID).ifPresent(c -> c.registerExtensionPoint(
                net.neoforged.neoforge.client.gui.IConfigScreenFactory.class, net.neoforged.neoforge.client.gui.ConfigurationScreen::new));
        e.enqueueWork(() -> {
            // "lit" item property drives the lantern's glowing model while raised.
            ItemProperties.register(ModItems.ANCIENT_LANTERN.get(), NightmareStorm.id("raised"),
                    (ItemStack stack, net.minecraft.client.multiplayer.ClientLevel level, LivingEntity entity, int seed) ->
                            entity instanceof net.minecraft.world.entity.player.Player p && AncientLanternItem.isRaised(p) ? 1f : 0f);
        });
    }

    /** Monsters fade while vanishing; shades are always partly transparent and flicker. */
    private static <T extends Mob> Function<T, Float> monsterAlpha(float base) {
        return e -> {
            float a = base;
            if (e instanceof NightmareMonster m && m.syncedState() == BrainState.VANISHING) a *= 0.35f;
            if (base < 1f) a *= 0.85f + 0.15f * Mth.sin(e.tickCount * 0.3f);
            return a;
        };
    }

    private static <T extends Mob> EntityRendererProvider<T> skel(String id, String[] actions, boolean flying, float alpha) {
        return ctx -> new SkeletalRenderer<>(ctx, id, actions, flying ? Bases.flying(id) : Bases.locomotion(id), monsterAlpha(alpha));
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.WATCHER.get(), skel("watcher", Watcher.ACTIONS, false, 1f));
        e.registerEntityRenderer(ModEntities.HOLLOW_VILLAGER.get(), skel("hollow_villager", HollowVillager.ACTIONS, false, 1f));
        e.registerEntityRenderer(ModEntities.GLOAM_CRAWLER.get(), skel("gloam_crawler", GloamCrawler.ACTIONS, false, 1f));
        e.registerEntityRenderer(ModEntities.SHADE.get(), skel("shade", Shade.ACTIONS, false, 0.6f));
        e.registerEntityRenderer(ModEntities.CRIMSON_HOUND.get(), skel("crimson_hound", CrimsonHound.ACTIONS, false, 1f));
        e.registerEntityRenderer(ModEntities.HOLLOW_SQUIRE.get(), skel("hollow_squire", HollowSquire.ACTIONS, false, 1f));
        e.registerEntityRenderer(ModEntities.STORM_WRAITH.get(), skel("storm_wraith", StormWraith.ACTIONS, true, 0.85f));
        e.registerEntityRenderer(ModEntities.MIMIC.get(), com.nightmarestorm.client.render.entity.MimicRenderer::new);

        e.registerEntityRenderer(ModEntities.WIDOW.get(), ctx -> new SkeletalRenderer<>(ctx, "widow", Widow.ACTIONS, Bases.boss("widow"), w -> 1f));
        e.registerEntityRenderer(ModEntities.WIDOW_REFLECTION.get(), ctx -> new SkeletalRenderer<>(ctx, "widow_reflection", Widow.ACTIONS,
                Bases.locomotion("widow_reflection"), r -> 0.55f + 0.1f * Mth.sin(r.tickCount * 0.5f)));
        e.registerEntityRenderer(ModEntities.HOLLOW_KING.get(), ctx -> new SkeletalRenderer<>(ctx, "hollow_king", HollowKing.ACTIONS, Bases.boss("hollow_king"), k -> 1f));
        e.registerEntityRenderer(ModEntities.STORMBRINGER.get(), ctx -> new SkeletalRenderer<>(ctx, "stormbringer", Stormbringer.ACTIONS, Bases.boss("stormbringer"), s -> 1f));

        e.registerEntityRenderer(ModEntities.FRIEND.get(), ctx -> new SkeletalRenderer<FriendEntity>(ctx, "friend", FriendEntity.ACTIONS,
                Bases.locomotion("friend"), f -> f.fade() <= 0 ? 1f : Math.max(0f, 1f - f.fade() / 20f)) {
            private final ResourceLocation[] skins = {
                    NightmareStorm.id("textures/entity/friend_mara.png"),
                    NightmareStorm.id("textures/entity/friend_theo.png"),
                    NightmareStorm.id("textures/entity/friend_iris.png")};
            @Override public ResourceLocation getTextureLocation(FriendEntity f) { return skins[f.friend().ordinal()]; }
            @Override protected RenderType getRenderType(FriendEntity f, boolean v, boolean t, boolean g) { return RenderType.entityTranslucent(getTextureLocation(f)); }
        });

        ResourceLocation[] orbs = {
                NightmareStorm.id("textures/entity/orb_storm.png"), NightmareStorm.id("textures/entity/orb_ash.png"),
                NightmareStorm.id("textures/entity/orb_debris.png"), NightmareStorm.id("textures/entity/orb_veil.png")};
        e.registerEntityRenderer(ModEntities.BOSS_PROJECTILE.get(), ctx -> new OrbRenderer<BossProjectile>(ctx, p -> orbs[Math.floorMod(p.variant(), orbs.length)], 0.7f));
        ResourceLocation lumen = NightmareStorm.id("textures/entity/orb_lumen.png");
        e.registerEntityRenderer(ModEntities.LUMEN_BOLT.get(), ctx -> new OrbRenderer<LumenBolt>(ctx, p -> lumen, 0.5f));
        e.registerEntityRenderer(ModEntities.THROWN_SPEAR.get(), SpearRenderer::new);
    }

    /** Changing the voice-imitation settings in the config screen takes effect immediately (consent withdrawn at once). */
    @SubscribeEvent
    public static void configChanged(net.neoforged.fml.event.config.ModConfigEvent.Reloading e) {
        if (e.getConfig().getSpec() == com.nightmarestorm.config.ClientConfig.SPEC) {
            net.minecraft.client.Minecraft.getInstance().execute(MimicClient::sendPrefs);
        }
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) { e.register(com.nightmarestorm.client.voice.ProximityVoice.PUSH_TO_TALK); }

    @SubscribeEvent
    public static void particles(RegisterParticleProvidersEvent e) { NightmareParticles.register(e); }

    @SubscribeEvent
    public static void reload(RegisterClientReloadListenersEvent e) { e.registerReloadListener(AnimationLibrary.INSTANCE); }

    @SubscribeEvent
    public static void dimensionEffects(RegisterDimensionSpecialEffectsEvent e) {
        e.register(NightmareStorm.id("otherworld"), new OtherworldSky());
    }

    @SubscribeEvent
    public static void guiLayers(RegisterGuiLayersEvent e) {
        e.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, NightmareStorm.id("screen_fx"), Hud::screenFx);
        e.registerAbove(VanillaGuiLayers.BOSS_OVERLAY, NightmareStorm.id("objective"), Hud::objective);
        e.registerAbove(NightmareStorm.id("objective"), NightmareStorm.id("lives"), Hud::lives);
        e.registerAbove(VanillaGuiLayers.HOTBAR, NightmareStorm.id("injuries"), Hud::injuries);
        e.registerAbove(VanillaGuiLayers.SUBTITLE_OVERLAY, NightmareStorm.id("dialogue"), Hud::dialogue);
        e.registerAbove(VanillaGuiLayers.BOSS_OVERLAY, NightmareStorm.id("voice"), com.nightmarestorm.client.voice.ProximityVoice::hud);
    }

    private ClientSetup() {}
}
