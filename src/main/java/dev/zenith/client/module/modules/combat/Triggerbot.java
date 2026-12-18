package dev.zenith.client.module.modules.combat;

import dev.zenith.client.module.Category;
import dev.zenith.client.module.Module;
import dev.zenith.client.module.setting.BoolSetting;
import dev.zenith.client.module.setting.EnumSetting;
import dev.zenith.client.module.setting.NumberSetting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.MaceItem;
import net.minecraft.item.SwordItem;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

public final class Triggerbot extends Module {
    public enum Filter { PlayersOnly, MobsOnly, Both }

    public final EnumSetting<Filter> filter = addSetting(new EnumSetting<>("Filter", "Who to attack", Filter.PlayersOnly));
    public final NumberSetting delay = addSetting(new NumberSetting("Delay", "Min delay between attacks (ms)", 80, 0, 1000, 10));
    public final NumberSetting range = addSetting(new NumberSetting("Range", "Max reach (blocks)", 3.0, 1, 6, 0.05));
    public final BoolSetting weaponsOnly = addSetting(new BoolSetting("WeaponsOnly", "Require sword/axe/mace", true));
    public final BoolSetting requireCrit = addSetting(new BoolSetting("RequireCrit", "Only attack on crit frames", false));
    public final BoolSetting onlyCooldown = addSetting(new BoolSetting("Cooldown", "Wait for attack cooldown", true));

    private long lastAttack;

    public Triggerbot() { super("Triggerbot", "Attacks the entity under your crosshair", Category.COMBAT); }

    @Override protected void onTick() {
        HitResult hr = mc.crosshairTarget;
        if (!(hr instanceof EntityHitResult ehr)) return;
        Entity e = ehr.getEntity();
        if (!(e instanceof LivingEntity le) || le == mc.player || !le.isAlive()) return;

        switch (filter.get()) {
            case PlayersOnly -> { if (!(le instanceof PlayerEntity)) return; }
            case MobsOnly    -> { if (!(le instanceof MobEntity))    return; }
            default -> {}
        }

        if (mc.player.distanceTo(le) > range.get()) return;

        long now = System.currentTimeMillis();
        if (now - lastAttack < delay.get()) return;

        if (onlyCooldown.get() && mc.player.getAttackCooldownProgress(0f) < 0.95f) return;

        Item item = mc.player.getMainHandStack().getItem();
        if (weaponsOnly.get() && !(item instanceof SwordItem || item instanceof AxeItem || item instanceof MaceItem)) return;

        if (requireCrit.get()) {
            boolean crit = mc.player.fallDistance > 0 && !mc.player.isOnGround()
                    && !mc.player.isClimbing() && !mc.player.isTouchingWater()
                    && !mc.player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.BLINDNESS)
                    && !mc.player.hasVehicle();
            if (!crit) return;
        }

        mc.interactionManager.attackEntity(mc.player, le);
        mc.player.swingHand(Hand.MAIN_HAND);
        lastAttack = now;
    }
}
