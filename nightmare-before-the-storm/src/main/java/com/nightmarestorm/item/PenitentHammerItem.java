package com.nightmarestorm.item;

import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.network.ModNetwork;
import com.nightmarestorm.network.ScreenFxPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * "The Penitent" — a reliquary hammer. Slow, crushing blows. Charge it (hold 1s) and release
 * for a ground slam that throws back and staggers everything around you.
 */
public class PenitentHammerItem extends RelicWeaponItem {
    public static final int CHARGE = 20;

    public PenitentHammerItem(Properties props) { super(ModTiers.RELIC, props, 0.3f); }

    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.SPEAR; }
    @Override public int getUseDuration(ItemStack stack, LivingEntity e) { return 72000; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player) || getUseDuration(stack, entity) - timeLeft < CHARGE || !player.onGround()) return;
        if (level instanceof ServerLevel sl) slam(sl, player, stack);
    }

    public static void slam(ServerLevel level, Player player, ItemStack stack) {
        Vec3 c = player.position();
        level.playSound(null, player.blockPosition(), ModSounds.HAMMER_SLAM.get(), SoundSource.PLAYERS, 1.4f, 0.8f);
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2 * i / 24;
            level.sendParticles(ModParticles.DEBRIS.get(), c.x + Math.cos(a) * 2.5, c.y + 0.2, c.z + Math.sin(a) * 2.5, 2, 0.2, 0.1, 0.2, 0.15);
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(4.5, 1.5, 4.5), e -> e != player)) {
            Vec3 push = e.position().subtract(c).normalize().scale(1.1);
            e.hurt(level.damageSources().playerAttack(player), 8f);
            e.push(push.x, 0.45, push.z);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2));
        }
        for (ServerPlayer p : level.players()) if (p.distanceToSqr(c) < 16 * 16) ModNetwork.fx(p, ScreenFxPayload.SHAKE, p == player ? 0.6f : 0.4f, 10);
        stack.hurtAndBreak(3, player, LivingEntity.getSlotForHand(player.getUsedItemHand()));
        player.getCooldowns().addCooldown(stack.getItem(), 20 * 6);
    }
}
