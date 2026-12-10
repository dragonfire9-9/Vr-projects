package com.nightmarestorm.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.core.ModEntities;
import com.nightmarestorm.entity.creature.Mimic;
import com.nightmarestorm.entity.npc.FriendEntity;
import com.nightmarestorm.story.Friend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.WalkAnimationState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Draws a Mimic as whoever it is wearing, as this client sees them: another player's skin is the one this
 * client already has for that player (nothing is fetched or kept), a friend is drawn by the friends' own
 * renderer. The player being imitated always sees the thing as it is.
 *
 * <p>The disguise is good but not perfect, and the mistakes are deliberate: no shadow, the held item in the
 * wrong hand, a name that sometimes misspells itself, a head that turns further than a neck should, and now
 * and then, for a frame, what is underneath. Once it gives up pretending it is its true form, stretched tall.
 */
public class MimicRenderer extends LivingEntityRenderer<Mimic, PlayerModel<Mimic>> {
    public static final ResourceLocation TRUE_FORM = NightmareStorm.id("textures/entity/mimic.png");
    private static final String GLYPHS = "abcdefghijklmnopqrstuvwxyz";
    private static Field walkPos, walkSpeed, walkSpeedOld;

    private final Model wide, slim;
    private final Map<Mimic, FriendEntity> proxies = new WeakHashMap<>();
    private ResourceLocation texture = TRUE_FORM;
    private boolean trueForm;

    public MimicRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model(ctx.bakeLayer(ModelLayers.PLAYER), false), 0f);
        wide = (Model) model;
        slim = new Model(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        addLayer(new ItemInHandLayer<>(this, ctx.getItemInHandRenderer()));
    }

    /** Short, unpredictable flickers of the true form, more often the clumsier this one is. */
    private static boolean slips(Mimic m, float age) {
        if (m.stage() != Mimic.Stage.OBSERVATION && m.stage() != Mimic.Stage.IMITATION && m.stage() != Mimic.Stage.LURING) return false;
        // Lightning shows things as they are: a bright flash catches the true form.
        if (com.nightmarestorm.client.light.LightDirector.flash() > 0.45f) return true;
        long window = (long) (age / 3);
        long h = (m.getId() * 0x9E3779B97F4A7C15L) ^ (window * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 29;
        return Math.floorMod(h, 1000) < 5 * m.tells() / 100;
    }

    @Override
    public void render(Mimic m, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Minecraft mc = Minecraft.getInstance();
        float age = m.tickCount + partial;
        Mimic.Stage st = m.stage();
        float since = age - m.stageStart();
        float alpha = switch (st) {
            case SPAWN -> Mth.clamp(since / Mimic.SPAWN_TICKS, 0, 1);
            case DESPAWN -> 1 - Mth.clamp(since / Mimic.DESPAWN_TICKS, 0, 1);
            default -> 1f;
        };
        if (alpha <= 0.01f) return;
        boolean meWorn = mc.player != null && m.disguisePlayer().map(mc.player.getUUID()::equals).orElse(false);
        trueForm = st.revealed() || !m.disguised() || meWorn || slips(m, age);

        if (!trueForm && m.disguiseFriend().isPresent()) {
            renderFriend(m, m.disguiseFriend().get(), yaw, partial, pose, buffers, light);
            return;
        }
        boolean thin = false;
        if (trueForm) {
            texture = TRUE_FORM;
        } else {
            UUID id = m.disguisePlayer().get();
            PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(id);
            PlayerSkin skin = info != null ? info.getSkin() : DefaultPlayerSkin.get(id);
            texture = skin.texture();
            thin = skin.model() == PlayerSkin.Model.SLIM;
        }
        Model chosen = thin ? slim : wide;
        model = chosen;
        chosen.alpha = alpha;
        chosen.crouching = !trueForm && m.isShiftKeyDown();
        chosen.leftArmPose = m.getOffhandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        chosen.rightArmPose = HumanoidModel.ArmPose.EMPTY;
        super.render(m, yaw, partial, pose, buffers, light);
    }

    private void renderFriend(Mimic m, Friend f, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        FriendEntity p = proxies.computeIfAbsent(m, k -> {
            FriendEntity e = ModEntities.FRIEND.get().create(m.level());
            if (e != null) {
                e.setFriend(f);
                e.setCustomName(Component.translatable("speaker.nightmarestorm." + f.id));
            }
            return e;
        });
        if (p == null) return;
        p.setPos(m.getX(), m.getY(), m.getZ());
        p.xo = m.xo; p.yo = m.yo; p.zo = m.zo;
        p.xOld = m.xOld; p.yOld = m.yOld; p.zOld = m.zOld;
        p.setYRot(m.getYRot()); p.yRotO = m.yRotO;
        p.setXRot(m.getXRot()); p.xRotO = m.xRotO;
        p.yBodyRot = m.yBodyRot; p.yBodyRotO = m.yBodyRotO;
        p.yHeadRot = m.yHeadRot; p.yHeadRotO = m.yHeadRotO;
        p.tickCount = m.tickCount;
        p.setOnGround(m.onGround());
        p.setCustomNameVisible(Minecraft.getInstance().crosshairPickEntity == m);
        copyWalk(m.walkAnimation, p.walkAnimation);
        // The proxy is drawn without a shadow: the friends cast one, this does not.
        Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(p).render(p, yaw, partial, pose, buffers, light);
    }

    private static void copyWalk(WalkAnimationState from, WalkAnimationState to) {
        try {
            if (walkPos == null) {
                walkPos = ObfuscationReflectionHelper.findField(WalkAnimationState.class, "position");
                walkSpeed = ObfuscationReflectionHelper.findField(WalkAnimationState.class, "speed");
                walkSpeedOld = ObfuscationReflectionHelper.findField(WalkAnimationState.class, "speedOld");
            }
            walkPos.setFloat(to, walkPos.getFloat(from));
            walkSpeed.setFloat(to, walkSpeed.getFloat(from));
            walkSpeedOld.setFloat(to, walkSpeedOld.getFloat(from));
        } catch (ReflectiveOperationException | RuntimeException e) {
            to.setSpeed(from.speed());
        }
    }

    @Override public ResourceLocation getTextureLocation(Mimic m) { return texture; }

    @Override
    protected RenderType getRenderType(Mimic m, boolean visible, boolean translucent, boolean glowing) {
        return RenderType.entityTranslucent(getTextureLocation(m));
    }

    /** Players cast shadows; this does not, until it stops pretending. */
    @Override protected float getShadowRadius(Mimic m) { return m.stage().revealed() ? 0.55f : 0f; }

    @Override
    public Vec3 getRenderOffset(Mimic m, float partial) {
        return !trueForm && m.isShiftKeyDown() ? new Vec3(0, -0.125, 0) : Vec3.ZERO;
    }

    @Override
    protected void scale(Mimic m, PoseStack pose, float partial) {
        float k = 0.9375f;
        if (m.stage().revealed()) {
            // stretched, as if it has stopped bothering to be the right size
            float t = Mth.clamp((m.tickCount + partial - m.stageStart()) / 10f, 0, 1);
            pose.scale(k * (1 - 0.08f * t), k * (1 + 0.18f * t), k * (1 - 0.08f * t));
        } else {
            pose.scale(k, k, k);
        }
    }

    @Override
    protected boolean shouldShowName(Mimic m) {
        Mimic.Stage st = m.stage();
        if (trueForm || !m.disguised() || st.revealed() || st == Mimic.Stage.SPAWN || st == Mimic.Stage.DESPAWN || m.isShiftKeyDown()) return false;
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.distanceToSqr(m) < 40 * 40 && !mc.options.hideGui;
    }

    /** The name of whoever it wears; now and then one letter of it is wrong. */
    @Override
    protected void renderNameTag(Mimic m, Component ignored, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
        Minecraft mc = Minecraft.getInstance();
        String name = m.disguisePlayer().map(id -> {
            PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(id);
            return info == null ? "" : info.getProfile().getName();
        }).orElse("");
        if (name.isEmpty()) return;
        long window = (m.tickCount + m.getId()) / 7;
        if (name.length() > 1 && Math.floorMod(window * 2654435761L, 100) < 4 * m.tells() / 100) {
            int i = (int) Math.floorMod(window * 40503L, name.length());
            char c = GLYPHS.charAt((int) Math.floorMod(window * 9176L, GLYPHS.length()));
            name = name.substring(0, i) + c + name.substring(i + 1);
        }
        super.renderNameTag(m, Component.literal(name), pose, buffers, light, partial);
    }

    /** A player model whose alpha can be faded, with the Mimic's own poses laid over the usual ones. */
    static final class Model extends PlayerModel<Mimic> {
        float alpha = 1f;

        Model(ModelPart root, boolean slim) { super(root, slim); }

        @Override
        public void setupAnim(Mimic m, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
            super.setupAnim(m, limbSwing, limbAmount, age, headYaw, headPitch);
            Mimic.Stage st = m.stage();
            float act = age - m.clientActionStart;
            if (st.revealed()) {
                // arms out for you, head jerking
                float j = Mth.sin(age * 2.7f) * 0.06f;
                rightArm.xRot = -1.45f + j; leftArm.xRot = -1.45f - j;
                rightArm.zRot = -0.12f; leftArm.zRot = 0.12f;
                if (st == Mimic.Stage.CONSUMPTION) { rightArm.xRot = leftArm.xRot = -2.1f; rightArm.zRot = -0.5f; leftArm.zRot = 0.5f; }
                head.zRot = Mth.sin(age * 0.9f) * 0.25f + (Math.floorMod((int) age, 23) == 0 ? 0.6f : 0);
            } else if (m.clientAction == Mimic.ACT_BECKON && act < 40) {
                // a slow wave: come here
                float k = Mth.sin(Mth.clamp(act / 40f, 0, 1) * Mth.PI);
                rightArm.xRot = -2.4f * k + Mth.sin(act * 0.45f) * 0.35f * k;
                rightArm.zRot = -0.25f * k;
            }
            if (st == Mimic.Stage.OBSERVATION || st == Mimic.Stage.LURING) {
                // every so often the head keeps turning past where a neck stops
                float cycle = Math.floorMod((int) age + m.getId() * 13, 220);
                if (cycle < 50) head.yRot += Mth.sin(cycle / 50f * Mth.PI) * 1.25f * Math.min(1f, m.tells() / 100f);
            }
            hat.copyFrom(head);
            leftSleeve.copyFrom(leftArm);
            rightSleeve.copyFrom(rightArm);
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
            int a = (int) (((color >>> 24) & 0xFF) * alpha);
            super.renderToBuffer(pose, buffer, light, overlay, (a << 24) | (color & 0xFFFFFF));
        }
    }
}
