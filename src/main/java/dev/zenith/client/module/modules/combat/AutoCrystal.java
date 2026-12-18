package dev.zenith.client.module.modules.combat;

import dev.zenith.client.module.Category;
import dev.zenith.client.module.Module;
import dev.zenith.client.module.setting.BoolSetting;
import dev.zenith.client.module.setting.EnumSetting;
import dev.zenith.client.module.setting.NumberSetting;
import dev.zenith.client.util.CrystalDamage;
import dev.zenith.client.util.InvUtils;
import dev.zenith.client.util.Rotations;
import dev.zenith.client.util.Targeting;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Sophisticated end-crystal module.
 * Pipeline per tick:
 *   1) pick target
 *   2) break any existing nearby crystal threatening us or placed on target
 *   3) scan obsidian/bedrock within place range, score each candidate by estimated damage
 *      to target minus self-damage, place the best one
 * All inventory/hand swaps are reverted; actions respect per-tick throttles and latency.
 */
public final class AutoCrystal extends Module {
    public enum SwingMode { Main, Off, None }
    public enum PlaceMode { Packet, Normal }

    public final NumberSetting targetRange = addSetting(new NumberSetting("TargetRange", "Max distance to target", 8, 1, 20, 0.5));
    public final NumberSetting placeRange  = addSetting(new NumberSetting("PlaceRange", "Max place distance", 4.5, 1, 6, 0.1));
    public final NumberSetting breakRange  = addSetting(new NumberSetting("BreakRange", "Max break distance", 4.5, 1, 6, 0.1));
    public final NumberSetting minDamage   = addSetting(new NumberSetting("MinDamage", "Min damage to target", 5, 0, 30, 0.5));
    public final NumberSetting maxSelf     = addSetting(new NumberSetting("MaxSelfDmg", "Max self damage", 6, 0, 30, 0.5));
    public final NumberSetting placeDelay  = addSetting(new NumberSetting("PlaceDelay", "Ticks between placements", 1, 0, 20, 1));
    public final NumberSetting breakDelay  = addSetting(new NumberSetting("BreakDelay", "Ticks between breaks", 1, 0, 20, 1));
    public final BoolSetting   antiWeakness= addSetting(new BoolSetting("AntiWeakness", "Swap to crystal when needed", true));
    public final BoolSetting   rotate      = addSetting(new BoolSetting("Rotate", "Rotate silently to actions", true));
    public final BoolSetting   render      = addSetting(new BoolSetting("Render", "Render placement box", true));
    public final EnumSetting<SwingMode>  swing = addSetting(new EnumSetting<>("Swing", "Swing hand on action", SwingMode.Main));
    public final EnumSetting<PlaceMode>  place = addSetting(new EnumSetting<>("Place", "Place mode", PlaceMode.Packet));

    private int placeTimer = 0;
    private int breakTimer = 0;
    public BlockPos lastPlace;

    public AutoCrystal() { super("AutoCrystal", "Automatically places and breaks end crystals", Category.COMBAT); }

    @Override protected void onTick() {
        placeTimer = Math.max(0, placeTimer - 1);
        breakTimer = Math.max(0, breakTimer - 1);

        LivingEntity target = Targeting.nearest(targetRange.get(), true, false);
        if (target == null) { lastPlace = null; return; }

        // 1) break existing crystals
        if (breakTimer == 0) {
            EndCrystalEntity best = findBreakCandidate(target);
            if (best != null) {
                if (rotate.get()) Rotations.lookSilent(best.getPos());
                mc.player.networkHandler.sendPacket(
                        PlayerInteractEntityC2SPacket.attack(best, mc.player.isSneaking()));
                if (swing.get() != SwingMode.None) mc.player.swingHand(Hand.MAIN_HAND);
                breakTimer = breakDelay.intValue();
            }
        }

        // 2) place
        if (placeTimer == 0) {
            BlockPos best = findPlaceCandidate(target);
            if (best != null) {
                boolean needSwap = mc.player.getMainHandStack().getItem() != Items.END_CRYSTAL
                        && mc.player.getOffHandStack().getItem() != Items.END_CRYSTAL
                        && antiWeakness.get();
                Hand hand = mc.player.getOffHandStack().getItem() == Items.END_CRYSTAL ? Hand.OFF_HAND : Hand.MAIN_HAND;
                if (needSwap && InvUtils.pushAndSwap(Items.END_CRYSTAL)) hand = Hand.MAIN_HAND;
                if (mc.player.getStackInHand(hand).getItem() == Items.END_CRYSTAL) {
                    Vec3d hitVec = Vec3d.ofCenter(best);
                    if (rotate.get()) Rotations.lookSilent(hitVec);
                    BlockHitResult hit = new BlockHitResult(hitVec, Direction.UP, best, false);
                    mc.player.networkHandler.sendPacket(new PlayerInteractBlockC2SPacket(hand, hit,
                            mc.world.getPendingUpdateManager().incrementSequence().getSequence()));
                    if (swing.get() != SwingMode.None) mc.player.swingHand(hand);
                    lastPlace = best;
                    placeTimer = placeDelay.intValue();
                }
                InvUtils.popSwap();
            }
        }
    }

    private EndCrystalEntity findBreakCandidate(LivingEntity target) {
        EndCrystalEntity best = null;
        double bestScore = -Double.MAX_VALUE;
        for (var e : mc.world.getEntities()) {
            if (!(e instanceof EndCrystalEntity c)) continue;
            if (mc.player.distanceTo(c) > breakRange.get()) continue;
            float dmg = CrystalDamage.calc(target, c.getPos(), mc.world);
            float self = CrystalDamage.calc(mc.player, c.getPos(), mc.world);
            if (self > maxSelf.get()) continue;
            if (dmg < minDamage.get()) continue;
            double score = dmg - self * 0.5;
            if (score > bestScore) { bestScore = score; best = c; }
        }
        return best;
    }

    private BlockPos findPlaceCandidate(LivingEntity target) {
        BlockPos.Mutable bp = new BlockPos.Mutable();
        BlockPos pBase = mc.player.getBlockPos();
        int r = (int) Math.ceil(placeRange.get()) + 1;
        BlockPos best = null;
        double bestScore = -Double.MAX_VALUE;
        for (int dx = -r; dx <= r; dx++)
        for (int dy = -r; dy <= r; dy++)
        for (int dz = -r; dz <= r; dz++) {
            bp.set(pBase.getX() + dx, pBase.getY() + dy, pBase.getZ() + dz);
            Vec3d topCenter = Vec3d.ofCenter(bp.up());
            if (mc.player.getEyePos().distanceTo(topCenter) > placeRange.get()) continue;
            var state = mc.world.getBlockState(bp);
            if (!(state.isOf(Blocks.OBSIDIAN) || state.isOf(Blocks.BEDROCK))) continue;
            if (!CrystalDamage.canPlaceCrystal(mc.world, bp)) continue;
            float dmg = CrystalDamage.calc(target, topCenter, mc.world);
            float self = CrystalDamage.calc(mc.player, topCenter, mc.world);
            if (self > maxSelf.get()) continue;
            if (dmg < minDamage.get()) continue;
            double score = dmg - self;
            if (score > bestScore) { bestScore = score; best = bp.toImmutable(); }
        }
        return best;
    }

    @Override public String getInfo() {
        LivingEntity t = Targeting.nearest(targetRange.get(), true, false);
        return t == null ? null : t.getName().getString();
    }
}
